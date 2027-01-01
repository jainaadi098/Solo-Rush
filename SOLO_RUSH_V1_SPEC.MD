# Solo Rush V1 — Master Technical Specification (`SOLO_RUSH_V1_SPEC.MD`)

> Canonical specification merged from `solo_rush_spec.md` and `spec.md`, verified directly against the current V1 codebase (`versionCode = 1`, `versionName = "1.0"`).

---

## 1. Overview, Constraints & Build Metadata
- **App Name:** Solo Rush
- **Package / Application ID:** `com.jainaadi098.solorush`
- **Version:** `1.0` (`versionCode = 1`)
- **Platform:** Native Android (`Kotlin 2.0.21`, `Jetpack Compose`, `CameraX 1.4.1`)
- **SDK Targets:** `minSdk = 26` (Android 8.0+), `compileSdk = 35`, `targetSdk = 35`, Java/Kotlin target `17`
- **Network:** 100% Offline-First. **Do NOT request `INTERNET` permission.**
- **Permissions (`AndroidManifest.xml`):**
  - `android.permission.CAMERA` (runtime-requested on Start, with denial warning & `RETRY` action in Lobby)
  - `android.permission.VIBRATE`
  - Optional features (`android:required="false"`): `android.hardware.camera.any`, `android.hardware.sensor.gyroscope`
- **Target Device:** Realme 8 5G (4 GB RAM, Android 12/13+) — pure Jetpack Compose `Canvas` overlay over `CameraX` with zero native 3D engine dependencies for high FPS and low memory overhead.
- **Orientation:** Locked to `sensorLandscape` (AR Shooter two-thumb controls, flips smoothly both ways).
- **Display & Wake Lock:** Immersive sticky fullscreen (`WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`, `shortEdges` cutout mode in `values-v28/themes.xml`), plus `FLAG_KEEP_SCREEN_ON` enabled strictly during `GameScreen`.
- **CI / Build System:** GitHub Actions (`.github/workflows/build.yml`) running `gradle testDebugUnitTest assembleDebug --no-daemon --stacktrace` on JDK 17 + Gradle `8.11.1`, uploading `app/build/outputs/apk/debug/app-debug.apk`.

