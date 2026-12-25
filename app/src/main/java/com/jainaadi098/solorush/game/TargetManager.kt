package com.jainaadi098.solorush.game

import com.jainaadi098.solorush.core.ProjectedPoint
import com.jainaadi098.solorush.core.Projection3D
import com.jainaadi098.solorush.core.Quat
import com.jainaadi098.solorush.core.Vec3
import kotlin.math.hypot
import kotlin.random.Random

enum class EnemyType(
    val displayName: String,
    val maxHp: Int,
    val attackDamage: Int,
    val attackIntervalSec: Float,
    val scoreValue: Int,
    val baseRadiusDp: Float
) {
    SCOUT_DRONE(
        displayName = "SCOUT DRONE",
        maxHp = 50,
        attackDamage = 8,
        attackIntervalSec = 4.0f,
        scoreValue = 100,
        baseRadiusDp = 30f
    ),
    HEAVY_BOT(
        displayName = "HEAVY BOT",
        maxHp = 120,
        attackDamage = 15,
        attackIntervalSec = 5.0f,
        scoreValue = 250,
        baseRadiusDp = 38f
    ),
    POPUP_TARGET(
        displayName = "BONUS TARGET",
        maxHp = 25,
        attackDamage = 0,
        attackIntervalSec = 999f,
        scoreValue = 150,
        baseRadiusDp = 26f
    )
}

data class EnemyEntity(
    val id: Long,
    val type: EnemyType,
    val originDir: Vec3,
    val hp: Int,
    val maxHp: Int,
    val trailHpRatio: Float = 1f,
    val attackCooldownSec: Float,
    val isTelegraphing: Boolean = false,
    val telegraphProgress: Float = 0f,
    val hitFlashSec: Float = 0f,
    val damageRevealSec: Float = 0f,
    val ageSec: Float = 0f,
    val lifetimeSec: Float? = null,
    val spawnScale: Float = 0f
)

data class ProjectedEnemy(
    val enemy: EnemyEntity,
    val projected: ProjectedPoint,
    val isTargeted: Boolean
)

data class TargetHitResult(
    val enemyId: Long,
    val enemyType: EnemyType,
    val damageDealt: Int,
    val isCrit: Boolean,
    val isKilled: Boolean,
    val scoreAwarded: Int,
    val droppedShield: Int,
    val droppedMedkit: Boolean,
    val screenX: Float,
    val screenY: Float
)

data class TargetTickEvents(
    val incomingDamage: Int = 0,
    val startedTelegraph: Boolean = false,
    val waveCleared: Boolean = false
)

/**
 * Self-contained combat target manager kept decoupled from Compose UI so a future
 * local Wi-Fi Direct multiplayer host can replace local spawning seamlessly.
 */
class TargetManager {

    private var nextId = 1L
    private val enemies = ArrayList<EnemyEntity>(12)
    private var bonusSpawnCooldownSec = 6.5f

    val activeCount: Int
        get() = enemies.size

    val combatRemainingCount: Int
        get() = enemies.count { it.type != EnemyType.POPUP_TARGET }

    fun reset() {
        enemies.clear()
        bonusSpawnCooldownSec = 6.5f
    }

    /**
     * Spawns a new wave of enemies within ±55° yaw and ±30° pitch of the origin forward vector.
     */
    fun spawnWave(wave: Int) {
        enemies.clear()
        val scoutCount = (2 + wave).coerceAtMost(6)
        val heavyCount = when {
            wave < 2 -> 0
            wave == 2 -> 1
            else -> ((wave - 1) / 2 + 1).coerceAtMost(3)
        }

        repeat(scoutCount) {
            enemies.add(createEnemy(EnemyType.SCOUT_DRONE, wave))
        }
        repeat(heavyCount) {
            enemies.add(createEnemy(EnemyType.HEAVY_BOT, wave))
        }
        if (wave >= 1) {
            bonusSpawnCooldownSec = 5.0f + Random.nextFloat() * 4.0f
        }
    }

