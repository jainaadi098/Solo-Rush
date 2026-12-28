package com.jainaadi098.solorush.game

/**
 * Offline weapon definitions with tuned recoil kickback, horizontal drift,
 * and exponential recovery curves for V2 Step 3.
 */
enum class WeaponType(
    val displayName: String,
    val shortName: String,
    val magSize: Int,
    val damage: Int,
    val critDamage: Int,
    val fireIntervalMs: Long,
    val reloadDurationMs: Long,
    val hitRadiusDp: Float,
    val isFullAuto: Boolean,
    val recoilKick: Float,
    val recoilRecoveryRate: Float,
    val recoilPitchDeg: Float,
    val recoilLateralKick: Float,
    val screenShake: Float,
    val spreadBloom: Float,
    val tag: String
) {
    PISTOL(
        displayName = "PISTOL",
        shortName = "PISTOL",
        magSize = 12,
        damage = 25,
        critDamage = 38,
        fireIntervalMs = 210L,
        reloadDurationMs = 1150L,
        hitRadiusDp = 52f,
        isFullAuto = false,
        recoilKick = 0.92f,
        recoilRecoveryRate = 9.5f,
        recoilPitchDeg = 6.2f,
        recoilLateralKick = 1.6f,
        screenShake = 3.8f,
        spreadBloom = 9.5f,
        tag = "BALANCED"
    ),
    ASSAULT_RIFLE(
        displayName = "ASSAULT RIFLE",
        shortName = "AR",
        magSize = 24,
        damage = 22,
        critDamage = 34,
        fireIntervalMs = 135L,
        reloadDurationMs = 1550L,
        hitRadiusDp = 46f,
        isFullAuto = true,
        recoilKick = 0.85f,
        recoilRecoveryRate = 7.0f,
        recoilPitchDeg = 5.4f,
        recoilLateralKick = 3.8f,
        screenShake = 4.6f,
        spreadBloom = 11.5f,
        tag = "AUTO • TACTICAL"
    ),
    SMG(
        displayName = "SMG",
        shortName = "SMG",
        magSize = 30,
        damage = 15,
        critDamage = 23,
        fireIntervalMs = 95L,
        reloadDurationMs = 1450L,
        hitRadiusDp = 42f,
        isFullAuto = true,
        recoilKick = 0.60f,
        recoilRecoveryRate = 8.4f,
        recoilPitchDeg = 4.0f,
        recoilLateralKick = 5.2f,
        screenShake = 3.0f,
        spreadBloom = 13.0f,
        tag = "AUTO FIRE"
    ),
    SHOTGUN(
        displayName = "SHOTGUN",
        shortName = "SHOTGUN",
        magSize = 6,
        damage = 60,
        critDamage = 85,
        fireIntervalMs = 560L,
        reloadDurationMs = 1850L,
        hitRadiusDp = 76f,
        isFullAuto = false,
        recoilKick = 1.75f,
        recoilRecoveryRate = 4.8f,
        recoilPitchDeg = 10.5f,
        recoilLateralKick = 2.8f,
        screenShake = 11.0f,
        spreadBloom = 20.0f,
        tag = "WIDE SPREAD"
    )
}

/**
 * Player reaction emotes usable in Lobby preview and mid-round.
 */
enum class EmoteType(
    val label: String,
    val symbol: String,
    val accentHex: Long
) {
    WAVE(
        label = "WAVE",
        symbol = "👋",
        accentHex = 0xFF00F0FF
    ),
    VICTORY(
        label = "SPARK",
        symbol = "⚡",
        accentHex = 0xFF00E676
    ),
    FIRE(
        label = "FIRE",
        symbol = "🔥",
        accentHex = 0xFFFF4D00
    )
}

object WeaponConfig {
    val allWeapons: List<WeaponType> = WeaponType.entries
    val allEmotes: List<EmoteType> = EmoteType.entries

    fun getWeapon(type: WeaponType): WeaponType = type

    fun nextWeapon(current: WeaponType): WeaponType {
        val list = WeaponType.entries
        return list[(current.ordinal + 1) % list.size]
    }
}
