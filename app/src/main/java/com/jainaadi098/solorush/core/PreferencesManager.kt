package com.jainaadi098.solorush.core

import android.content.Context
import android.content.SharedPreferences
import com.jainaadi098.solorush.game.EmoteType
import com.jainaadi098.solorush.game.WeaponType

/**
 * Offline local persistence backed by SharedPreferences.
 */
class PreferencesManager(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var bestScore: Int
        get() = prefs.getInt(KEY_BEST_SCORE, 0)
        set(value) {
            prefs.edit().putInt(KEY_BEST_SCORE, value).apply()
        }

    var bestWave: Int
        get() = prefs.getInt(KEY_BEST_WAVE, 1)
        set(value) {
            prefs.edit().putInt(KEY_BEST_WAVE, value).apply()
        }

    var selectedGun: WeaponType
        get() {
            val raw = prefs.getString(KEY_SELECTED_GUN, WeaponType.PISTOL.name)
            return WeaponType.entries.firstOrNull { it.name == raw } ?: WeaponType.PISTOL
        }
        set(value) {
            prefs.edit().putString(KEY_SELECTED_GUN, value.name).apply()
        }

    var selectedEmote: EmoteType
        get() {
            val raw = prefs.getString(KEY_SELECTED_EMOTE, EmoteType.WAVE.name)
            return EmoteType.entries.firstOrNull { it.name == raw } ?: EmoteType.WAVE
        }
        set(value) {
            prefs.edit().putString(KEY_SELECTED_EMOTE, value.name).apply()
        }

    var audioEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUDIO_ENABLED, true)
        set(value) {
            prefs.edit().putBoolean(KEY_AUDIO_ENABLED, value).apply()
        }

    var hapticsEnabled: Boolean
        get() = prefs.getBoolean(KEY_HAPTICS_ENABLED, true)
        set(value) {
            prefs.edit().putBoolean(KEY_HAPTICS_ENABLED, value).apply()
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

    companion object {
        private const val PREFS_NAME = "solo_rush_prefs"
        private const val KEY_BEST_SCORE = "best_score"
        private const val KEY_BEST_WAVE = "best_wave"
        private const val KEY_SELECTED_GUN = "selected_gun"
        private const val KEY_SELECTED_EMOTE = "selected_emote"
        private const val KEY_AUDIO_ENABLED = "audio_enabled"
        private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
    }
}