### Pinned Dependency Matrix (`gradle/libs.versions.toml`)
| Artifact / Plugin | Version |
|---|---| 
| Android Gradle Plugin (`agp`) | `8.7.3` |
| Kotlin & Compose Compiler Plugin | `2.0.21` |
| `androidx.core:core-ktx` | `1.15.0` |
| `androidx.lifecycle:*` (`runtime-ktx`, `runtime-compose`, `viewmodel-compose`) | `2.8.7` |
| `androidx.activity:activity-compose` | `1.9.3` |
| `androidx.compose:compose-bom` (`ui`, `ui-graphics`, `ui-tooling-preview`, `foundation`, `animation`, `material3`) | `2024.12.01` |
| `androidx.camera:*` (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`) | `1.4.1` |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | `1.9.0` |
| `junit:junit` (test) | `4.13.2` |

---

## 2. Visual Theme & Bundled Assets
- **Color Palette (Dark Tactical Neon — `ui/theme/Theme.kt`):**
  - **Electric Cyan (Primary / Crosshair / Shield / Accent):** `#00F0FF`
  - **Tactical Red-Orange (Danger / Enemy / Damage / Kill):** `#FF4D00`
  - **Neon Green (Safe / Full HP / Heal / Bonus Target / Easy Mode):** `#00E676`
  - **Warning Yellow (Crit / Mid HP / Medkit Cooldown):** `#FFD600`
  - **Deep Obsidian (Base Background):** `#0B0F19`
  - **Translucent HUD Surface (`SurfaceDark` / `SurfaceStrong`):** `#0B0F19` at ~70% / ~85% opacity
  - **Typography:** Crisp `#FFFFFF` primary, `0xB3FFFFFF` muted secondary
- **Bundled Assets (`app/src/main/res/`):**
  - **Launcher Icons (`ic_launcher`, `ic_launcher_round`, adaptive `ic_launcher_foreground`):** Generated across `mipmap-mdpi`, `mipmap-hdpi`, `mipmap-xhdpi`, `mipmap-xxhdpi`, `mipmap-xxxhdpi`, plus `mipmap-anydpi-v26` XMLs over `#0B0F19`.
  - **Lobby Background:** `drawable-nodpi/lobby_bg.png` overlaid with a lightweight animated Compose `Canvas` layer (`LobbyBackdrop.kt`) featuring a radial vignette, traveling cyan horizontal scanline sweep, pulsing floor glow, counter-rotating corner radar arcs, tactical L-brackets, and `32` drifting cyan/orange bokeh particles.
  - **Targets, Weapons & HUD Graphics:** Rendered procedurally in Compose `Canvas` (`HudWidgets.kt`) with high-contrast dark fills and glowing neon borders for clear visibility in both dark and bright rooms.
  - **Audio:** Zero external MP3/OGG files—all SFX and looping background music are synthesized in memory as 16-bit mono `22050 Hz` PCM (`AudioManager.kt`).

---

## 3. Decoupled Project Architecture
```text
app/src/main/java/com/jainaadi098/solorush/
├── MainActivity.kt                  # Edge-to-edge immersive entry point
├── core/
│   ├── Math3D.kt                    # DroneBounds, Vec3, Quat (+ fromBasis), DroneBasis, Projection3D, RayObbIntersection
│   └── PreferencesManager.kt        # Offline SharedPreferences profile, loadout, difficulty & audio persistence
├── camera/
│   └── CameraController.kt          # Rear-camera CameraX PreviewView wrapper (COMPATIBLE mode)
├── sensor/
│   ├── OrientationTracker.kt        # TYPE_ROTATION_VECTOR / GAME_ROTATION_VECTOR, alignToHorizon(), recenter(), compass level
│   └── MovementTracker.kt           # TYPE_LINEAR_ACCELERATION figure-8 weapon bob & movement spread
├── audio/
│   └── AudioManager.kt              # Procedural PCM SoundPool SFX + looping static AudioTrack BGM + Vibrator haptics
├── game/
│   ├── WeaponConfig.kt              # WeaponType (4 guns), EmoteType (3 emotes), cycling helper
│   ├── PlayerState.kt               # DifficultyMode, WaveSummary, PlayerState, combo & unlimited medkit constants
│   ├── EffectsManager.kt            # Recoil curves, bloom, shake, tracers, muzzle flash, sparks, rings, texts, kill feed
│   ├── TargetManager.kt             # Decoupled wave spawning, Easy/Hard movement, 3 behaviors, exact ray-OBB hits
│   └── GameViewModel.kt             # Fixed-step ~60 FPS loop, lifecycle pause/resume, weapon swaps, combos, persistence
└── ui/
    ├── SoloRushApp.kt               # Screen routing, CAMERA permission launcher, wake lock, LifecycleEventObserver
    ├── theme/Theme.kt               # SoloRushColors & Material 3 dark theme
    ├── components/
    │   ├── LobbyBackdrop.kt         # lobby_bg.png + animated Canvas neon overlays
    │   └── HudWidgets.kt            # 2D targets + HP bars, off-screen chevrons, RoomMiniMap, CompassLevelIndicator, Crosshair, Weapons
    └── screens/
        ├── LobbyScreen.kt           # Loadout, 4-weapon selector, Easy/Hard toggle, emotes, audio sliders, Profile & Start
        ├── GameScreen.kt            # Live AR camera view, canvas overlays, dual SHD/HP HUD, controls, overlays host
        ├── PauseMenuOverlay.kt      # Resume, Restart, Re-center, independent SFX/Music mute + volume sliders, Exit Lobby
        ├── WaveCompleteOverlay.kt   # Wave breakdown, streak bonus & next-wave enemy preview
        ├── GameOverOverlay.kt       # Run summary (score, wave, kills, accuracy, best combo, best score), Lobby & Play Again
        └── ProfileOverlay.kt        # Persistent offline stats & two-step Reset Stats confirmation
```

---

## 4. Screens, HUD & User Flow

### 4.1 Lobby Screen (`LobbyScreen`)
- **Top Bar:** `SOLO RUSH` title + `V1 OFFLINE AR` badge, persisted `BEST` score & `WAVE` badges, `PROFILE` button (opens `ProfileOverlay`), and quick toggles for `SFX`, `BGM`, and `VIBE`.
- **Left Column:**
  - **Equipped Loadout Card:** Live silhouette preview (`WeaponPreviewGraphic`), weapon name/tag, and visual stat bars (`DMG`, `RATE`, `MAG`).
  - **Emote Selector:** `WAVE` (`👋`), `SPARK` (`⚡`), and `FIRE` (`🔥`).
- **Right Column:**
  - **4-Weapon Selector Row:** `PISTOL`, `AR`, `SMG`, `SHOTGUN` (compact cards showing damage and magazine size).
  - **Difficulty Mode Toggle:** **`EASY · STABLE`** (targets stay fixed at spawn) vs **`HARD · MOVING`** (targets move/strafe/swoop).
  - **Independent Audio Mixer Row:** Inline `SFX` and `BGM` volume sliders (`0–100%`).
  - **Permission Warning Banner (conditional):** Shown with a `RETRY` button if `CAMERA` permission was denied.
  - **Bottom Actions:** Disabled `LOCAL MULTIPLAYER / COMING SOON` static chip + prominent cyan `START` button.

### 4.2 AR Game Screen (`GameScreen`)
- **Layer Stack (strict Compose Z-order):**
  1. Full-screen rear `CameraX` `PreviewView` (`FILL_CENTER`, `COMPATIBLE` TextureView) with subtle `14%` obsidian tint for neon contrast.
  2. World-space Compose `Canvas` (screen-shake offset): flat neon targets + floating HP bars, off-screen directional edge chevrons, expanding impact shock rings, and shatter particles.
  3. Floating damage & `+40 HP` heal numbers.
  4. Procedural `WeaponOverlay` (sway/figure-8 bob, exponential recoil kick/pitch/drift, reload dip, 6-spike muzzle flash, ejected shell spark, bullet tracer).
  5. Feedback vignettes: red radial damage flash, pulsing low-HP border (`1..25 HP`), and `#00E676` heal edge glow.
  6. Exact-center `CrosshairOverlay` (expands with movement + recoil bloom, turns `#FF4D00` on OBB lock, renders diagonal `X` hit marker: white hit / `#FFD600` crit / `#FF4D00` kill).
  7. `1.5 s` bounce/scale-in active Emote overlay.
  8. Safe-area-padded two-thumb HUD controls:
     - **Top Left:** `II PAUSE` button + fading mini kill feed (`<= 4` entries, `2.6 s` TTL).
     - **Top Center:** `WAVE`, `LEFT`, `SCORE`, `TIME` bar + compact decaying combo streak pill (`x1.5`–`x3.0`) when `comboCount >= 2`.
     - **Top Right:** `⌖ RE-CENTER` button, **`RoomMiniMap`** (`92 dp` top-view radar), **`CompassLevelIndicator`** (cardinal heading + degrees + `LVL`/`TILT` + horizon bubble gauge), and `No Gyro Detected` notice if hardware sensor is missing.
     - **Bottom Left:** **Unlimited Health Kit button** (`5 s` cooldown sweep ring + live `5s` → `1s` / `WAIT`, `HEAL`, `MEDKIT`, or `FULL` label) + Emote trigger button.
     - **Bottom Center:** Dual labeled tactical indicators — slim **`SHD X/50`** (`#00F0FF`, absorbs damage first) above **`HP X/100`** (smoothly lerped `#00E676` → `#FFD600` → `#FF4D00`).
     - **Bottom Right:** Mid-game weapon switch pill (`⇄ <SHORT_NAME>`), circular Reload button (`ammo/mag` + reload sweep ring, auto-reloads when empty), and large `92 dp` `FIRE` thumb button supporting tap (Pistol/Shotgun) and press-and-hold auto-fire (AR/SMG).

### 4.3 Overlays
- **Pause Menu (`PauseMenuOverlay`):** `RESUME`, `RESTART`, `RE-CENTER`, `EXIT LOBBY`, plus independent `SFX` and `MUSIC` mute toggles and volume sliders (`0–100%`).
- **Wave-Completion Screen (`WaveCompleteOverlay`):** Triggers `0.65 s` after clearing all combat targets in a wave. Displays `WAVE KILLS`, `ACCURACY`, `BEST STREAK`, `BONUS` (`+50 × waveBestCombo` if `>= 2`), **Next Wave Preview** (exact `Scout` and `Heavy` counts), and `DEPLOY WAVE N`.
- **Game-Over Screen (`GameOverOverlay`):** Triggers when `HP == 0` (`ELIMINATED`) or round timer hits `0:00` (`ROUND COMPLETE`). Shows `SCORE`, `WAVE`, `KILLS`, `ACCURACY`, `BEST COMBO`, `BEST SCORE`, `NEW BEST` badge, `LOBBY`, and `PLAY AGAIN`.
- **Operator Profile (`ProfileOverlay`):** Offline lifetime stats (`TOTAL KILLS`, `ACCURACY`, `HIGHEST WAVE`, `BEST SCORE`, `BEST COMBO`, `TOTAL RUNS`) with two-step `RESET STATS` confirmation.

---

## 5. Sensors, Compass Level, Auto-Horizontal Alignment & 3D Math

### 5.1 Coordinate System & Camera Projection (`Math3D.kt`)
- **View-space convention:** Camera at `(0, 0, 0)`, `+X` right, `+Y` up, **`-Z` forward**.
- **Display rotation compensation:** `fullQuat = (deviceQuat * Quat.forDisplayRotation(rotationCode)).normalized()` handles both `ROTATION_90` and `ROTATION_270` seamlessly.
- **Relative orientation:** `qRel = (originFullQuat.inverse() * smoothedFullQuat).normalized()`, smoothed with quaternion `slerp` (`smoothingAlpha = 0.28f`).
- **Perspective projection (`65°` horizontal FOV):**
  - `viewPos = qRel.inverse().rotate(originPos)`
  - **Strict behind-camera culling:** If `depth = -viewPos.z <= 0.15 m`, the target is **never** projected onto the screen and is routed strictly to the screen-edge directional indicator arrow (`atan2(-viewPos.y, viewPos.x)`, defaulting straight down if directly behind).

### 5.2 Auto-Horizontal Alignment & Manual Fallback (`OrientationTracker.kt`)
- Prefers `Sensor.TYPE_ROTATION_VECTOR` (gravity + compass yaw) with fallback to `Sensor.TYPE_GAME_ROTATION_VECTOR`.
- **On `START` (`alignToHorizon()`):** Extracts the horizontal heading vector from `lookWorld` in Android's ENU world frame (`+X` East, `+Y` North, `+Z` Up) and constructs a gravity-leveled origin quaternion (`pitch = 0°`, `roll = 0°`) via `Quat.fromBasis(right, worldUp, -forward)`.
- **Lying-Down Safety:** If the player is pointing nearly straight up or down (`horizFwd.length() < 0.15f`), `buildHorizontalOrigin` preserves the raw `fullQuat` instead of forcing horizon lock.
- **Manual `RE-CENTER` (`recenter()`):** Captures the exact current `fullQuat` as the new origin at any time mid-game for drift correction or arbitrary lying-down angles.
- **Live Compass Level (`CompassLevelSnapshot`):** Computes heading (`0..359°`, mapped to `N/NE/E/SE/S/SW/W/NW`), pitch (`-90..+90°`), roll (`-90..+90°`), and `isLevel` (`|pitch| <= 6° && |roll| <= 6°`) for `CompassLevelIndicator`.

### 5.3 Room Bounds & Exact Hitbox (`DroneBounds`, `RayObbIntersection`)
- **Spawn distances:** `4 m`, `5 m`, `7 m`, or `8 m` horizontally, yaw within `±50°`, min inter-target spacing `1.9 m`.
- **Vertical stop range:** Strictly clamped to `[-1.0 m, +1.0 m]` (`2.0 m` total vertical range).
- **Room movement envelope (`HARD` mode):** Radius `2.6 m–8.4 m`, yaw `±58°`.
- **Exact Ray-OBB Hitbox:** Slab-method center-ray intersection against orthonormal `DroneBasis` with bounds `1.000 m (X) × 0.206 m (Y) × 0.886 m (Z)` (half-extents `0.500 × 0.103 × 0.443 m`), scaled by `spawnScale * enemy.type.modelScale`. Crit zone: `|localHit.x| <= 0.20 m && |localHit.y| <= 0.103 m`.

### 5.4 Situational Awareness
- **`RoomMiniMap` (`92 dp` circular radar):** Displays `4 m / 5 m / 7 m / 8 m` rings, `65°` FOV cone facing up, player center chevron, and radially clamped live target blips in camera-relative XZ space (`+X` right, `-Z` up). Color-coded cyan (Scout), orange/pulsing (Heavy or urgent threat), yellow (swooper), green (bonus target).
- **Off-Screen Directional Chevrons:** Clamped to screen edge with `#FF4D00` pulsing threat halos when telegraphing, bursting, or swooping inward.

---

## 6. Weapons, Combat Loop, Targets & Progression

### 6.1 Offline Weapons (`WeaponConfig.kt`)
| Weapon | Short | Mag | Dmg / Crit | Fire Interval | Mode | Reload | Recoil Kick / Recovery | Pitch / Lateral | Shake |
|---|---|---|---|---|---|---|---|---|---|
| **Pistol** | `PISTOL` | `12` | `25` / `38` | `210 ms` | Semi | `1.15 s` | `0.92` / `9.5` | `6.2°` / `1.6` | `3.8` |
| **Assault Rifle** | `AR` | `24` | `22` / `34` | `135 ms` | Auto | `1.55 s` | `0.85` / `7.0` | `5.4°` / `3.8` | `4.6` |
| **SMG** | `SMG` | `30` | `15` / `23` | `95 ms` | Auto | `1.45 s` | `0.60` / `8.4` | `4.0°` / `5.2` | `3.0` |
| **Shotgun** | `SHOTGUN` | `6` | `60` / `85` | `560 ms` | Semi | `1.85 s` | `1.75` / `4.8` | `10.5°` / `2.8` | `11.0` |

- Switching weapons mid-game (`cycleWeapon()`) preserves each weapon's remaining magazine ammo (`weaponAmmoPool`) and cancels any in-progress reload.
- Auto-reloads when a magazine reaches `0`.

### 6.2 Enemy Archetypes & Flat Visuals (`TargetManager.kt` & `HudWidgets.kt`)
| Archetype | HP | Attack | Base Interval | Score | Scale | Visual Silhouette | Special |
|---|---|---|---|---|---|---|---|
| **Scout Drone** | `50` | `8 dmg` | `4.2 s` | `100` | `1.00×` | Glowing cyan/orange hexagon + rotor fins + eye core | Core target |
| **Heavy Bot** | `120` | `15 dmg` | `5.2 s` | `250` | `1.18×` | Armored octagon + visor plate + cyan shoulder braces | Wave 2+, `+25 Shield` on kill |
| **Pop-up Target** | `25` | None | — | `150` | `0.86×` | Rotating neon green bullseye ring | `6.5 s` lifetime bonus |

- **Wave Composition (`waveComposition(wave)`):**
  - Scouts: `(2 + wave).coerceAtMost(4)` (`3` in Wave 1, `4` in Wave 2+)
  - Heavies: `0` in Wave 1, `1` in Wave 2, `((wave - 1) / 2 + 1).coerceAtMost(2)` in Wave 3+
  - Attack speed scales by `(1 - (wave - 1) * 0.05).coerceAtLeast(0.65)`.
- **Difficulty Behaviors:**
  - **`EASY`:** Targets remain completely fixed at their spawned 3D positions (`bankDeg = 0f`) while still telegraphing (`1.2 s`) and attacking.
  - **`HARD`:** Smooth exponential interpolation across 3 tactical behaviors (mixed every wave):
    1. **`HOVER_BURST`:** Holds range with gentle drift; fires a `3`-round burst (`0.30 s` apart).
    2. **`STRAFE`:** Orbits horizontally across the player's view (`18°/s` Scout, `12°/s` Heavy, `22°/s` Bonus) with subtle wing banking, reversing at `±58°` yaw and after firing.
    3. **`CLOSE_IN_SWOOP`:** Cruises at home ring → swoops inward (`2.6 m–3.3 m`, `1.75 s` lead) → strikes → pulls back to home ring.
- **Interrupt Reward:** Hitting a telegraphing, bursting, or swooping target cancels remaining burst shots, pushes cooldown back (`+1.0 s`), and forces swoopers into `PULLBACK`.

### 6.3 Player Vitals, Combo Scoring & Unlimited Health Kit (`PlayerState.kt`)
- **Round Duration:** `120 s` (`ROUND_DURATION_SEC = 120f`).
- **HP & Shield:** `100` max HP, `50` max Shield (starts at `25`; absorbs incoming damage before HP).
- **Unlimited Health Kit:** No per-match charge limit. Restores **`+40 HP`** over **`1.5 s`** (progress ring), then enters a **`5.0 s` cooldown** (`MEDKIT_COOLDOWN_SEC = 5.0f`) shown with a live countdown (`5s` → `1s`) and sweep ring.
- **Kill Streaks & Combo Multipliers (`5.0 s` window):**
  - `0–1` kills: `1.0x` | `2–3`: `1.5x` | `4–5`: `2.0x` | `6–7`: `2.5x` | `8+`: `3.0x`
  - Non-lethal hits grant `+0.5 s` combo timer top-up.
  - Resets on timeout, **`4` consecutive misses**, or **unshielded HP damage** (shield absorbs protect active streaks).
  - Wave-clear streak bonus: `waveBestCombo * 50` (when `waveBestCombo >= 2`).

---

## 7. Effects, Movement & Procedural Offline Audio
- **Effects (`EffectsManager.kt`):** Frame-rate-independent exponential recoil recovery, lateral auto-fire drift, barrel pitch climb, 6-spike muzzle flash (`70–92 ms`), ejected brass shell spark, bullet tracer, expanding impact shock rings, shatter particle bursts (capped at `72`), floating damage/heal numbers, red vignette / low-HP pulse (`<= 25 HP`), green heal glow, emote bounce (`1.5 s`), and fading kill feed (`4` items max).
- **Movement (`MovementTracker.kt`):** `Sensor.TYPE_LINEAR_ACCELERATION` (no `ACTIVITY_RECOGNITION` permission) drives figure-8 weapon sway bob and crosshair spread.
- **Procedural Audio (`AudioManager.kt`, 16-bit mono `22050 Hz` PCM):**
  - **`SoundPool` SFX (synthesized into `cacheDir/sfx/*.wav` at startup):** `PISTOL_SHOT`, `RIFLE_SHOT`, `SMG_SHOT`, `SHOTGUN_SHOT`, `HIT_MARKER`, `KILL_POP`, `RELOAD_OUT`, `RELOAD_RACK`, `EMPTY_CLICK`, `HEAL_CHIME`, `ENEMY_WARNING`, `PLAYER_DAMAGE`, `EMOTE_CHIME`, `WAVE_UP`.
  - **Looping Background Music:** Seamless `8.0 s` 120 BPM D-minor tactical electronic loop (sub-bass, synth pad, neon arpeggio, kick, off-beat hi-hat) played via `AudioTrack` (`MODE_STATIC`, `setLoopPoints(0, pcm.size, -1)`).
  - **Independent Controls:** Separate `SFX` and `MUSIC` mute toggles and volume sliders (`0–100%`) synced across Lobby and Pause Menu.
  - **Haptics:** Per-weapon, hit, kill, damage, heal, and UI pulses via `VibratorManager` (API 31+) / `Vibrator` (API 26–30).

---

## 8. Lifecycle & Offline Persistence (`SharedPreferences`)
- **Lifecycle Safety (`ON_PAUSE` / `ON_RESUME`):**
  - `ON_PAUSE`: Pauses active round, stops game loop coroutine, unregisters `OrientationTracker` and `MovementTracker`, pauses looping BGM, and `CameraX` tears down via lifecycle owner.
  - `ON_RESUME`: Resumes BGM (if enabled), re-registers sensors and restarts game loop if on `GameScreen` (stays paused until player taps `RESUME`).
  - `onCleared()`: Cancels game loop, stops sensors, releases `AudioTrack` and `SoundPool`.
- **Persisted Keys (`solo_rush_prefs`):**
  - Records & profile: `best_score`, `best_wave`, `total_kills`, `total_shots_fired`, `total_shots_hit`, `best_combo`, `total_runs`
  - Preferences: `selected_gun`, `selected_emote`, `selected_difficulty`, `audio_enabled`, `music_enabled`, `sfx_volume`, `music_volume`, `haptics_enabled`

---

## 9. Unit Test Coverage
- **Unit Tests (`app/src/test/java/com/jainaadi098/solorush/`):**
  - `Math3DTest.kt`: center projection, pan/pitch sign conventions, behind-camera culling, lying-down re-center, off-screen indicator angle, `2 m` vertical stop clamping, `4 m`→`8 m` distance scaling, `+Z` facing orthonormal/banked basis, exact `1.000 × 0.206 × 0.886 m` OBB hit/miss edges, Wave 1 spawning of all 3 behaviors, `HARD` mode bounds check (240 ticks @ 60 FPS), `EASY` mode fixed-position guarantee, `alignToHorizon()` pitch/roll leveling, and lying-down vertical fallback.
  - `WeaponComboTest.kt`: Assault Rifle specs, 4-weapon cycling loop, combo multiplier curve, wave combo bonus & `waveComposition`, safe lifetime accuracy calculation, and unlimited health kit `5.0 s` cooldown logic.