    private fun createEnemy(type: EnemyType, wave: Int): EnemyEntity {
        val dir = sampleNonOverlappingDirection()
        val waveSpeedFactor = (1f - (wave - 1) * 0.05f).coerceAtLeast(0.65f)
        val initialCooldown = if (type.attackDamage > 0) {
            type.attackIntervalSec * waveSpeedFactor * (0.65f + Random.nextFloat() * 0.65f)
        } else {
            999f
        }
        return EnemyEntity(
            id = nextId++,
            type = type,
            originDir = dir,
            hp = type.maxHp,
            maxHp = type.maxHp,
            trailHpRatio = 1f,
            attackCooldownSec = initialCooldown,
            lifetimeSec = if (type == EnemyType.POPUP_TARGET) 6.5f else null
        )
    }

    private fun sampleNonOverlappingDirection(): Vec3 {
        repeat(18) {
            val yaw = (Random.nextFloat() * 2f - 1f) * 55f
            val pitch = (Random.nextFloat() * 2f - 1f) * 30f
            val candidate = Vec3.fromYawPitchDeg(yaw, pitch)
            val tooClose = enemies.any { it.originDir.dot(candidate) > 0.94f }
            if (!tooClose) return candidate
        }
        val yaw = (Random.nextFloat() * 2f - 1f) * 55f
        val pitch = (Random.nextFloat() * 2f - 1f) * 30f
        return Vec3.fromYawPitchDeg(yaw, pitch)
    }

    fun tick(deltaSec: Float, wave: Int): TargetTickEvents {
        var incomingDamage = 0
        var startedTelegraph = false

        var i = enemies.size - 1
        while (i >= 0) {
            var e = enemies[i]
            val newAge = e.ageSec + deltaSec
            val spawnScale = (newAge / 0.25f).coerceIn(0f, 1f)

            // Bonus pop-up targets expire gracefully without penalizing wave progression
            val lifetime = e.lifetimeSec
            if (lifetime != null && newAge >= lifetime) {
                enemies.removeAt(i)
                i--
                continue
            }

            // Smoothly shrink white "damage trail" HP bar after a hit
            val targetRatio = (e.hp.toFloat() / e.maxHp.toFloat()).coerceIn(0f, 1f)
            val nextTrail = if (e.trailHpRatio > targetRatio) {
                (e.trailHpRatio - deltaSec * 0.55f).coerceAtLeast(targetRatio)
            } else {
                targetRatio
            }

            val hitFlash = (e.hitFlashSec - deltaSec).coerceAtLeast(0f)
            val dmgReveal = (e.damageRevealSec - deltaSec).coerceAtLeast(0f)

            var cooldown = e.attackCooldownSec
            var telegraphing = e.isTelegraphing
            var telegraphProg = e.telegraphProgress

            if (e.type.attackDamage > 0) {
                cooldown -= deltaSec
                if (!telegraphing && cooldown <= TELEGRAPH_DURATION_SEC) {
                    telegraphing = true
                    startedTelegraph = true
                }
                if (telegraphing) {
                    telegraphProg = ((TELEGRAPH_DURATION_SEC - cooldown) / TELEGRAPH_DURATION_SEC)
                        .coerceIn(0f, 1f)
                }
                if (cooldown <= 0f) {
                    incomingDamage += e.type.attackDamage
                    val waveSpeedFactor = (1f - (wave - 1) * 0.05f).coerceAtLeast(0.65f)
                    cooldown = e.type.attackIntervalSec * waveSpeedFactor
                    telegraphing = false
                    telegraphProg = 0f
                }
            }

            e = e.copy(
                ageSec = newAge,
                spawnScale = spawnScale,
                trailHpRatio = nextTrail,
                hitFlashSec = hitFlash,
                damageRevealSec = dmgReveal,
                attackCooldownSec = cooldown,
                isTelegraphing = telegraphing,
                telegraphProgress = telegraphProg
            )
            enemies[i] = e
            i--
        }

        // Occasionally spawn a bonus Pop-up Target during combat
        bonusSpawnCooldownSec -= deltaSec
        if (bonusSpawnCooldownSec <= 0f && enemies.none { it.type == EnemyType.POPUP_TARGET } && enemies.isNotEmpty()) {
            enemies.add(createEnemy(EnemyType.POPUP_TARGET, wave))
            bonusSpawnCooldownSec = 9.0f + Random.nextFloat() * 5.0f
        }

        // Wave clears when all combat enemies (non-bonus) are eliminated
        val combatRemaining = enemies.count { it.type != EnemyType.POPUP_TARGET }
        return TargetTickEvents(
            incomingDamage = incomingDamage,
            startedTelegraph = startedTelegraph,
            waveCleared = combatRemaining == 0
        )
    }

