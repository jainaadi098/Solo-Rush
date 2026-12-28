package com.jainaadi098.solorush.game

import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

data class FloatingText(
    val id: Long,
    val text: String,
    val x: Float,
    val y: Float,
    val colorHex: Long,
    val ageSec: Float = 0f,
    val durationSec: Float = 0.78f,
    val isCrit: Boolean = false
)

data class ShatterParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val colorHex: Long,
    val ageSec: Float = 0f,
    val durationSec: Float = 0.55f
)

data class KillFeedEntry(
    val id: Long,
    val message: String,
    val colorHex: Long,
    val ageSec: Float = 0f,
    val durationSec: Float = 2.6f
)

data class ImpactRing(
    val x: Float,
    val y: Float,
    val colorHex: Long,
    val ageSec: Float = 0f,
    val durationSec: Float = 0.24f,
    val maxRadius: Float = 44f
)

data class EffectsSnapshot(
    val muzzleFlashAlpha: Float = 0f,
    val muzzleFlashSeed: Float = 0f,
    val recoilOffset: Float = 0f,
    val recoilLateral: Float = 0f,
    val recoilPitchDeg: Float = 0f,
    val shellSparkAlpha: Float = 0f,
    val crosshairBloom: Float = 0f,
    val shakeX: Float = 0f,
    val shakeY: Float = 0f,
    val tracerAlpha: Float = 0f,
    val hitMarkerAlpha: Float = 0f,
    val hitMarkerIsCrit: Boolean = false,
    val hitMarkerIsKill: Boolean = false,
    val damageVignetteAlpha: Float = 0f,
    val healGlowAlpha: Float = 0f,
    val activeEmote: EmoteType? = null,
    val emoteProgress: Float = 0f,
    val floatingTexts: List<FloatingText> = emptyList(),
    val particles: List<ShatterParticle> = emptyList(),
    val impactRings: List<ImpactRing> = emptyList(),
    val killFeed: List<KillFeedEntry> = emptyList()
)

/**
 * Lightweight frame-ticked visual effects manager with per-weapon exponential
 * recoil kickback/recovery curves, lateral spray drift, muzzle flashes, shell sparks,
 * impact rings, shatter particles, floating damage numbers, vignette pulses, and kill feed.
 */
class EffectsManager {

    private var nextId = 1L

    private var muzzleFlashSec = 0f
    private var muzzleFlashSeed = 0f
    private var shellSparkSec = 0f
    private var recoil = 0f
    private var recoilLateral = 0f
    private var recoilPitch = 0f
    private var activeRecoveryRate = 7.5f
    private var shotParity = 1f
    private var bloom = 0f
    private var shakeIntensity = 0f
    private var tracerSec = 0f
    private var hitMarkerSec = 0f
    private var hitMarkerCrit = false
    private var hitMarkerKill = false
    private var damageVignette = 0f
    private var healGlow = 0f
    private var activeEmote: EmoteType? = null
    private var emoteAgeSec = 0f
    private val emoteDurationSec = 1.5f

    private val floatingTexts = ArrayList<FloatingText>(16)
    private val particles = ArrayList<ShatterParticle>(64)
    private val impactRings = ArrayList<ImpactRing>(8)
    private val killFeed = ArrayList<KillFeedEntry>(6)

    fun reset() {
        muzzleFlashSec = 0f
        shellSparkSec = 0f
        recoil = 0f
        recoilLateral = 0f
        recoilPitch = 0f
        shotParity = 1f
        bloom = 0f
        shakeIntensity = 0f
        tracerSec = 0f
        hitMarkerSec = 0f
        hitMarkerCrit = false
        hitMarkerKill = false
        damageVignette = 0f
        healGlow = 0f
        activeEmote = null
        emoteAgeSec = 0f
        floatingTexts.clear()
        particles.clear()
        impactRings.clear()
        killFeed.clear()
    }

