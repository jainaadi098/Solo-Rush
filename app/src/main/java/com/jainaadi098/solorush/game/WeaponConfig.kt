package com.jainaadi098.solorush.game

/**
 * Starter offline weapon definitions matching solo_rush_spec.md.
 */
enum class WeaponType(
    val displayName: String,
    val magSize: Int,
    val damage: Int,
    val critDamage: Int,
    val fireIntervalMs: Long,
    val reloadDurationMs: Long,
    val hitRadiusDp: Float,
    val isFullAuto: Boolean,
    val recoilKick: Float,
    val screenShake: Float,
    val spreadBloom: Float,
    val tag: String
) {
    PISTOL(
        displayName = "PISTOL",
        magSize = 12,
        damage = 25,
        critDamage = 38,
        fireIntervalMs = 210L,
        reloadDurationMs = 1150L,
        hitRadiusDp = 52f,
        isFullAuto = false,
        recoilKick = 1.0f,
        screenShake = 4f,
        spreadBloom = 10f,
        tag = "BALANCED"
    ),
    SMG(
        displayName = "SMG",
        magSize = 30,
        damage = 15,
        critDamage = 23,
        fireIntervalMs = 95L,
        reloadDurationMs = 1450L,
        hitRadiusDp = 42f,
        isFullAuto = true,
        recoilKick = 0.65f,
        screenShake = 3f,
        spreadBloom = 13f,
        tag = "AUTO FIRE"
    ),
    SHOTGUN(
        displayName = "SHOTGUN",
        magSize = 6,
        damage = 60,
        critDamage = 85,
        fireIntervalMs = 560L,
        reloadDurationMs = 1850L,
        hitRadiusDp = 76f,
        isFullAuto = false,
        recoilKick = 1.75f,
        screenShake = 11f,
        spreadBloom = 20f,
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
}
