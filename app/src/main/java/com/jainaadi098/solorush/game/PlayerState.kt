package com.jainaadi098.solorush.game

enum class AppScreen {
    LOBBY,
    GAME
}

enum class RoundEndReason {
    ELIMINATED,
    TIME_UP
}

/**
 * Immutable snapshot of player vitals, inventory, weapon ammo, and round stats.
 */
data class PlayerState(
    val hp: Int = MAX_HP,
    val maxHp: Int = MAX_HP,
    val shield: Int = STARTING_SHIELD,
    val maxShield: Int = MAX_SHIELD,
    val medkits: Int = STARTING_MEDKITS,
    val equippedWeapon: WeaponType = WeaponType.PISTOL,
    val equippedEmote: EmoteType = EmoteType.WAVE,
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
    val roundTimeRemainingSec: Float = ROUND_DURATION_SEC,
    val bestScore: Int = 0,
    val bestWave: Int = 1,
    val isPaused: Boolean = false,
    val isGameOver: Boolean = false,
    val endReason: RoundEndReason = RoundEndReason.ELIMINATED
) {
    val accuracyPercent: Int
        get() = if (shotsFired <= 0) 0 else ((shotsHit * 100f) / shotsFired).toInt().coerceIn(0, 100)

    val isLowHp: Boolean
        get() = hp in 1..25

    companion object {
        const val MAX_HP = 100
        const val MAX_SHIELD = 50
        const val STARTING_SHIELD = 25
        const val STARTING_MEDKITS = 2
        const val MEDKIT_HEAL_AMOUNT = 40
        const val HEAL_DURATION_MS = 1500L
        const val KILLS_PER_MEDKIT = 5
        const val ROUND_DURATION_SEC = 120f
    }
}
