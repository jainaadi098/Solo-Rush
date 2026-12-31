package com.jainaadi098.solorush.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jainaadi098.solorush.audio.AudioManager
import com.jainaadi098.solorush.audio.SoundEffect
import com.jainaadi098.solorush.core.PlayerProfileSnapshot
import com.jainaadi098.solorush.core.PreferencesManager
import com.jainaadi098.solorush.sensor.CompassLevelSnapshot
import com.jainaadi098.solorush.sensor.MovementSnapshot
import com.jainaadi098.solorush.sensor.MovementTracker
import com.jainaadi098.solorush.sensor.OrientationTracker
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class GameFrameSnapshot(
    val screen: AppScreen = AppScreen.LOBBY,
    val player: PlayerState = PlayerState(),
    val projectedEnemies: List<ProjectedEnemy> = emptyList(),
    val enemiesRemaining: Int = 0,
    val isEnemyTargeted: Boolean = false,
    val movement: MovementSnapshot = MovementSnapshot(),
    val compassLevel: CompassLevelSnapshot = CompassLevelSnapshot(),
    val effects: EffectsSnapshot = EffectsSnapshot(),
    val audioEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val sfxVolume: Float = 0.85f,
    val musicVolume: Float = 0.42f,
    val hapticsEnabled: Boolean = true,
    val profile: PlayerProfileSnapshot = PlayerProfileSnapshot(),
    val sensorAvailable: Boolean = true,
    val newBestAchieved: Boolean = false
)

/**
 * Central game state coordinator connecting all decoupled modules:
 * OrientationTracker, MovementTracker, AudioManager, TargetManager, EffectsManager,
 * and PreferencesManager.
 */
