# Project Specification: Solo Rush (V1 Offline AR Camera Shooter)

## 1. Overview & Constraints
- **App Name:** Solo Rush
- **Package Name:** `com.jainaadi098.solorush`
- **Platform:** Native Android (`Kotlin` + `Jetpack Compose`)
- **Build System:** GitHub Actions (`.github/workflows/build.yml`) outputting a debug APK (no Android Studio required).
- **Network:** Offline-only. Do NOT request `INTERNET` permission.
- **Target Device:** Realme 8 5G (4GB RAM, Android 12/13+). Keep rendering lightweight and memory-efficient.
- **Orientation:** Locked to **Landscape** (PUBG-style two-thumb controls).
- **Screen Wake Lock:** Enable `FLAG_KEEP_SCREEN_ON` during `GameScreen` so the display never dims or locks mid-round.

## 2. Visual Theme & Assets
- **Color Palette (Dark Tactical Neon):**
  - **Primary / Crosshair / Accent:** `#00F0FF` (Electric Cyan)
  - **Danger / Enemy / Damage:** `#FF4D00` (Tactical Red-Orange)
  - **Safe / Full HP / Heal:** `#00E676` (Neon Green)
  - **Card & HUD Surface:** `#0B0F19` at 70% opacity (translucent dark panels)
  - **Base Background:** `#0B0F19` (Deep Obsidian)
  - **Typography:** Crisp `#FFFFFF` (White) for primary labels and values.
- **Assets Strategy (V1):**
  - **App Logo (`ic_launcher`):** Custom square PNG placed in `res/mipmap` (supplied externally).
  - **Lobby / Starting Screen Background:** **Dynamic procedural visuals** built entirely in Jetpack Compose `Canvas` (no static background PNG needed)—featuring a slowly scrolling perspective cyan grid (`#00F0FF`), subtle pulsing telemetry arcs near the outer corners, and drifting ambient orange-red bokeh sparks (`#FF4D00`) over the deep obsidian `#0B0F19` base. Keep the center area low-detail for high UI legibility.
  - **Weapons & Enemies:** Drawn procedurally in Compose `Canvas` / Vector Drawables with glowing high-contrast outlines (custom PNG sprites deferred to V2).

## 3. Core User Flow (3 Screens)
1. **Lobby Screen (`LobbyScreen`)**
   - Uses the dynamic animated Compose `Canvas` backdrop described in Section 2.
   - Displays **Solo Rush** title, persisted high score/wave, and currently equipped gun preview card.
   - **Gun Selector Row:** Horizontal picker to choose/equip 1 of 3 starter weapons (offline):
     - **Pistol (Default):** 12-round mag, steady single shot, 25 dmg, medium hit radius.
     - **SMG:** 30-round mag, fast fire rate (hold to fire), 15 dmg, smaller hit radius.
     - **Shotgun:** 6-round mag, slower reload, 60 dmg (spread), wide hit radius (easier to hit while moving).
   - **Emote Selector:** Picker for 2–3 visual emote/sticker reactions (e.g., Wave, Victory Spark, Fire).
   - **Audio / Haptics Toggle:** Quick switches for SFX and vibration.
   - **Start Button:** Large `START` button (`#00F0FF` accent) that launches the AR game screen (requests `CAMERA` permission if not yet granted).
   - *(Future-proof placeholder)* Disabled `LOCAL MULTIPLAYER (COMING SOON)` chip.

2. **AR Game Screen (`GameScreen`)**
   - **Background Layer:** Full-screen AndroidX `CameraX` (`PreviewView`) locked to the rear camera.
   - **3D World Layer (Compose `Canvas` overlay):** Renders enemies/targets anchored in 3D space using phone rotation sensors, each with a floating **Enemy HP Bar** above it. Use high-contrast glowing borders (`#FF4D00` / `#00F0FF`) so they stay visible in low-light rooms.
   - **Weapon Overlay Layer:** Minimalist 2D/vector gun silhouette anchored at the bottom-right/center-bottom that animates with walking/breathing bob, firing recoil, and reloading.
   - **HUD Overlay:**
     - **Player HP & Shield Bar** (Bottom Center / Top Left, PUBG-style):
       - Primary **HP Bar** (`100/100`), smoothly shifting `#00E676` -> Yellow -> `#FF4D00` as HP drops.
       - Slim **Shield/Armor Bar** (`0–50`, `#00F0FF`) above HP that absorbs incoming damage first.
       - Brief red vignette flash around screen edges when taking damage.
     - **Enemy HP Bars** (World-space above each active enemy):
       - Compact floating bar showing remaining HP ratio (`currentHp / maxHp`) with a delayed white "damage trail" bar that shrinks smoothly after a hit.
       - Only fully fades in when damaged or targeted near the crosshair.
     - **Medkit / Heal Button** (Bottom Left, near Emote): Shows medkit charges (`1–2` per round or earned every 5 kills) to restore `+40 HP` with a 1.5s progress ring.
     - **Center Crosshair:** Fixed at exact screen center. Crisp `#00F0FF` / white outline (visible in dark or bright rooms), expands slightly during firing/walking, and turns `#FF4D00` when an active enemy is inside the hit radius.
     - **Fire Button** (Bottom Right): Large thumb button (tap or hold depending on gun).
     - **Reload Button** (Near Fire Button): Shows current mag count (e.g., `12/12`). Tap to reload (auto-reloads when empty).
     - **Emote Button** (Bottom Left): Triggers the equipped emote animation/sticker for 1.5 seconds.
     - **Re-center Button** (Top Right): Captures the current phone orientation as the new "forward center" ($0^\circ$ yaw, $0^\circ$ pitch).
     - **Pause / Back to Lobby** (Top Left): Opens a quick Pause overlay or returns to Lobby.
     - **Score, Wave, Enemy Counter & Timer** (Top Center): Tracks kills, current wave, enemies remaining, and round time.
     - **Mini Kill Feed / Event Toast** (Top Left below Pause): Brief fading line (e.g., `+100 Eliminated`, `Wave 2!`, `+40 Healed`).