    fun triggerFire(weapon: WeaponType) {
        muzzleFlashSec = if (weapon == WeaponType.SHOTGUN) 0.092f else 0.070f
        muzzleFlashSeed = Random.nextFloat() * 360f
        shellSparkSec = 0.14f
        tracerSec = 0.095f
        activeRecoveryRate = weapon.recoilRecoveryRate

        // Realistic recoil kickback + subtle alternating horizontal pattern on automatic fire
        recoil = (recoil + weapon.recoilKick).coerceAtMost(2.3f)
        recoilPitch = (recoilPitch + weapon.recoilPitchDeg).coerceAtMost(16f)
        shotParity = -shotParity
        val driftJitter = 0.6f + Random.nextFloat() * 0.7f
        recoilLateral = (recoilLateral + shotParity * weapon.recoilLateralKick * driftJitter)
            .coerceIn(-12f, 12f)

        bloom = (bloom + weapon.spreadBloom).coerceAtMost(36f)
        shakeIntensity = (shakeIntensity + weapon.screenShake).coerceAtMost(18f)
    }

    fun triggerHit(screenX: Float, screenY: Float, damage: Int, isCrit: Boolean, isKill: Boolean) {
        hitMarkerSec = if (isKill) 0.30f else if (isCrit) 0.22f else 0.16f
        hitMarkerCrit = isCrit
        hitMarkerKill = isKill
        val label = if (isCrit) "-$damage!" else "-$damage"
        val color = when {
            isKill -> 0xFFFF4D00
            isCrit -> 0xFFFFD600
            else -> 0xFFFFFFFF
        }
        floatingTexts.add(
            FloatingText(
                id = nextId++,
                text = label,
                x = screenX + (Random.nextFloat() - 0.5f) * 34f,
                y = screenY - 26f,
                colorHex = color,
                isCrit = isCrit || isKill
            )
        )
        // Impact shock ring & quick spark chips on every drone hit
        impactRings.add(
            ImpactRing(
                x = screenX,
                y = screenY,
                colorHex = if (isKill) 0xFFFF4D00 else if (isCrit) 0xFFFFD600 else 0xFF00F0FF,
                maxRadius = if (isKill) 64f else if (isCrit) 48f else 36f
            )
        )
        if (!isKill) {
            triggerShatterBurst(screenX, screenY, if (isCrit) 0xFFFFD600 else 0xFF00F0FF, 5)
        }
    }

    fun triggerShatterBurst(screenX: Float, screenY: Float, colorHex: Long, count: Int = 16) {
        val capped = count.coerceAtMost(24)
        for (i in 0 until capped) {
            val angle = (i.toFloat() / capped) * (Math.PI * 2.0).toFloat() +
                (Random.nextFloat() - 0.5f) * 0.4f
            val speed = 130f + Random.nextFloat() * 290f
            particles.add(
                ShatterParticle(
                    x = screenX,
                    y = screenY,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed - 40f,
                    size = 4f + Random.nextFloat() * 7f,
                    colorHex = if (i % 3 == 0) 0xFFFFFFFF else colorHex,
                    durationSec = 0.42f + Random.nextFloat() * 0.26f
                )
            )
        }
        if (particles.size > 72) {
            particles.subList(0, particles.size - 72).clear()
        }
    }

    fun triggerPlayerDamage() {
        damageVignette = 1.0f
        shakeIntensity = (shakeIntensity + 14f).coerceAtMost(22f)
    }

    fun triggerHeal(amount: Int, screenCenterX: Float, screenCenterY: Float) {
        healGlow = 1.0f
        floatingTexts.add(
            FloatingText(
                id = nextId++,
                text = "+$amount HP",
                x = screenCenterX,
                y = screenCenterY + 56f,
                colorHex = 0xFF00E676,
                durationSec = 0.95f,
                isCrit = true
            )
        )
        addKillFeed("+$amount Healed", 0xFF00E676)
    }

    fun triggerEmote(emote: EmoteType, screenCenterX: Float, screenCenterY: Float) {
        activeEmote = emote
        emoteAgeSec = 0f
        triggerShatterBurst(screenCenterX, screenCenterY - 24f, emote.accentHex, 14)
    }

    fun addKillFeed(message: String, colorHex: Long) {
        killFeed.add(
            0,
            KillFeedEntry(
                id = nextId++,
                message = message,
                colorHex = colorHex
            )
        )
        if (killFeed.size > 4) {
            killFeed.removeAt(killFeed.lastIndex)
        }
    }