class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PreferencesManager(application)
    private val orientationTracker = OrientationTracker(application)
    private val movementTracker = MovementTracker(application)
    private val audioManager = AudioManager(application)
    private val targetManager = TargetManager()
    private val effectsManager = EffectsManager()

    private val _uiState = MutableStateFlow(
        GameFrameSnapshot(
            screen = AppScreen.LOBBY,
            player = PlayerState(
                equippedWeapon = prefs.selectedGun,
                equippedEmote = prefs.selectedEmote,
                difficulty = prefs.selectedDifficulty,
                ammoInMag = prefs.selectedGun.magSize,
                bestScore = prefs.bestScore,
                bestWave = prefs.bestWave
            ),
            audioEnabled = prefs.audioEnabled,
            musicEnabled = prefs.musicEnabled,
            sfxVolume = prefs.sfxVolume,
            musicVolume = prefs.musicVolume,
            hapticsEnabled = prefs.hapticsEnabled,
            profile = prefs.getProfileSnapshot(),
            sensorAvailable = orientationTracker.isAvailable
        )
    )
    val uiState: StateFlow<GameFrameSnapshot> = _uiState.asStateFlow()

    private var gameLoopJob: Job? = null
    private var viewportWidth = 1920f
    private var viewportHeight = 1080f
    private var viewportDensity = 2.6f

    private var lastShotTimeMs = 0L
    private var isFireHeld = false
    private var reloadElapsedMs = 0L
    private var healElapsedMs = 0L
    private var pendingWaveDelaySec = 0f
    private var waveStartKills = 0
    private var waveStartShotsFired = 0
    private var waveStartShotsHit = 0
    private var waveBestCombo = 0
    private val weaponAmmoPool = HashMap<WeaponType, Int>(4)

    init {
        audioManager.updateSfxSettings(prefs.audioEnabled, prefs.sfxVolume)
        audioManager.updateMusicSettings(prefs.musicEnabled, prefs.musicVolume)
        audioManager.hapticsEnabled = prefs.hapticsEnabled
        audioManager.startMusic()
    }

    fun updateViewport(widthPx: Float, heightPx: Float, density: Float) {
        if (widthPx > 1f && heightPx > 1f) {
            viewportWidth = widthPx
            viewportHeight = heightPx
            viewportDensity = density.coerceAtLeast(1f)
        }
    }

    fun selectWeapon(weapon: WeaponType) {
        prefs.selectedGun = weapon
        audioManager.vibrateUi()
        _uiState.update {
            it.copy(
                player = it.player.copy(
                    equippedWeapon = weapon,
                    ammoInMag = weapon.magSize,
                    isReloading = false,
                    reloadProgress = 0f
                )
            )
        }
    }

    fun selectEmote(emote: EmoteType) {
        prefs.selectedEmote = emote
        audioManager.vibrateUi()
        _uiState.update {
            it.copy(player = it.player.copy(equippedEmote = emote))
        }
    }

    fun selectDifficulty(difficulty: DifficultyMode) {
        prefs.selectedDifficulty = difficulty
        audioManager.vibrateUi()
        _uiState.update {
            it.copy(player = it.player.copy(difficulty = difficulty))
        }
    }

    fun toggleAudio() {
        val next = !_uiState.value.audioEnabled
        prefs.audioEnabled = next
        audioManager.updateSfxSettings(next, _uiState.value.sfxVolume)
        if (next) {
            audioManager.play(SoundEffect.HIT_MARKER, 0.55f)
        }
        _uiState.update { it.copy(audioEnabled = next) }
    }

    fun toggleMusic() {
        val next = !_uiState.value.musicEnabled
        prefs.musicEnabled = next
        audioManager.updateMusicSettings(next, _uiState.value.musicVolume)
        _uiState.update { it.copy(musicEnabled = next) }
    }

    fun setSfxVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        prefs.sfxVolume = clamped
        val enabled = clamped > 0.01f
        prefs.audioEnabled = enabled
        audioManager.updateSfxSettings(enabled, clamped)
        _uiState.update { it.copy(sfxVolume = clamped, audioEnabled = enabled) }
    }

    fun setMusicVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        prefs.musicVolume = clamped
        val enabled = clamped > 0.01f
        prefs.musicEnabled = enabled
        audioManager.updateMusicSettings(enabled, clamped)
        _uiState.update { it.copy(musicVolume = clamped, musicEnabled = enabled) }
    }

    fun resetProfileStats() {
        prefs.resetProfileStats()
        audioManager.vibrateUi()
        _uiState.update {
            it.copy(
                profile = prefs.getProfileSnapshot(),
                player = it.player.copy(bestScore = 0, bestWave = 1)
            )
        }
    }

    fun toggleHaptics() {
        val next = !_uiState.value.hapticsEnabled
        prefs.hapticsEnabled = next
        audioManager.hapticsEnabled = next
        if (next) {
            audioManager.vibrateUi()
        }
        _uiState.update { it.copy(hapticsEnabled = next) }
    }

    fun startGame() {
        val selectedGun = prefs.selectedGun
        val selectedEmote = prefs.selectedEmote
        val selectedDifficulty = prefs.selectedDifficulty

        targetManager.reset()
        effectsManager.reset()
        targetManager.spawnWave(1)
        effectsManager.addKillFeed("Wave 1 (${selectedDifficulty.label}) — Horizon Aligned", 0xFF00F0FF)

        reloadElapsedMs = 0L
        healElapsedMs = 0L
        lastShotTimeMs = 0L
        isFireHeld = false
        pendingWaveDelaySec = 0f
        waveStartKills = 0
        waveStartShotsFired = 0
        waveStartShotsHit = 0
        waveBestCombo = 0
        weaponAmmoPool.clear()
        WeaponType.entries.forEach { weaponAmmoPool[it] = it.magSize }

        orientationTracker.start()
        orientationTracker.alignToHorizon()
        movementTracker.start()

        _uiState.update {
            it.copy(
                screen = AppScreen.GAME,
                player = PlayerState(
                    equippedWeapon = selectedGun,
                    equippedEmote = selectedEmote,
                    difficulty = selectedDifficulty,
                    ammoInMag = selectedGun.magSize,
                    bestScore = prefs.bestScore,
                    bestWave = prefs.bestWave
                ),
                projectedEnemies = emptyList(),
                enemiesRemaining = targetManager.combatRemainingCount,
                isEnemyTargeted = false,
                movement = MovementSnapshot(),
                compassLevel = orientationTracker.getCompassLevel(),
                effects = EffectsSnapshot(),
                newBestAchieved = false
            )
        }

        startLoopIfNeeded()
    }

    fun returnToLobby() {
        isFireHeld = false
        stopLoop()
        orientationTracker.stop()
        movementTracker.stop()
        targetManager.reset()
        effectsManager.reset()

        val selectedGun = prefs.selectedGun
        val selectedEmote = prefs.selectedEmote
        val selectedDifficulty = prefs.selectedDifficulty
        _uiState.update {
            it.copy(
                screen = AppScreen.LOBBY,
                player = PlayerState(
                    equippedWeapon = selectedGun,
                    equippedEmote = selectedEmote,
                    difficulty = selectedDifficulty,
                    ammoInMag = selectedGun.magSize,
                    bestScore = prefs.bestScore,
                    bestWave = prefs.bestWave
                ),
                projectedEnemies = emptyList(),
                enemiesRemaining = 0,
                isEnemyTargeted = false,
                effects = EffectsSnapshot(),
                profile = prefs.getProfileSnapshot(),
                newBestAchieved = false
            )
        }
    }

    fun continueToNextWave() {
        val state = _uiState.value
        val summary = state.player.waveSummary ?: return
        val nextWave = summary.nextWave

        targetManager.spawnWave(nextWave)
        waveStartKills = state.player.kills
        waveStartShotsFired = state.player.shotsFired
        waveStartShotsHit = state.player.shotsHit
        waveBestCombo = 0
        pendingWaveDelaySec = 0f

        audioManager.play(SoundEffect.WAVE_UP, 0.85f)
        effectsManager.addKillFeed("Wave $nextWave Deployed!", 0xFF00F0FF)

        _uiState.update {
            it.copy(
                player = it.player.copy(
                    wave = nextWave,
                    isWaveComplete = false,
                    waveSummary = null
                ),
                enemiesRemaining = targetManager.combatRemainingCount
            )
        }
        startLoopIfNeeded()
    }

    fun pauseGame() {
        isFireHeld = false
        _uiState.update {
            if (it.screen == AppScreen.GAME && !it.player.isGameOver) {
                it.copy(player = it.player.copy(isPaused = true))
            } else it
        }
    }

    fun resumeGame() {
        orientationTracker.start()
        movementTracker.start()
        _uiState.update {
            if (it.screen == AppScreen.GAME && !it.player.isGameOver) {
                it.copy(player = it.player.copy(isPaused = false))
            } else it
        }
        startLoopIfNeeded()
    }

    fun onHostPause() {
        isFireHeld = false
        if (_uiState.value.screen == AppScreen.GAME && !_uiState.value.player.isGameOver && !_uiState.value.player.isWaveComplete) {
            _uiState.update { it.copy(player = it.player.copy(isPaused = true)) }
        }
        audioManager.pauseMusic()
        orientationTracker.stop()
        movementTracker.stop()
        stopLoop()
    }

    fun onHostResume() {
        audioManager.resumeMusic()
        if (_uiState.value.screen == AppScreen.GAME) {
            orientationTracker.start()
            movementTracker.start()
            startLoopIfNeeded()
        }
    }

    fun recenterView() {
        orientationTracker.recenter()
        audioManager.vibrateUi()
        audioManager.play(SoundEffect.HIT_MARKER, 0.45f, 1.35f)
        effectsManager.addKillFeed("View Re-centered", 0xFF00F0FF)
    }

    fun onFirePressed() {
        val state = _uiState.value
        if (state.screen != AppScreen.GAME || state.player.isPaused || state.player.isWaveComplete || state.player.isGameOver) return
        isFireHeld = true
        tryFireShot()
    }

    fun onFireReleased() {
        isFireHeld = false
    }

    fun triggerReload() {
        val p = _uiState.value.player
        if (_uiState.value.screen != AppScreen.GAME || p.isPaused || p.isGameOver) return
        if (p.isReloading || p.ammoInMag >= p.equippedWeapon.magSize) return

        reloadElapsedMs = 0L
        audioManager.play(SoundEffect.RELOAD_OUT, 0.85f)
        audioManager.vibrateUi()
        _uiState.update {
            it.copy(
                player = it.player.copy(
                    isReloading = true,
                    reloadProgress = 0f
                )
            )
        }
    }

    fun cycleWeapon() {
        val p = _uiState.value.player
        if (_uiState.value.screen != AppScreen.GAME || p.isPaused || p.isGameOver) return
        val next = WeaponConfig.nextWeapon(p.equippedWeapon)
        selectWeaponInGame(next)
    }

    fun selectWeaponInGame(weapon: WeaponType) {
        val p = _uiState.value.player
        if (_uiState.value.screen != AppScreen.GAME || p.isPaused || p.isGameOver) return
        if (weapon == p.equippedWeapon) return

        // Preserve current weapon magazine count across swaps
        weaponAmmoPool[p.equippedWeapon] = p.ammoInMag
        val restoredAmmo = weaponAmmoPool[weapon] ?: weapon.magSize
        prefs.selectedGun = weapon
        isFireHeld = false
        reloadElapsedMs = 0L
        audioManager.play(SoundEffect.RELOAD_OUT, 0.55f, 1.35f)
        audioManager.vibrateUi()
        effectsManager.addKillFeed("Equipped ${weapon.shortName}", 0xFF00F0FF)

        _uiState.update {
            it.copy(
                player = it.player.copy(
                    equippedWeapon = weapon,
                    ammoInMag = restoredAmmo,
                    isReloading = false,
                    reloadProgress = 0f
                )
            )
        }
    }

    fun triggerHeal() {
        val p = _uiState.value.player
        if (_uiState.value.screen != AppScreen.GAME || p.isPaused || p.isWaveComplete || p.isGameOver) return
        if (p.isHealing || p.medkitCooldownSec > 0.01f || p.hp >= p.maxHp) return

        healElapsedMs = 0L
        audioManager.vibrateUi()
        _uiState.update {
            it.copy(
                player = it.player.copy(
                    isHealing = true,
                    healProgress = 0f
                )
            )
        }
    }

    fun triggerEmote() {
        val state = _uiState.value
        if (state.screen != AppScreen.GAME || state.player.isPaused || state.player.isGameOver) return
        audioManager.play(SoundEffect.EMOTE_CHIME, 0.78f)
        audioManager.vibrateUi()
        effectsManager.triggerEmote(
            state.player.equippedEmote,
            viewportWidth * 0.5f,
            viewportHeight * 0.5f
        )
    }

    private fun tryFireShot() {
        val state = _uiState.value
        val p = state.player
        if (p.isPaused || p.isWaveComplete || p.isGameOver || p.isReloading) return

        val nowMs = System.currentTimeMillis()
        if (nowMs - lastShotTimeMs < p.equippedWeapon.fireIntervalMs) return

        if (p.ammoInMag <= 0) {
            lastShotTimeMs = nowMs
            audioManager.play(SoundEffect.EMPTY_CLICK, 0.8f)
            triggerReload()
            return
        }

        lastShotTimeMs = nowMs
        val weapon = p.equippedWeapon
        val remainingAmmo = p.ammoInMag - 1

        audioManager.playWeaponShot(weapon)
        effectsManager.triggerFire(weapon)

        val hit = targetManager.tryHitAtCenter(
            weapon = weapon,
            relativeQuat = orientationTracker.getRelativeQuaternion(),
            screenWidth = viewportWidth,
            screenHeight = viewportHeight,
            density = viewportDensity
        )

        var newScore = p.score
        var newKills = p.kills
        var newHits = p.shotsHit
        var newShield = p.shield
        var newCombo = p.comboCount
        var newMultiplier = p.comboMultiplier
        var newComboTimer = p.comboTimerSec
        var newMisses = p.consecutiveMisses
        var newBestCombo = p.bestCombo

        weaponAmmoPool[weapon] = remainingAmmo

        if (hit != null) {
            newHits += 1
            newMisses = 0
            effectsManager.triggerHit(
                screenX = hit.screenX,
                screenY = hit.screenY,
                damage = hit.damageDealt,
                isCrit = hit.isCrit,
                isKill = hit.isKilled
            )

            if (hit.isKilled) {
                newKills += 1
                newCombo += 1
                if (newCombo > newBestCombo) newBestCombo = newCombo
                if (newCombo > waveBestCombo) waveBestCombo = newCombo
                newMultiplier = PlayerState.multiplierForCombo(newCombo)
                newComboTimer = PlayerState.COMBO_WINDOW_SEC
                val boostedScore = (hit.scoreAwarded * newMultiplier).toInt()
                newScore += boostedScore
                audioManager.play(SoundEffect.KILL_POP, 0.9f)
                audioManager.vibrateKill()

                val burstColor = when (hit.enemyType) {
                    EnemyType.HEAVY_BOT -> 0xFFFF4D00
                    EnemyType.POPUP_TARGET -> 0xFF00E676
                    EnemyType.SCOUT_DRONE -> 0xFF00F0FF
                }
                effectsManager.triggerShatterBurst(hit.screenX, hit.screenY, burstColor, 18)
                val comboSuffix = if (newMultiplier > 1.0f) {
                    String.format(" (x%.1f)", newMultiplier)
                } else ""
                effectsManager.addKillFeed(
                    "+$boostedScore ${hit.enemyType.displayName}$comboSuffix",
                    burstColor
                )

                // Heavy Bot shield bonus on kill
                if (hit.droppedShield > 0) {
                    newShield = (newShield + hit.droppedShield).coerceAtMost(p.maxShield)
                    effectsManager.addKillFeed("+${hit.droppedShield} Shield", 0xFF00F0FF)
                }
            } else {
                // Non-lethal hits keep an active combo window alive slightly
                if (newCombo > 0) {
                    newComboTimer = (newComboTimer + 0.5f).coerceAtMost(PlayerState.COMBO_WINDOW_SEC)
                }
                audioManager.play(SoundEffect.HIT_MARKER, 0.8f)
                audioManager.vibrateHit()
            }
        } else {
            newMisses += 1
            if (newCombo > 0 && newMisses >= PlayerState.COMBO_MISS_RESET_LIMIT) {
                if (newCombo >= 2) {
                    effectsManager.addKillFeed("Combo Reset", 0xFFFFD600)
                }
                newCombo = 0
                newMultiplier = 1.0f
                newComboTimer = 0f
                newMisses = 0
            }
        }

        _uiState.update {
            it.copy(
                player = it.player.copy(
                    ammoInMag = remainingAmmo,
                    shotsFired = it.player.shotsFired + 1,
                    shotsHit = newHits,
                    score = newScore,
                    kills = newKills,
                    shield = newShield,
                    comboCount = newCombo,
                    comboMultiplier = newMultiplier,
                    comboTimerSec = newComboTimer,
                    consecutiveMisses = newMisses,
                    bestCombo = newBestCombo
                )
            )
        }

        // Auto-reload when magazine hits zero
        if (remainingAmmo <= 0) {
            triggerReload()
        }
    }

    private fun startLoopIfNeeded() {
        if (gameLoopJob?.isActive == true) return
        gameLoopJob = viewModelScope.launch {
            var lastNano = System.nanoTime()
            while (isActive) {
                val nowNano = System.nanoTime()
                val deltaSec = ((nowNano - lastNano) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNano = nowNano

                stepFrame(deltaSec)
                delay(16L)
            }
        }
    }

    private fun stopLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = null
    }

    private fun stepFrame(deltaSec: Float) {
        val snapshot = _uiState.value
        if (snapshot.screen != AppScreen.GAME) return

        val p = snapshot.player
        if (p.isPaused || p.isWaveComplete || p.isGameOver) {
            return
        }

        val deltaMs = (deltaSec * 1000f).toLong()

        // Full-auto support (SMG)
        if (isFireHeld && p.equippedWeapon.isFullAuto) {
            tryFireShot()
        }

        var hp = _uiState.value.player.hp
        var shield = _uiState.value.player.shield
        var medkitCooldownSec = (_uiState.value.player.medkitCooldownSec - deltaSec).coerceAtLeast(0f)
        var wave = _uiState.value.player.wave
        var ammo = _uiState.value.player.ammoInMag
        var isReloading = _uiState.value.player.isReloading
        var reloadProgress = _uiState.value.player.reloadProgress
        var isHealing = _uiState.value.player.isHealing
        var healProgress = _uiState.value.player.healProgress
        var comboCount = _uiState.value.player.comboCount
        var comboMultiplier = _uiState.value.player.comboMultiplier
        var comboTimerSec = _uiState.value.player.comboTimerSec
        var consecutiveMisses = _uiState.value.player.consecutiveMisses
        var timeLeft = (_uiState.value.player.roundTimeRemainingSec - deltaSec).coerceAtLeast(0f)

        // Decay combo timer while active
        if (comboCount > 0) {
            comboTimerSec = (comboTimerSec - deltaSec).coerceAtLeast(0f)
            if (comboTimerSec <= 0f) {
                comboCount = 0
                comboMultiplier = 1.0f
                consecutiveMisses = 0
            }
        }

        // Update reload timer
        if (isReloading) {
            reloadElapsedMs += deltaMs
            val dur = _uiState.value.player.equippedWeapon.reloadDurationMs.coerceAtLeast(100L)
            reloadProgress = (reloadElapsedMs.toFloat() / dur).coerceIn(0f, 1f)
            if (reloadElapsedMs >= dur) {
                isReloading = false
                reloadProgress = 0f
                reloadElapsedMs = 0L
                ammo = _uiState.value.player.equippedWeapon.magSize
                weaponAmmoPool[_uiState.value.player.equippedWeapon] = ammo
                audioManager.play(SoundEffect.RELOAD_RACK, 0.85f)
            }
        }

        // Update unlimited medkit healing timer (triggers 5s cooldown on completion)
        if (isHealing) {
            healElapsedMs += deltaMs
            healProgress = (healElapsedMs.toFloat() / PlayerState.HEAL_DURATION_MS).coerceIn(0f, 1f)
            if (healElapsedMs >= PlayerState.HEAL_DURATION_MS) {
                isHealing = false
                healProgress = 0f
                healElapsedMs = 0L
                val healed = (hp + PlayerState.MEDKIT_HEAL_AMOUNT).coerceAtMost(p.maxHp) - hp
                hp += healed
                medkitCooldownSec = PlayerState.MEDKIT_COOLDOWN_SEC
                audioManager.play(SoundEffect.HEAL_CHIME, 0.88f)
                audioManager.vibrateHeal()
                effectsManager.triggerHeal(healed, viewportWidth * 0.5f, viewportHeight * 0.5f)
            }
        }

        // Update enemies & attack telegraphs according to selected difficulty mode
        val targetEvents = targetManager.tick(deltaSec, wave, _uiState.value.player.difficulty)
        if (targetEvents.startedTelegraph) {
            audioManager.play(SoundEffect.ENEMY_WARNING, 0.6f)
        }
        if (targetEvents.incomingDamage > 0) {
            var remainingDmg = targetEvents.incomingDamage
            if (shield > 0) {
                val absorbed = remainingDmg.coerceAtMost(shield)
                shield -= absorbed
                remainingDmg -= absorbed
            }
            if (remainingDmg > 0) {
                hp = (hp - remainingDmg).coerceAtLeast(0)
                // Direct HP hit resets combo (shield absorbs protect your streak!)
                if (comboCount > 0) {
                    if (comboCount >= 2) {
                        effectsManager.addKillFeed("Combo Broken", 0xFFFF4D00)
                    }
                    comboCount = 0
                    comboMultiplier = 1.0f
                    comboTimerSec = 0f
                    consecutiveMisses = 0
                }
            }
            audioManager.play(SoundEffect.PLAYER_DAMAGE, 0.95f)
            audioManager.vibrateDamage()
            effectsManager.triggerPlayerDamage()
            effectsManager.addKillFeed("-${targetEvents.incomingDamage} Hit!", 0xFFFF4D00)
        }

        // Show Wave-Completion Screen with breakdown + combo bonus + next-wave preview
        var isWaveComplete = _uiState.value.player.isWaveComplete
        var waveSummary = _uiState.value.player.waveSummary
        var scoreAfterBonus = _uiState.value.player.score

        if (targetEvents.waveCleared) {
            if (pendingWaveDelaySec <= 0f) {
                pendingWaveDelaySec = 0.65f
            } else {
                pendingWaveDelaySec -= deltaSec
                if (pendingWaveDelaySec <= 0f) {
                    isFireHeld = false
                    val currentP = _uiState.value.player
                    val wKills = (currentP.kills - waveStartKills).coerceAtLeast(0)
                    val wShots = (currentP.shotsFired - waveStartShotsFired).coerceAtLeast(0)
                    val wHits = (currentP.shotsHit - waveStartShotsHit).coerceAtLeast(0)
                    val wAcc = if (wShots <= 0) 0 else ((wHits * 100f) / wShots).toInt().coerceIn(0, 100)
                    val comboBonus = PlayerState.waveComboBonus(waveBestCombo)
                    scoreAfterBonus += comboBonus
                    val nextWave = wave + 1
                    val (nextScouts, nextHeavies) = TargetManager.waveComposition(nextWave)

                    waveSummary = WaveSummary(
                        waveCleared = wave,
                        waveKills = wKills,
                        waveAccuracyPercent = wAcc,
                        waveBestCombo = waveBestCombo,
                        comboBonusPoints = comboBonus,
                        nextWave = nextWave,
                        nextScoutCount = nextScouts,
                        nextHeavyCount = nextHeavies
                    )
                    isWaveComplete = true
                    audioManager.play(SoundEffect.WAVE_UP, 0.90f)
                }
            }
        } else {
            pendingWaveDelaySec = 0f
        }

        // Project 3D enemy vectors into current screen space
        val relQuat = orientationTracker.getRelativeQuaternion()
        val projected = targetManager.projectAll(
            relativeQuat = relQuat,
            screenWidth = viewportWidth,
            screenHeight = viewportHeight,
            density = viewportDensity,
            weapon = _uiState.value.player.equippedWeapon
        )
        val targeted = projected.any { it.isTargeted }
        val movement = movementTracker.sample(deltaSec)
        val compassLevel = orientationTracker.getCompassLevel()
        val effects = effectsManager.tick(deltaSec)

        // Check round end conditions
        val isEliminated = hp <= 0
        val isTimeUp = timeLeft <= 0f
        val isGameOver = isEliminated || isTimeUp
        var newBest = _uiState.value.newBestAchieved
        var bestScore = _uiState.value.player.bestScore
        var bestWave = _uiState.value.player.bestWave
        var latestProfile = _uiState.value.profile

        if (isGameOver) {
            isFireHeld = false
            val currentP = _uiState.value.player
            newBest = prefs.recordRunCompleted(
                score = scoreAfterBonus,
                wave = wave,
                kills = currentP.kills,
                shotsFired = currentP.shotsFired,
                shotsHit = currentP.shotsHit,
                runBestCombo = currentP.bestCombo
            )
            bestScore = prefs.bestScore
            bestWave = prefs.bestWave
            latestProfile = prefs.getProfileSnapshot()
            if (isEliminated) {
                audioManager.play(SoundEffect.PLAYER_DAMAGE, 1.0f, 0.72f)
            } else {
                audioManager.play(SoundEffect.WAVE_UP, 0.9f, 1.05f)
            }
        }

        _uiState.update {
            it.copy(
                player = it.player.copy(
                    hp = hp,
                    shield = shield,
                    medkitCooldownSec = medkitCooldownSec,
                    wave = wave,
                    score = scoreAfterBonus,
                    ammoInMag = ammo,
                    isReloading = isReloading,
                    reloadProgress = reloadProgress,
                    isHealing = isHealing,
                    healProgress = healProgress,
                    comboCount = comboCount,
                    comboMultiplier = comboMultiplier,
                    comboTimerSec = comboTimerSec,
                    consecutiveMisses = consecutiveMisses,
                    roundTimeRemainingSec = timeLeft,
                    bestScore = bestScore,
                    bestWave = bestWave,
                    isWaveComplete = isWaveComplete,
                    waveSummary = waveSummary,
                    isGameOver = isGameOver,
                    endReason = if (isEliminated) RoundEndReason.ELIMINATED else RoundEndReason.TIME_UP
                ),
                projectedEnemies = projected,
                enemiesRemaining = targetManager.combatRemainingCount,
                isEnemyTargeted = targeted,
                movement = movement,
                compassLevel = compassLevel,
                effects = effects,
                profile = latestProfile,
                newBestAchieved = newBest
            )
        }
    }

    override fun onCleared() {
        stopLoop()
        orientationTracker.stop()
        movementTracker.stop()
        audioManager.release()
        super.onCleared()
    }
}
