package com.jainaadi098.solorush.game

import com.jainaadi098.solorush.core.DroneBasis
import com.jainaadi098.solorush.core.DroneBounds
import com.jainaadi098.solorush.core.ProjectedPoint
import com.jainaadi098.solorush.core.Projection3D
import com.jainaadi098.solorush.core.Quat
import com.jainaadi098.solorush.core.RayObbIntersection
import com.jainaadi098.solorush.core.Vec3
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Tactical behaviors for Hard (moving) mode targets:
 * - HOVER_BURST: holds room distance and fires a rhythmic 3-round burst
 * - STRAFE: orbits smoothly left/right across the player's view with subtle wing bank
 * - CLOSE_IN_SWOOP: advances inward to a safe close radius to strike, then pulls back
 */
enum class DroneBehavior {
    HOVER_BURST,
    STRAFE,
    CLOSE_IN_SWOOP
}

enum class SwoopPhase {
    CRUISE,
    APPROACH,
    PULLBACK
}

enum class EnemyType(
    val displayName: String,
    val maxHp: Int,
    val attackDamage: Int,
    val attackIntervalSec: Float,
    val scoreValue: Int,
    val baseRadiusDp: Float,
    val modelScale: Float
) {
    SCOUT_DRONE(
        displayName = "SCOUT DRONE",
        maxHp = 50,
        attackDamage = 8,
        attackIntervalSec = 4.2f,
        scoreValue = 100,
        baseRadiusDp = 30f,
        modelScale = 1.0f
    ),
    HEAVY_BOT(
        displayName = "HEAVY BOT",
        maxHp = 120,
        attackDamage = 15,
        attackIntervalSec = 5.2f,
        scoreValue = 250,
        baseRadiusDp = 38f,
        modelScale = 1.18f
    ),
    POPUP_TARGET(
        displayName = "BONUS TARGET",
        maxHp = 25,
        attackDamage = 0,
        attackIntervalSec = 999f,
        scoreValue = 150,
        baseRadiusDp = 26f,
        modelScale = 0.86f
    )
}

data class EnemyEntity(
    val id: Long,
    val type: EnemyType,
    val originPos: Vec3,
    val homeRadiusM: Float,
    val currentRadiusM: Float,
    val targetRadiusM: Float,
    val yawDeg: Float,
    val targetYawDeg: Float,
    val baseHeightM: Float,
    val targetHeightM: Float,
    val behavior: DroneBehavior,
    val strafeDir: Float = 1f,
    val bankDeg: Float = 0f,
    val swoopPhase: SwoopPhase = SwoopPhase.CRUISE,
    val burstShotsRemaining: Int = 0,
    val burstShotTimerSec: Float = 0f,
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
    val droneBasis: DroneBasis,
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
    val screenX: Float,
    val screenY: Float
)

data class TargetTickEvents(
    val incomingDamage: Int = 0,
    val startedTelegraph: Boolean = false,
    val waveCleared: Boolean = false
)

/**
 * Self-contained combat target manager kept decoupled from Compose UI.
 * Spawns room-bounded 3D interceptor drones at 4m, 5m, 7m, or 8m with a strict
 * 2m vertical stop range ([-1.0 m, +1.0 m]) anchored purely to camera origin orientation
 * (lying-down safe), drives smooth movement and 3 tactical attack patterns, and evaluates
 * exact ray-OBB hitboxes matching 1.000 m x 0.206 m x 0.886 m GLB geometry.
 */
class TargetManager {

    private var nextId = 1L
    private val enemies = ArrayList<EnemyEntity>(12)
    private var bonusSpawnCooldownSec = 6.5f
    private var behaviorSeed = 0

    val activeCount: Int
        get() = enemies.size

    val combatRemainingCount: Int
        get() = enemies.count { it.type != EnemyType.POPUP_TARGET }

    fun reset() {
        enemies.clear()
        bonusSpawnCooldownSec = 6.5f
        behaviorSeed = 0
    }