    fun tick(deltaSec: Float): EffectsSnapshot {
        muzzleFlashSec = (muzzleFlashSec - deltaSec).coerceAtLeast(0f)
        shellSparkSec = (shellSparkSec - deltaSec).coerceAtLeast(0f)
        tracerSec = (tracerSec - deltaSec).coerceAtLeast(0f)
        hitMarkerSec = (hitMarkerSec - deltaSec).coerceAtLeast(0f)

        // Frame-rate-independent exponential recoil recovery curve tailored per weapon
        val decay = exp(-activeRecoveryRate * deltaSec)
        recoil *= decay
        recoilPitch *= decay
        recoilLateral *= exp(-activeRecoveryRate * 1.1f * deltaSec)
        if (recoil < 0.005f) recoil = 0f
        if (recoilPitch < 0.05f) recoilPitch = 0f
        if (kotlin.math.abs(recoilLateral) < 0.05f) recoilLateral = 0f

        bloom *= exp(-5.6f * deltaSec)
        if (bloom < 0.2f) bloom = 0f
        shakeIntensity = (shakeIntensity - deltaSec * 52f).coerceAtLeast(0f)
        damageVignette = (damageVignette - deltaSec * 2.4f).coerceAtLeast(0f)
        healGlow = (healGlow - deltaSec * 1.4f).coerceAtLeast(0f)

        val emoteProg = if (activeEmote != null) {
            emoteAgeSec += deltaSec
            if (emoteAgeSec >= emoteDurationSec) {
                activeEmote = null
                emoteAgeSec = 0f
                0f
            } else {
                (emoteAgeSec / emoteDurationSec).coerceIn(0f, 1f)
            }
        } else 0f

        var i = floatingTexts.size - 1
        while (i >= 0) {
            val item = floatingTexts[i]
            val nextAge = item.ageSec + deltaSec
            if (nextAge >= item.durationSec) {
                floatingTexts.removeAt(i)
            } else {
                floatingTexts[i] = item.copy(
                    ageSec = nextAge,
                    y = item.y - deltaSec * 72f
                )
            }
            i--
        }

        i = particles.size - 1
        while (i >= 0) {
            val p = particles[i]
            val nextAge = p.ageSec + deltaSec
            if (nextAge >= p.durationSec) {
                particles.removeAt(i)
            } else {
                particles[i] = p.copy(
                    ageSec = nextAge,
                    x = p.x + p.vx * deltaSec,
                    y = p.y + p.vy * deltaSec,
                    vy = p.vy + 460f * deltaSec
                )
            }
            i--
        }

        i = impactRings.size - 1
        while (i >= 0) {
            val r = impactRings[i]
            val nextAge = r.ageSec + deltaSec
            if (nextAge >= r.durationSec) {
                impactRings.removeAt(i)
            } else {
                impactRings[i] = r.copy(ageSec = nextAge)
            }
            i--
        }

        i = killFeed.size - 1
        while (i >= 0) {
            val k = killFeed[i]
            val nextAge = k.ageSec + deltaSec
            if (nextAge >= k.durationSec) {
                killFeed.removeAt(i)
            } else {
                killFeed[i] = k.copy(ageSec = nextAge)
            }
            i--
        }

        val shakeX = if (shakeIntensity > 0.2f) (Random.nextFloat() - 0.5f) * 2f * shakeIntensity else 0f
        val shakeY = if (shakeIntensity > 0.2f) (Random.nextFloat() - 0.5f) * 2f * shakeIntensity else 0f

        return EffectsSnapshot(
            muzzleFlashAlpha = (muzzleFlashSec / 0.08f).coerceIn(0f, 1f),
            muzzleFlashSeed = muzzleFlashSeed,
            recoilOffset = recoil,
            recoilLateral = recoilLateral,
            recoilPitchDeg = recoilPitch,
            shellSparkAlpha = (shellSparkSec / 0.14f).coerceIn(0f, 1f),
            crosshairBloom = bloom,
            shakeX = shakeX,
            shakeY = shakeY,
            tracerAlpha = (tracerSec / 0.09f).coerceIn(0f, 1f),
            hitMarkerAlpha = (hitMarkerSec / 0.22f).coerceIn(0f, 1f),
            hitMarkerIsCrit = hitMarkerCrit,
            hitMarkerIsKill = hitMarkerKill,
            damageVignetteAlpha = damageVignette,
            healGlowAlpha = healGlow,
            activeEmote = activeEmote,
            emoteProgress = emoteProg,
            floatingTexts = floatingTexts.toList(),
            particles = particles.toList(),
            impactRings = impactRings.toList(),
            killFeed = killFeed.toList()
        )
    }
}
