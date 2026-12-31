# Solo Rush V1 — Release Technical Specification (`spec.md`)

**Package:** `com.jainaadi098.solorush`  
**Version:** `1.0` (`versionCode = 1`)  
**Platform:** Native Android (`Kotlin` + `Jetpack Compose` + `CameraX`), 100% Offline-First  
**Permissions:** `android.permission.CAMERA` and `android.permission.VIBRATE` only (no `INTERNET` permission)  
**Target Device:** Realme 8 5G (4 GB RAM, Android 12/13+, locked to `sensorLandscape`)  
**Visual Identity:** Dark Tactical Neon — Primary Cyan `#00F0FF`, Tactical Orange `#FF4D00`, Status Green `#00E676`, Obsidian `#0B0F19`

## 1. Architecture & Rendering
- **Lightweight AR Overlay:** Full-screen rear `CameraX` (`PreviewView`) behind a pure Jetpack Compose `Canvas` overlay—zero 3D engine / Filament / GLB native dependencies for rock-solid stability and high FPS on Realme 8 5G.
- **Target Visuals (2D/Flat Compose Canvas):** High-contrast glowing silhouettes anchored in 3D room space (`4 m / 5 m / 7 m / 8 m` spawn distances, `2 m` vertical stop `[-1.0 m, +1.0 m]`) with distance scaling, target-lock corner brackets, telegraph warning rings, and floating HP bars with delayed white damage trail:
  - **Scout Drone:** Hexagonal cyan/orange wireframe silhouette (`50 HP`).
  - **Heavy Bot:** Armored octagonal silhouette (`120 HP`, spawns Wave 2+, grants `+25 Shield` on kill).
  - **Pop-up Target:** Rotating neon green bullseye bonus target (`25 HP`, never attacks).
- **Exact Hit Detection:** Slab-method ray-vs-OBB intersection aligned to target bounds (`1.000 m × 0.206 m × 0.886 m`) with strict behind-camera culling (`depth <= 0.15 m`).

## 2. Difficulty Modes (Lobby Toggle)
- **Easy (`EASY · STABLE`):** Targets remain completely fixed at their spawned 3D positions while still telegraphing and firing.
- **Hard (`HARD · MOVING`):** Targets move smoothly inside room bounds across 3 tactical behaviors: *Hover & Burst*, *Strafe Left/Right*, and *Close-In Swoop*.

## 3. Compass Level & Auto-Horizontal Alignment
- **Sensor Tracking (`OrientationTracker`):** Uses `Sensor.TYPE_ROTATION_VECTOR` (gravity + compass yaw) with fallback to `Sensor.TYPE_GAME_ROTATION_VECTOR`.
- **Auto-Horizontal Alignment on Start:** Tapping **Start** automatically levels the target horizon to the phone's true gravity-aligned horizontal plane (`pitch = 0°`, `roll = 0°`) along the player's current compass yaw heading. Falls back smoothly when pointing nearly straight up/down (lying down).
- **Compass Level Indicator (`CompassLevelIndicator`):** Compact heading (`N/NE/E/...` + degrees), `LVL`/`TILT` status, and artificial horizon bubble gauge inside the top-right HUD stack beside the Radar Mini-Map.
- **Manual Fallback:** **RE-CENTER** button remains available mid-game for sensor drift correction or lying-down play.

## 4. Radar Mini-Map & Situational Awareness
- **Top-View Radar Mini-Map (`RoomMiniMap`):** Circular translucent `92 dp` radar showing `4 m / 5 m / 7 m / 8 m` room range rings, `65°` FOV cone facing up, player chevron, and live camera-relative target blips color-coded by type and urgency.
- **Off-Screen Directional Chevrons:** Screen-edge arrows pointing toward targets outside the FOV with pulsing `#FF4D00` urgency halos when telegraphing/bursting/swooping.

## 5. Combat, Weapons & Unlimited Health Kit
- **4 Offline Weapons (Mid-Game Switching with Per-Weapon Ammo):**
  - **Pistol** (`12` mag, `25`/`38` dmg, semi-auto)
  - **Assault Rifle (`AR`)** (`24` mag, `22`/`34` dmg, full-auto)
  - **SMG** (`30` mag, `15`/`23` dmg, full-auto)
  - **Shotgun** (`6` mag, `60`/`85` dmg, wide spread)
- **Shooting Feel:** Exponential per-weapon recoil kickback/recovery curves, lateral drift, barrel pitch climb, 6-spike muzzle flash, ejected shell spark, tracers, impact shock rings, shatter bursts, and color-coded hit markers.
- **Combo & Streak Scoring:** Consecutive kills scale multiplier (`1.0x` → `1.5x` → `2.0x` → `2.5x` → `3.0x`) with a `5.0 s` window; resets on timeout, `4` consecutive misses, or unshielded HP damage.
- **Unlimited Health Kit (5s Cooldown):** No match cap. Restores `+40 HP` over `1.5 s` with progress ring, then recharges over a `5.0 s` cooldown shown live on the Medkit button (`5s` → `1s` countdown + sweep ring).

## 6. UI Screens, Persistence & Offline Audio
- **Lobby Screen:** Bundled `lobby_bg.png` + animated Compose `Canvas` particles/scanline/brackets, 4-weapon selector + stat bars, **Easy/Hard** mode toggle, emote picker, **Profile** entry, and independent `SFX`/`BGM`/haptics controls.
- **Combat HUD:** Dual `SHD X/50` + `HP X/100` indicators, wave/left/score/timer bar, combo streak pill, kill feed, weapon switch pill, reload ring, fire button, unlimited medkit cooldown button, emote button, `RE-CENTER`, `RoomMiniMap`, and `CompassLevelIndicator`.
- **Pause Menu:** `RESUME`, `RESTART`, `RE-CENTER`, independent `SFX`/`MUSIC` mute + volume sliders, and `EXIT LOBBY`.
- **Wave-Completion Screen:** Wave kills, accuracy, best streak, combo bonus, and next-wave preview.
- **Game-Over Screen:** Final score, wave reached, kills, accuracy, best combo, best score, `NEW BEST` badge, `LOBBY`, and `PLAY AGAIN`.
- **Offline Profile (`SharedPreferences`):** Persists `totalKills`, lifetime accuracy, `highestWave`, `bestScore`, `bestCombo`, `totalRuns`, loadout, difficulty mode, and audio settings.
- **Offline Procedural Audio:** In-memory PCM `SoundPool` weapon/UI SFX plus seamless looping 8-second tactical background track (`AudioTrack` `MODE_STATIC`).

## 7. V1 Acceptance Checklist
- [x] Zero Filament / glTF / 3D assets or dependencies remaining
- [x] Duplicate root PNGs removed (`lobby_bg.png` and `ic_launcher` mipmaps preserved in `res/`)
- [x] Lightweight 2D/flat Compose Canvas targets with `RoomMiniMap` and off-screen indicators
- [x] Unlimited Health Kit with `5 s` cooldown timer & ring
- [x] Lobby Easy (`STABLE`) vs Hard (`MOVING`) mode toggle
- [x] Compass level indicator + auto-horizontal alignment on Start + manual `RE-CENTER` fallback
- [x] `versionCode = 1`, `versionName = "1.0"`
- [ ] Run GitHub Actions `assembleDebug` + `testDebugUnitTest` and verify on Realme 8 5G