    /**
     * Spawns a new wave of room-bounded drones at 4m/5m/7m/8m within ±50° yaw
     * and constrained vertically within [-1.0 m, +1.0 m] (2 m stop height), assigning
     * a balanced mix of all 3 behaviors (Hover & Burst, Strafe, Close-In Swoop).
     */
    fun spawnWave(wave: Int) {
        enemies.clear()
        val (scoutCount, heavyCount) = waveComposition(wave)

        // Ensure every wave with 3+ drones showcases all 3 attack patterns
        val scoutBehaviors = listOf(
            DroneBehavior.HOVER_BURST,
            DroneBehavior.STRAFE,
            DroneBehavior.CLOSE_IN_SWOOP
        )
        repeat(scoutCount) { idx ->
            val behavior = scoutBehaviors[(behaviorSeed + idx) % scoutBehaviors.size]
            enemies.add(createEnemy(EnemyType.SCOUT_DRONE, wave, behavior))
        }
        behaviorSeed += scoutCount

        repeat(heavyCount) { idx ->
            val behavior = if (idx % 2 == 0) DroneBehavior.HOVER_BURST else DroneBehavior.STRAFE
            enemies.add(createEnemy(EnemyType.HEAVY_BOT, wave, behavior))
        }

        if (wave >= 1) {
            bonusSpawnCooldownSec = 5.0f + Random.nextFloat() * 4.0f
        }
    }

    private fun createEnemy(
        type: EnemyType,
        wave: Int,
        behavior: DroneBehavior
    ): EnemyEntity {
        val (distM, yawDeg, heightM) = sampleNonOverlappingRoomCoords()
        val clampedHeight = heightM.coerceIn(DroneBounds.VERTICAL_MIN_M, DroneBounds.VERTICAL_MAX_M)
        val pos = Vec3.fromRoomSpawn(distM, yawDeg, clampedHeight)
        val waveSpeedFactor = (1f - (wave - 1) * 0.05f).coerceAtLeast(0.65f)
        val initialCooldown = if (type.attackDamage > 0) {
            type.attackIntervalSec * waveSpeedFactor * (0.65f + Random.nextFloat() * 0.65f)
        } else {
            999f
        }
        val strafeSign = if (Random.nextBoolean()) 1f else -1f

        return EnemyEntity(
            id = nextId++,
            type = type,
            originPos = pos,
            homeRadiusM = distM,
            currentRadiusM = distM,
            targetRadiusM = distM,
            yawDeg = yawDeg,
            targetYawDeg = yawDeg,
            baseHeightM = clampedHeight,
            targetHeightM = clampedHeight,
            behavior = behavior,
            strafeDir = strafeSign,
            hp = type.maxHp,
            maxHp = type.maxHp,
            trailHpRatio = 1f,
            attackCooldownSec = initialCooldown,
            lifetimeSec = if (type == EnemyType.POPUP_TARGET) 6.5f else null
        )
    }

    private fun sampleNonOverlappingRoomCoords(): Triple<Float, Float, Float> {
        val distances = DroneBounds.SPAWN_DISTANCES_M
        repeat(24) {
            val dist = distances[Random.nextInt(distances.size)]
            val yaw = (Random.nextFloat() * 2f - 1f) * 50f
            val height = (Random.nextFloat() * 2f - 1f) * 0.85f
            val candidate = Vec3.fromRoomSpawn(dist, yaw, height)
            val tooClose = enemies.any { (it.originPos - candidate).length() < 1.9f }
            if (!tooClose) return Triple(dist, yaw, height)
        }
        val dist = distances[Random.nextInt(distances.size)]
        val yaw = (Random.nextFloat() * 2f - 1f) * 50f
        val height = (Random.nextFloat() * 2f - 1f) * 0.85f
        return Triple(dist, yaw, height)
    }

