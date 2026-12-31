package com.jainaadi098.solorush.core

import android.content.Context
import android.content.SharedPreferences
import com.jainaadi098.solorush.game.DifficultyMode
import com.jainaadi098.solorush.game.EmoteType
import com.jainaadi098.solorush.game.WeaponType

data class PlayerProfileSnapshot(
    val totalKills: Int = 0,
    val totalShotsFired: Int = 0,
    val totalShotsHit: Int = 0,
    val highestWave: Int = 1,
    val bestScore: Int = 0,
    val bestCombo: Int = 0,
    val totalRuns: Int = 0
) {
    val lifetimeAccuracyPercent: Int
        get() = if (totalShotsFired <= 0) 0 else ((totalShotsHit * 100f) / totalShotsFired).toInt().coerceIn(0, 100)
}

/**
 * 100% offline local persistence backed by SharedPreferences for player profile stats,
 * loadout selections, and independent SFX/Music audio controls.
 */
class PreferencesManager(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var bestScore: Int
        get() = prefs.getInt(KEY_BEST_SCORE, 0)
        set(value) { prefs.edit().putInt(KEY_BEST_SCORE, value).apply() }

    var bestWave: Int
        get() = prefs.getInt(KEY_BEST_WAVE, 1)
        set(value) { prefs.edit().putInt(KEY_BEST_WAVE, value).apply() }

    var totalKills: Int
        get() = prefs.getInt(KEY_TOTAL_KILLS, 0)
        set(value) { prefs.edit().putInt(KEY_TOTAL_KILLS, value).apply() }

    var totalShotsFired: Int
        get() = prefs.getInt(KEY_TOTAL_SHOTS_FIRED, 0)
        set(value) { prefs.edit().putInt(KEY_TOTAL_SHOTS_FIRED, value).apply() }

    var totalShotsHit: Int
        get() = prefs.getInt(KEY_TOTAL_SHOTS_HIT, 0)
        set(value) { prefs.edit().putInt(KEY_TOTAL_SHOTS_HIT, value).apply() }

    var bestCombo: Int
        get() = prefs.getInt(KEY_BEST_COMBO, 0)
        set(value) { prefs.edit().putInt(KEY_BEST_COMBO, value).apply() }

    var totalRuns: Int
        get() = prefs.getInt(KEY_TOTAL_RUNS, 0)
        set(value) { prefs.edit().putInt(KEY_TOTAL_RUNS, value).apply() }

    var selectedGun: WeaponType
        get() {
            val raw = prefs.getString(KEY_SELECTED_GUN, WeaponType.PISTOL.name)
            return WeaponType.entries.firstOrNull { it.name == raw } ?: WeaponType.PISTOL
        }
        set(value) { prefs.edit().putString(KEY_SELECTED_GUN, value.name).apply() }

    var selectedEmote: EmoteType
        get() {
            val raw = prefs.getString(KEY_SELECTED_EMOTE, EmoteType.WAVE.name)
            return EmoteType.entries.firstOrNull { it.name == raw } ?: EmoteType.WAVE
        }
        set(value) { prefs.edit().putString(KEY_SELECTED_EMOTE, value.name).apply() }

    var selectedDifficulty: DifficultyMode
        get() {
            val raw = prefs.getString(KEY_SELECTED_DIFFICULTY, DifficultyMode.EASY.name)
            return DifficultyMode.entries.firstOrNull { it.name == raw } ?: DifficultyMode.EASY
        }
        set(value) { prefs.edit().putString(KEY_SELECTED_DIFFICULTY, value.name).apply() }

    var audioEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUDIO_ENABLED, true)
        set(value) { prefs.edit().putBoolean(KEY_AUDIO_ENABLED, value).apply() }

    var musicEnabled: Boolean
        get() = prefs.getBoolean(KEY_MUSIC_ENABLED, true)
        set(value) { prefs.edit().putBoolean(KEY_MUSIC_ENABLED, value).apply() }

    var sfxVolume: Float
        get() = prefs.getFloat(KEY_SFX_VOLUME, 0.85f).coerceIn(0f, 1f)
        set(value) { prefs.edit().putFloat(KEY_SFX_VOLUME, value.coerceIn(0f, 1f)).apply() }

    var musicVolume: Float
        get() = prefs.getFloat(KEY_MUSIC_VOLUME, 0.42f).coerceIn(0f, 1f)
        set(value) { prefs.edit().putFloat(KEY_MUSIC_VOLUME, value.coerceIn(0f, 1f)).apply() }

    var hapticsEnabled: Boolean
        get() = prefs.getBoolean(KEY_HAPTICS_ENABLED, true)
        set(value) { prefs.edit().putBoolean(KEY_HAPTICS_ENABLED, value).apply() }

    fun getProfileSnapshot(): PlayerProfileSnapshot = PlayerProfileSnapshot(
        totalKills = totalKills,
        totalShotsFired = totalShotsFired,
        totalShotsHit = totalShotsHit,
        highestWave = bestWave,
        bestScore = bestScore,
        bestCombo = bestCombo,
        totalRuns = totalRuns
    )

    /**
     * Records a finished run into persistent offline profile stats and returns true
     * if a new best score or wave record was achieved.
     */
    fun recordRunCompleted(
        score: Int,
        wave: Int,
        kills: Int,
        shotsFired: Int,
        shotsHit: Int,
        runBestCombo: Int
    ): Boolean {
        var newRecord = false
        val editor = prefs.edit()
        if (score > bestScore) {
            editor.putInt(KEY_BEST_SCORE, score)
            newRecord = true
        }
        if (wave > bestWave) {
            editor.putInt(KEY_BEST_WAVE, wave)
            newRecord = true
        }
        if (runBestCombo > bestCombo) {
            editor.putInt(KEY_BEST_COMBO, runBestCombo)
        }
        editor.putInt(KEY_TOTAL_KILLS, totalKills + kills.coerceAtLeast(0))
        editor.putInt(KEY_TOTAL_SHOTS_FIRED, totalShotsFired + shotsFired.coerceAtLeast(0))
        editor.putInt(KEY_TOTAL_SHOTS_HIT, totalShotsHit + shotsHit.coerceAtLeast(0))
        editor.putInt(KEY_TOTAL_RUNS, totalRuns + 1)
        editor.apply()
        return newRecord
    }

    fun updateBestRecords(score: Int, wave: Int): Boolean {
        var changed = false
        val editor = prefs.edit()
        if (score > bestScore) {
            editor.putInt(KEY_BEST_SCORE, score)
            changed = true
        }
        if (wave > bestWave) {
            editor.putInt(KEY_BEST_WAVE, wave)
            changed = true
        }
        if (changed) {
            editor.apply()
        }
        return changed
    }

    fun resetProfileStats() {
        prefs.edit()
            .putInt(KEY_BEST_SCORE, 0)
            .putInt(KEY_BEST_WAVE, 1)
            .putInt(KEY_TOTAL_KILLS, 0)
            .putInt(KEY_TOTAL_SHOTS_FIRED, 0)
            .putInt(KEY_TOTAL_SHOTS_HIT, 0)
            .putInt(KEY_BEST_COMBO, 0)
            .putInt(KEY_TOTAL_RUNS, 0)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "solo_rush_prefs"
        private const val KEY_BEST_SCORE = "best_score"
        private const val KEY_BEST_WAVE = "best_wave"
        private const val KEY_TOTAL_KILLS = "total_kills"
        private const val KEY_TOTAL_SHOTS_FIRED = "total_shots_fired"
        private const val KEY_TOTAL_SHOTS_HIT = "total_shots_hit"
        private const val KEY_BEST_COMBO = "best_combo"
        private const val KEY_TOTAL_RUNS = "total_runs"
        private const val KEY_SELECTED_GUN = "selected_gun"
        private const val KEY_SELECTED_EMOTE = "selected_emote"
        private const val KEY_SELECTED_DIFFICULTY = "selected_difficulty"
        private const val KEY_AUDIO_ENABLED = "audio_enabled"
        private const val KEY_MUSIC_ENABLED = "music_enabled"
        private const val KEY_SFX_VOLUME = "sfx_volume"
        private const val KEY_MUSIC_VOLUME = "music_volume"
        private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
    }
}