    fun projectAll(
        relativeQuat: Quat,
        screenWidth: Float,
        screenHeight: Float,
        density: Float,
        weapon: WeaponType
    ): List<ProjectedEnemy> {
        if (screenWidth <= 1f || screenHeight <= 1f) return emptyList()
        val cx = screenWidth * 0.5f
        val cy = screenHeight * 0.5f
        val hitRadiusPx = weapon.hitRadiusDp * density

        return enemies.map { enemy ->
            val p = Projection3D.project(enemy.originDir, relativeQuat, screenWidth, screenHeight)
            val distToCenter = if (p.isInFront && p.isOnScreen) {
                hypot(p.screenX - cx, p.screenY - cy)
            } else Float.MAX_VALUE
            val targetHitRadius = hitRadiusPx + enemy.type.baseRadiusDp * density * 0.45f
            ProjectedEnemy(
                enemy = enemy,
                projected = p,
                isTargeted = distToCenter <= targetHitRadius
            )
        }
    }

    /**
     * Resolves a player shot at screen center against active targets.
     */
    fun tryHitAtCenter(
        weapon: WeaponType,
        relativeQuat: Quat,
        screenWidth: Float,
        screenHeight: Float,
        density: Float
    ): TargetHitResult? {
        if (screenWidth <= 1f || screenHeight <= 1f) return null
        val cx = screenWidth * 0.5f
        val cy = screenHeight * 0.5f
        val hitRadiusPx = weapon.hitRadiusDp * density

        var bestIndex = -1
        var bestDist = Float.MAX_VALUE
        var bestProjected: ProjectedPoint? = null
        var bestCritDist = 0f

        for (i in enemies.indices) {
            val enemy = enemies[i]
            val p = Projection3D.project(enemy.originDir, relativeQuat, screenWidth, screenHeight)
            if (!p.isInFront || !p.isOnScreen) continue

            val dist = hypot(p.screenX - cx, p.screenY - cy)
            val effectiveRadius = hitRadiusPx + enemy.type.baseRadiusDp * density * 0.45f
            if (dist <= effectiveRadius && dist < bestDist) {
                bestDist = dist
                bestIndex = i
                bestProjected = p
                bestCritDist = enemy.type.baseRadiusDp * density * 0.52f
            }
        }

        if (bestIndex < 0 || bestProjected == null) return null

        val target = enemies[bestIndex]
        val isCrit = bestDist <= bestCritDist
        val damage = if (isCrit) weapon.critDamage else weapon.damage
        val newHp = (target.hp - damage).coerceAtLeast(0)
        val killed = newHp <= 0

        var droppedShield = 0
        var droppedMedkit = false

        if (killed) {
            enemies.removeAt(bestIndex)
            if (target.type == EnemyType.HEAVY_BOT) {
                // Heavy Bot drops either a Medkit charge or Shield refill on kill
                if (Random.nextFloat() < 0.45f) {
                    droppedMedkit = true
                } else {
                    droppedShield = 25
                }
            }
        } else {
            // Hitting a telegraphing enemy pushes back its attack slightly (interrupt reward!)
            val interruptedCooldown = if (target.isTelegraphing) {
                (target.attackCooldownSec + 0.85f).coerceAtMost(target.type.attackIntervalSec)
            } else {
                target.attackCooldownSec
            }
            enemies[bestIndex] = target.copy(
                hp = newHp,
                hitFlashSec = 0.14f,
                damageRevealSec = 3.2f,
                attackCooldownSec = interruptedCooldown,
                isTelegraphing = target.isTelegraphing && interruptedCooldown <= TELEGRAPH_DURATION_SEC,
                telegraphProgress = if (interruptedCooldown > TELEGRAPH_DURATION_SEC) 0f else target.telegraphProgress
            )
        }

        return TargetHitResult(
            enemyId = target.id,
            enemyType = target.type,
            damageDealt = damage,
            isCrit = isCrit,
            isKilled = killed,
            scoreAwarded = if (killed) target.type.scoreValue else 0,
            droppedShield = droppedShield,
            droppedMedkit = droppedMedkit,
            screenX = bestProjected.screenX,
            screenY = bestProjected.screenY
        )
    }

    companion object {
        const val TELEGRAPH_DURATION_SEC = 1.2f
    }
}