    fun tick(
        deltaSec: Float,
        wave: Int,
        difficulty: DifficultyMode = DifficultyMode.HARD
    ): TargetTickEvents {
        var incomingDamage = 0
        var startedTelegraph = false
        val waveSpeedFactor = (1f - (wave - 1) * 0.05f).coerceAtLeast(0.65f)
        val allowMovement = difficulty == DifficultyMode.HARD

        var i = enemies.size - 1
        while (i >= 0) {
            var e = enemies[i]
            val newAge = e.ageSec + deltaSec
            val spawnScale = (newAge / 0.28f).coerceIn(0f, 1f)

            val lifetime = e.lifetimeSec
            if (lifetime != null && newAge >= lifetime) {
                enemies.removeAt(i)
                i--
                continue
            }

            var targetYaw = e.targetYawDeg
            var targetRadius = e.targetRadiusM
            var targetHeight = e.targetHeightM
            var strafeDir = e.strafeDir
            var swoopPhase = e.swoopPhase
            var cooldown = e.attackCooldownSec
            var telegraphing = e.isTelegraphing
            var telegraphProg = e.telegraphProgress
            var burstRemaining = e.burstShotsRemaining
            var burstTimer = e.burstShotTimerSec
            var desiredBankDeg = 0f

            // --- Behavior Movement + Attack State Machine ---
            when (e.behavior) {
                DroneBehavior.HOVER_BURST -> {
                    // Holds room range with gentle lateral drift
                    targetRadius = e.homeRadiusM
                    targetYaw = (e.targetYawDeg + sin(newAge * 0.55f + e.id) * 4.5f * deltaSec)
                        .coerceIn(-MAX_ROOM_YAW_DEG, MAX_ROOM_YAW_DEG)
                    targetHeight = (e.baseHeightM + sin(newAge * 1.4f + e.id * 1.1f) * 0.16f)
                        .coerceIn(DroneBounds.VERTICAL_MIN_M, DroneBounds.VERTICAL_MAX_M)
                    desiredBankDeg = sin(newAge * 0.7f + e.id) * 3.5f

                    if (e.type.attackDamage > 0) {
                        if (burstRemaining > 0) {
                            burstTimer -= deltaSec
                            if (burstTimer <= 0f) {
                                val shotDmg = (e.type.attackDamage / BURST_COUNT).coerceAtLeast(2)
                                incomingDamage += shotDmg
                                burstRemaining -= 1
                                burstTimer = BURST_INTERVAL_SEC
                                if (burstRemaining <= 0) {
                                    cooldown = e.type.attackIntervalSec * waveSpeedFactor
                                    telegraphing = false
                                    telegraphProg = 0f
                                }
                            }
                        } else {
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
                                // Begin rhythmic 3-round burst
                                val shotDmg = (e.type.attackDamage / BURST_COUNT).coerceAtLeast(2)
                                incomingDamage += shotDmg
                                burstRemaining = BURST_COUNT - 1
                                burstTimer = BURST_INTERVAL_SEC
                                telegraphing = true
                                telegraphProg = 1f
                            }
                        }
                    }
                }

                DroneBehavior.STRAFE -> {
                    // Orbits smoothly left/right across the player's view at room radius
                    val angularSpeed = when (e.type) {
                        EnemyType.HEAVY_BOT -> 12f
                        EnemyType.POPUP_TARGET -> 22f
                        EnemyType.SCOUT_DRONE -> 18f
                    }
                    targetRadius = e.homeRadiusM
                    targetYaw += strafeDir * angularSpeed * deltaSec
                    if (targetYaw > MAX_ROOM_YAW_DEG) {
                        targetYaw = MAX_ROOM_YAW_DEG
                        strafeDir = -1f
                    } else if (targetYaw < -MAX_ROOM_YAW_DEG) {
                        targetYaw = -MAX_ROOM_YAW_DEG
                        strafeDir = 1f
                    }
                    targetHeight = (e.baseHeightM + sin(newAge * 1.9f + e.id * 0.9f) * 0.22f)
                        .coerceIn(DroneBounds.VERTICAL_MIN_M, DroneBounds.VERTICAL_MAX_M)
                    // Bank gracefully into the strafe direction
                    desiredBankDeg = strafeDir * (if (e.type == EnemyType.HEAVY_BOT) 7f else 11f)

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
                            cooldown = e.type.attackIntervalSec * waveSpeedFactor
                            telegraphing = false
                            telegraphProg = 0f
                            // Flip strafe direction after firing for evasive feel
                            strafeDir = -strafeDir
                        }
                    }
                }

