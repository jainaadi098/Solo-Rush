# Solo Rush V2 — Technical Specification (`spec.md`)

**Package:** `com.jainaadi098.solorush`  
**Platform:** Android (Kotlin + Jetpack Compose), 100% Offline-First  
**Target Hardware:** Realme 8 5G (primary test device)  
**Visual Identity:** Dark Tactical Neon — Primary Cyan `#00F0FF`, Tactical Orange `#FF4D00`, Status Green `#00E676`, Obsidian `#0B0F19` / `#0E1116`, Brushed Silver `#B8C4CE`

## 1. Scope & Core Architecture
- **V2 Goal:** Replace flat V1 targets with the 3D interceptor drone, upgrade AR tracking and room-bounded positioning, add the Assault Rifle, and polish combat feel, UI/HUD, and audio.
- **Asset & State Rule:** Zero network calls. All models, audio, and player profile/stats persist locally on device.
- **Camera-Only Anchoring (Lying-Down Safe):** Anchor 3D space relative to player camera orientation rather than gravity or floor-plane detection, so gameplay works identically standing, sitting, or lying down.

## 2. 3D Enemy Asset & Rendering (`app/src/main/assets/models/`)
- **File:** `solo_rush_interceptor_drone.glb` (self-contained glTF 2.0, `511,016` bytes / ~499 KB)
- **Geometry:** `13,944` triangles, watertight (`0` boundary edges), X-axis mirrored (`0.0000000 m` error)
- **Dimensions & Transform:** `1.000 m` wingspan (X) × `0.206 m` height (Y) × `0.886 m` length (Z); origin `[0.0, 0.0, 0.0]`; glTF Y-up; nose pointing `+Z` toward the player
- **Materials & Lighting:**
  - `BrushedSilverHull` (`#B8C4CE`, Metallic `0.85`, Roughness `0.28`)
  - `ObsidianCanopy` (`#0E1116`, Metallic `0.10`, Roughness `0.12`)
  - `DarkGunmetalTrim` (`#2A2F36`, Metallic `0.70`, Roughness `0.42`)
  - `DarkSlateFanBlades` (`#1C2128`, Metallic `0.80`, Roughness `0.32`)
  - `ElectricCyanGlow` (Base `#00A8E8`, Emissive `#00F0FF`, `KHR_materials_emissive_strength = 4.0`)
- **Engine Setup:** Enable environment-map IBL reflections and bloom so metallic armor reflects light and turbine diffuser rings glow.
- **Performance Fallback:** If multi-drone waves (3–4 simultaneous drones) drop frames on the Realme 8 5G, regenerate a `~5,000–6,000` triangle LOD from `build_solo_rush_drone.py`.

## 3. AR Spatial Rules & Hitboxes
- **Spawn Distances:** Room-bounded spawns at **4m, 5m, 7m, or 8m** from the player.
- **Vertical Stop Height:** Constrain drone vertical travel to **2m** between floor/lower bound and ceiling/upper bound.
- **Hitbox Alignment:** Match collision bounds to the drone's `1.000 m × 0.206 m × 0.886 m` bounding box.
- **Tracking & Depth:** Smooth camera movement tracking, stable world-locked positioning, and accurate distance scaling.
- **Situational Awareness:**
  - Off-screen directional indicators pointing toward active drones outside the FOV.
  - Top-view room mini-map displaying room bounds and drone positions.

## 4. Gameplay & Combat Systems
- **Enemy Movement:** Smoothly interpolated travel toward and orbiting/strafing around the player.
- **Drone Attack Patterns (single model, 3 behaviors):**
  1. *Hover & Burst:* Holds range and fires rhythmic bursts.
  2. *Strafe Left/Right:* Repositions horizontally across the player's view.
  3. *Close-In Swoop:* Advances toward the player before pulling back to a safe radius.
- **Weapons:**
  - *Existing V1 Weapons:* Retained with improved recoil kickback/recovery curves and firing animations.
  - *New — Assault Rifle:* Automatic fire mode, balanced damage/fire rate, dedicated reload cycle, recoil pattern, and muzzle/impact feedback.
- **Combat Juice & Scoring:** Hit markers, impact feedback, kill streaks, and combo score multipliers.
- **Player Systems:** Health and Shield dual indicators; local offline player profile & statistics (total kills, accuracy, highest wave, best combo).

## 5. HUD, UI & Audio
- **Lobby:** Polished dynamic visuals with Dark Tactical Neon layout and entry to profile/stats.
- **Combat HUD:** Clean ammo, health, shield, combo/streak, directional arrows, and top-view mini-map.
- **Pause Menu:** Resume, restart, SFX/music volume or mute toggles, and exit to lobby.
- **Wave-Completion Screen:** Wave stats breakdown, kill-streak/combo bonus, and next-wave preview.
- **Game-Over Screen:** Final run summary (score, wave reached, kills, accuracy, best combo) and instant retry.
- **Audio:** Upgraded weapon/hit SFX plus a looping offline tactical background music track.

## 6. Deferred (Out of Scope for V2)
- Grenades (wall reflection & open-gate passthrough)
- Loot drops / ammo boxes
- Humanoid 3D robot targets
- Local multiplayer (wall-interacting abilities & multi-player view sync)

## 7. V2 Acceptance Checklist
- [ ] `solo_rush_interceptor_drone.glb` renders with IBL reflections, cyan bloom, `+Z` facing, and accurate hitboxes
- [ ] Room-bounded spawns at 4m/5m/7m/8m and 2m vertical stop work while standing and lying down
- [ ] All 3 drone attack patterns, Assault Rifle, recoil, and combo bonuses function cleanly
- [ ] Pause, Wave-Completion, Game-Over, and local Player Profile/Stats persist offline
- [ ] Smooth FPS verified on Realme 8 5G with 3–4 active drones (or LOD swapped if needed)
