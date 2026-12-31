package com.jainaadi098.solorush.game

enum class AppScreen {
    LOBBY,
    GAME
}

enum class RoundEndReason {
    ELIMINATED,
    TIME_UP
}

enum class DifficultyMode(
    val label: String,
    val subtitle: String
) {
    EASY("EASY", "STABLE"),
    HARD("HARD", "MOVING")
}

data class WaveSummary(
    val waveCleared: Int,
    val waveKills: Int,
    val waveAccuracyPercent: Int,
    val waveBestCombo: Int,
    val comboBonusPoints: Int,
    val nextWave: Int,
    val nextScoutCount: Int,
    val nextHeavyCount: Int
)

/**
 * Immutable snapshot of player vitals, weapon ammo, unlimited cooldown-based health kit,
 * combo streaks, difficulty mode, and round stats.
 */
data class PlayerState(
    val hp: Int = MAX_HP,
    val maxHp: Int = MAX_HP,
    val shield: Int = STARTING_SHIELD,
    val maxShield: Int = MAX_SHIELD,
    val medkitCooldownSec: Float = 0f,
    val equippedWeapon: WeaponType = WeaponType.PISTOL,
    val equippedEmote: EmoteType = EmoteType.WAVE,
    val difficulty: DifficultyMode = DifficultyMode.EASY,
    val ammoInMag: Int = WeaponType.PISTOL.magSize,
    val isReloading: Boolean = false,
    val reloadProgress: Float = 0f,
    val isHealing: Boolean = false,
    val healProgress: Float = 0f,
    val score: Int = 0,
    val kills: Int = 0,
    val wave: Int = 1,
    val shotsFired: Int = 0,
    val shotsHit: Int = 0,
    val comboCount: Int = 0,
    val comboMultiplier: Float = 1.0f,
    val comboTimerSec: Float = 0f,
    val consecutiveMisses: Int = 0,
    val bestCombo: Int = 0,
    val roundTimeRemainingSec: Float = ROUND_DURATION_SEC,
    val bestScore: Int = 0,
    val bestWave: Int = 1,
    val isPaused: Boolean = false,
    val isWaveComplete: Boolean = false,
    val waveSummary: WaveSummary? = null,
    val isGameOver: Boolean = false,
    val endReason: RoundEndReason = RoundEndReason.ELIMINATED
) {
    val accuracyPercent: Int
        get() = if (shotsFired <= 0) 0 else ((shotsHit * 100f) / shotsFired).toInt().coerceIn(0, 100)

    val isLowHp: Boolean
        get() = hp in 1..25

    val comboTimerRatio: Float
        get() = (comboTimerSec / COMBO_WINDOW_SEC).coerceIn(0f, 1f)

    val isMedkitReady: Boolean
        get() = medkitCooldownSec <= 0.01f && !isHealing && hp < maxHp

    val medkitCooldownProgress: Float
        get() = (1f - (medkitCooldownSec / MEDKIT_COOLDOWN_SEC)).coerceIn(0f, 1f)

    companion object {
        const val MAX_HP = 100
        const val MAX_SHIELD = 50
        const val STARTING_SHIELD = 25
        const val MEDKIT_HEAL_AMOUNT = 40
        const val HEAL_DURATION_MS = 1500L
        const val MEDKIT_COOLDOWN_SEC = 5.0f
        const val ROUND_DURATION_SEC = 120f

        const val COMBO_WINDOW_SEC = 5.0f
        const val COMBO_MISS_RESET_LIMIT = 4

        fun multiplierForCombo(streak: Int): Float = when {
            streak >= 8 -> 3.0f
            streak >= 6 -> 2.5f
            streak >= 4 -> 2.0f
            streak >= 2 -> 1.5f
            else -> 1.0f
        }

        fun waveComboBonus(waveBestCombo: Int): Int {
            return if (waveBestCombo >= 2) waveBestCombo * 50 else 0
        }
    }
}