                DroneBehavior.CLOSE_IN_SWOOP -> {
                    val swoopCloseRadius = (e.homeRadiusM * 0.56f).coerceIn(MIN_SWOOP_RADIUS_M, 3.3f)
                    if (e.type.attackDamage > 0) {
                        cooldown -= deltaSec
                    }

                    when (swoopPhase) {
                        SwoopPhase.CRUISE -> {
                            targetRadius = e.homeRadiusM
                            targetYaw += strafeDir * 8f * deltaSec
                            if (abs(targetYaw) > MAX_ROOM_YAW_DEG) {
                                targetYaw = targetYaw.coerceIn(-MAX_ROOM_YAW_DEG, MAX_ROOM_YAW_DEG)
                                strafeDir = -strafeDir
                            }
                            targetHeight = (e.baseHeightM + sin(newAge * 1.7f + e.id) * 0.14f)
                                .coerceIn(DroneBounds.VERTICAL_MIN_M, DroneBounds.VERTICAL_MAX_M)
                            desiredBankDeg = strafeDir * 5f

                            if (e.type.attackDamage > 0 && cooldown <= SWOOP_APPROACH_LEAD_SEC) {
                                swoopPhase = SwoopPhase.APPROACH
                                telegraphing = true
                                startedTelegraph = true
                            }
                        }

                        SwoopPhase.APPROACH -> {
                            targetRadius = swoopCloseRadius
                            // Swoop drops slightly for dramatic dive while obeying 2m vertical stop
                            targetHeight = (e.baseHeightM - 0.25f)
                                .coerceIn(DroneBounds.VERTICAL_MIN_M, DroneBounds.VERTICAL_MAX_M)
                            desiredBankDeg = sin(newAge * 9f) * 6f
                            telegraphProg = ((SWOOP_APPROACH_LEAD_SEC - cooldown) / SWOOP_APPROACH_LEAD_SEC)
                                .coerceIn(0f, 1f)

                            if (cooldown <= 0f) {
                                incomingDamage += e.type.attackDamage
                                cooldown = e.type.attackIntervalSec * waveSpeedFactor
                                telegraphing = false
                                telegraphProg = 0f
                                swoopPhase = SwoopPhase.PULLBACK
                                strafeDir = -strafeDir
                            }
                        }

                        SwoopPhase.PULLBACK -> {
                            targetRadius = e.homeRadiusM
                            targetYaw += strafeDir * 14f * deltaSec
                            if (abs(targetYaw) > MAX_ROOM_YAW_DEG) {
                                targetYaw = targetYaw.coerceIn(-MAX_ROOM_YAW_DEG, MAX_ROOM_YAW_DEG)
                                strafeDir = -strafeDir
                            }
                            targetHeight = e.baseHeightM.coerceIn(DroneBounds.VERTICAL_MIN_M, DroneBounds.VERTICAL_MAX_M)
                            desiredBankDeg = strafeDir * 9f

                            if (abs(e.currentRadiusM - e.homeRadiusM) < 0.25f) {
                                swoopPhase = SwoopPhase.CRUISE
                            }
                        }
                    }
                }
            }

            val nextRadius: Float
            val nextYaw: Float
            val nextHeight: Float
            val nextBank: Float
            val nextPos: Vec3

            if (!allowMovement) {
                // EASY mode: targets stay completely fixed at their spawned 3D positions
                nextRadius = e.currentRadiusM
                nextYaw = e.yawDeg
                nextHeight = e.originPos.y
                nextBank = 0f
                nextPos = e.originPos
                targetRadius = e.currentRadiusM
                targetYaw = e.yawDeg
                targetHeight = e.originPos.y
                if (swoopPhase == SwoopPhase.APPROACH) {
                    swoopPhase = SwoopPhase.CRUISE
                }
            } else {
                // HARD mode: smooth frame-rate-independent interpolation inside room bounds
                val radiusSmoothing = when (swoopPhase) {
                    SwoopPhase.APPROACH -> 2.8f
                    SwoopPhase.PULLBACK -> 2.4f
                    SwoopPhase.CRUISE -> 2.2f
                }
                val rAlpha = (1f - exp(-radiusSmoothing * deltaSec)).coerceIn(0f, 1f)
                val yAlpha = (1f - exp(-3.4f * deltaSec)).coerceIn(0f, 1f)
                val hAlpha = (1f - exp(-3.0f * deltaSec)).coerceIn(0f, 1f)
                val bAlpha = (1f - exp(-5.2f * deltaSec)).coerceIn(0f, 1f)

                nextRadius = (e.currentRadiusM + (targetRadius - e.currentRadiusM) * rAlpha)
                    .coerceIn(MIN_SWOOP_RADIUS_M, MAX_ROOM_RADIUS_M)
                nextYaw = (e.yawDeg + (targetYaw - e.yawDeg) * yAlpha)
                    .coerceIn(-MAX_ROOM_YAW_DEG, MAX_ROOM_YAW_DEG)
                nextHeight = (e.originPos.y + (targetHeight - e.originPos.y) * hAlpha)
                    .coerceIn(DroneBounds.VERTICAL_MIN_M, DroneBounds.VERTICAL_MAX_M)
                nextBank = e.bankDeg + (desiredBankDeg - e.bankDeg) * bAlpha
                nextPos = Vec3.fromRoomSpawn(nextRadius, nextYaw, nextHeight)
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

            e = e.copy(
                originPos = nextPos,
                currentRadiusM = nextRadius,
                targetRadiusM = targetRadius,
                yawDeg = nextYaw,
                targetYawDeg = targetYaw,
                targetHeightM = targetHeight,
                strafeDir = strafeDir,
                bankDeg = nextBank,
                swoopPhase = swoopPhase,
                burstShotsRemaining = burstRemaining,
                burstShotTimerSec = burstTimer,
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
            enemies.add(createEnemy(EnemyType.POPUP_TARGET, wave, DroneBehavior.STRAFE))
            bonusSpawnCooldownSec = 9.0f + Random.nextFloat() * 5.0f
        }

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
        val invRel = relativeQuat.inverse()
        val viewUp = invRel.rotate(Vec3.UP).normalized()

        return enemies.map { enemy ->
            val viewPos = invRel.rotate(enemy.originPos)
            val basis = DroneBasis.buildFacingPlayer(
                viewPos = viewPos,
                viewUp = viewUp,
                bankDeg = enemy.bankDeg
            )
            val effectiveScale = enemy.spawnScale * enemy.type.modelScale
            val p = Projection3D.projectPosition(
                originPos = enemy.originPos,
                relativeQuat = relativeQuat,
                screenWidth = screenWidth,
                screenHeight = screenHeight,
                entityScale = effectiveScale
            )
            val obbHit = if (p.isInFront) {
                RayObbIntersection.intersectCenterRay(basis = basis, scale = effectiveScale)
            } else null

            ProjectedEnemy(
                enemy = enemy,
                projected = p,
                droneBasis = basis,
                isTargeted = obbHit != null
            )
        }
    }

    /**
     * Resolves a player center-screen shot using exact ray-OBB intersection aligned
     * to the drone's 1.000 m x 0.206 m x 0.886 m bounds (including strafe bank angle).
     */
    fun tryHitAtCenter(
        weapon: WeaponType,
        relativeQuat: Quat,
        screenWidth: Float,
        screenHeight: Float,
        density: Float
    ): TargetHitResult? {
        if (screenWidth <= 1f || screenHeight <= 1f) return null
        val invRel = relativeQuat.inverse()
        val viewUp = invRel.rotate(Vec3.UP).normalized()

        var bestIndex = -1
        var bestDistM = Float.MAX_VALUE
        var bestCrit = false
        var bestProjected: ProjectedPoint? = null

        for (i in enemies.indices) {
            val enemy = enemies[i]
            val viewPos = invRel.rotate(enemy.originPos)
            if (-viewPos.z <= 0.15f) continue

            val basis = DroneBasis.buildFacingPlayer(
                viewPos = viewPos,
                viewUp = viewUp,
                bankDeg = enemy.bankDeg
            )
            val effectiveScale = enemy.spawnScale * enemy.type.modelScale
            val hit = RayObbIntersection.intersectCenterRay(basis = basis, scale = effectiveScale) ?: continue

            if (hit.distanceM < bestDistM) {
                bestDistM = hit.distanceM
                bestIndex = i
                bestCrit = hit.isCrit
                bestProjected = Projection3D.projectPosition(
                    originPos = enemy.originPos,
                    relativeQuat = relativeQuat,
                    screenWidth = screenWidth,
                    screenHeight = screenHeight,
                    entityScale = effectiveScale
                )
            }
        }

        if (bestIndex < 0 || bestProjected == null) return null

        val target = enemies[bestIndex]
        val damage = if (bestCrit) weapon.critDamage else weapon.damage
        val newHp = (target.hp - damage).coerceAtLeast(0)
        val killed = newHp <= 0

        var droppedShield = 0

        if (killed) {
            enemies.removeAt(bestIndex)
            if (target.type == EnemyType.HEAVY_BOT) {
                droppedShield = 25
            }
        } else {
            // Hitting a telegraphing, bursting, or swooping drone interrupts its attack
            val wasAttacking = target.isTelegraphing || target.burstShotsRemaining > 0 || target.swoopPhase == SwoopPhase.APPROACH
            val interruptedCooldown = if (wasAttacking) {
                (target.attackCooldownSec + 1.0f).coerceAtMost(target.type.attackIntervalSec)
            } else {
                target.attackCooldownSec
            }
            val nextSwoopPhase = if (target.swoopPhase == SwoopPhase.APPROACH) {
                SwoopPhase.PULLBACK
            } else {
                target.swoopPhase
            }
            enemies[bestIndex] = target.copy(
                hp = newHp,
                hitFlashSec = 0.14f,
                damageRevealSec = 3.2f,
                burstShotsRemaining = 0,
                burstShotTimerSec = 0f,
                swoopPhase = nextSwoopPhase,
                attackCooldownSec = interruptedCooldown,
                isTelegraphing = target.isTelegraphing && interruptedCooldown <= TELEGRAPH_DURATION_SEC && target.swoopPhase != SwoopPhase.APPROACH,
                telegraphProgress = if (interruptedCooldown > TELEGRAPH_DURATION_SEC || target.swoopPhase == SwoopPhase.APPROACH) 0f else target.telegraphProgress
            )
        }

        return TargetHitResult(
            enemyId = target.id,
            enemyType = target.type,
            damageDealt = damage,
            isCrit = bestCrit,
            isKilled = killed,
            scoreAwarded = if (killed) target.type.scoreValue else 0,
            droppedShield = droppedShield,
            screenX = bestProjected.screenX,
            screenY = bestProjected.screenY
        )
    }

    companion object {
        const val TELEGRAPH_DURATION_SEC = 1.2f
        const val SWOOP_APPROACH_LEAD_SEC = 1.75f
        const val MIN_SWOOP_RADIUS_M = 2.6f
        const val MAX_ROOM_RADIUS_M = 8.4f
        const val MAX_ROOM_YAW_DEG = 58f
        const val BURST_COUNT = 3
        const val BURST_INTERVAL_SEC = 0.30f

        /** Returns (scoutCount, heavyCount) for the requested wave number. */
        fun waveComposition(wave: Int): Pair<Int, Int> {
            val scouts = (2 + wave).coerceAtMost(4)
            val heavies = when {
                wave < 2 -> 0
                wave == 2 -> 1
                else -> ((wave - 1) / 2 + 1).coerceAtMost(2)
            }
            return scouts to heavies
        }
    }
}