3. **Game Over / Summary Overlay**
   - Triggers when **Player HP hits 0** OR when the round timer ends.
   - Shows Victory/Eliminated status, Score, Kills, Accuracy (`hits / shotsFired`), Wave Reached, Best Score, and two buttons: **Play Again** and **Lobby**.

## 4. Sensor & "Lying Down" World-Space Math (CRITICAL)
- Use `Sensor.TYPE_GAME_ROTATION_VECTOR` (avoids indoor magnetic compass interference).
- **Do NOT lock targets/enemies to gravity/horizon.**
- Maintain a reference quaternion `originQuat` (initialized on game start and updated whenever the player taps **Re-center**).
- Each frame, calculate relative orientation:
  $$q_{rel} = q_{origin}^{-1} \times q_{current}$$
- Store every enemy as a fixed **3D unit vector** on a sphere around the player (spawned within $\pm 55^\circ$ yaw and $\pm 30^\circ$ pitch from the origin forward vector).
- Rotate each enemy's 3D vector into local camera view space using `relativeQuat`.
- **Behind-Camera Culling:** If the target's view-space $z \le 0$ (behind the player), **do NOT project it onto the screen** (prevents upside-down ghosting). Route it strictly to the screen-edge directional indicator arrow instead.
- For visible targets ($z > 0$), project onto 2D screen coordinates using perspective projection (assume $\sim 65^\circ$ horizontal FOV).
- If an enemy is off-screen, render a small directional arrow on the screen edge (turns `#FF4D00` / pulses if that enemy is about to attack).
- Apply light smoothing (low-pass filter or quaternion slerp) to prevent target jitter from minor hand shake.

## 5. Enemy Types & Combat Loop (`TargetManager`)
- **Enemy Archetypes (V1):**
  - **Scout Drone (Standard):** `50 HP`, attacks slowly (`8 dmg` every 4s if left alive).
  - **Heavy Bot (Armored):** `120 HP`, spawns from Wave 2+, slower attack (`15 dmg` every 5s), drops a Medkit charge or Shield refill on kill.
  - **Pop-up Target (Bonus):** `25 HP`, never attacks, disappears quickly for bonus points.
- **Enemy Attack Telegraph:** Before dealing damage, an enemy's border/core pulses `#FF4D00` for `1.2s` so the player has time to swing over, shoot, or interrupt it.
- **Hit & Damage Rules:**
  - **Player firing:** Deals weapon damage; triggers floating damage numbers (`-25`, `-60` crit/center-shot).
  - **Enemy destroyed (`hp <= 0`):** Plays shatter particle burst, increments score/kills, spawns kill feed entry, and advances waves automatically.

## 6. Effects, Animations & Audio (`EffectsManager` & `AudioManager`)
All effects must be lightweight, built with Compose animations, `Canvas`, Android `Vibrator`, and procedural PCM audio synthesis (`SoundPool` / `AudioTrack` so no external MP3 files are required for V1):
- **Firing:** Muzzle flash (60–80ms), recoil kick & crosshair bloom, micro screen-shake on Shotgun/heavy shots, bullet tracer spark, per-weapon haptic pulse.
- **Walking & Movement:** Use `Sensor.TYPE_LINEAR_ACCELERATION` magnitude peaks (avoids needing `ACTIVITY_RECOGNITION` permission) to drive a smooth figure-8 weapon bob and subtle crosshair expansion; gentle sway when still.
- **Reloading & Healing:** Gun dips down/off-screen on reload with circular progress ring and mag-out/slide-rack clicks; `#00E676` edge glow + rising `+40` heal text + soft chime on medkit use.
- **Damage & Kill:** Crisp `X` hit marker (`#FF4D00` on kill), floating damage numbers, red vignette pulse and heavy vibration when player is hit, subtle low-HP pulse below `25 HP`.
- **Emote:** Bounce/scale-in overlay animation with sparkle particles and celebratory chime.
- **Offline Audio (`AudioManager`):** Synthesize in memory at startup into `SoundPool`: Pistol/SMG/Shotgun shots, hit marker tick, kill pop, reload click, empty mag dry-fire, heal chime, enemy attack warning beep, player damage thud, and emote chime.

## 7. Lifecycle, Persistence & Decoupled Architecture
- **Lifecycle Safety (`ON_PAUSE` / `ON_RESUME`):** Cleanly pause the round timer, enemy attack timers, and unregister/re-register `OrientationTracker`, `MovementTracker`, and `CameraX` when the app goes to the background or a call arrives.
- **Local Persistence (`SharedPreferences`):** Save and restore `bestScore`, `bestWave`, `selectedGun`, `selectedEmote`, `audioEnabled`, and `hapticsEnabled`.
- **Modules (Ready for Future Multiplayer):**
  - `CameraController`, `OrientationTracker`, `MovementTracker`, `WeaponConfig`, `PlayerState`, `EffectsManager`, `AudioManager`, `TargetManager` (kept separate from UI so a local Wi-Fi Direct host can later replace local spawning), and `GameViewModel`.

## 8. Permissions & Offline Build
- Only request `android.permission.CAMERA` and `android.permission.VIBRATE`.
- Handle camera permission denial gracefully with a retry button in the Lobby.
- Clean Gradle project with pinned dependencies and a working `.github/workflows/build.yml` that builds and uploads `app-debug.apk`.