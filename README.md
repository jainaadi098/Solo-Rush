🎯 Solo Rush (V1)

Solo Rush is a lightweight, 100% offline AR shooter built for Android using Kotlin, Jetpack Compose, CameraX, and custom sensor-based orientation tracking.

No heavy 3D engines, no internet connection required, no ads, and no data collection — just point your phone and shoot.

✨ Key Features (V1.0.0)

Gravity-Based Auto-Horizontal Alignment: Automatically aligns targets to your horizon when you tap Start, even if you hold your phone slightly tilted.

Easy & Hard Modes: Toggle between Easy (Stable targets) and Hard (Moving/strafing targets) right from the Lobby.

Unlimited Health Kits (5s Cooldown): Recover mid-wave with a tactical 5-second recharge timer.

Tactical Radar Map: Real-time mini-map to track off-screen targets around you.

Manual Recentre Fallback: Quickly re-align your playfield anytime during a match.

100% Offline & Privacy-Friendly: Uses your camera and motion sensors strictly on-device in real time.

📥 Download & Install

GitHub Releases: Download Latest APK (v1.0.0)

itch.io: Download on itch.io (replace with your itch.io page URL)

How to Install on Android

Download SoloRush-v1.0.0.apk from GitHub Releases or itch.io.

Open the APK file on your Android device.

If prompted with "Install from unknown sources" or a Play Protect warning, tap Allow / Install anyway.

Grant Camera permission when launching the game (required for AR passthrough; nothing is recorded or uploaded).

Note: Future updates signed with the same release keystore will install directly over v1.0.0 without needing to uninstall.

🎮 Controls & Gameplay

Lobby: Choose Easy or Hard, then tap Start to auto-level the horizon.

Aim & Shoot: Move your phone physically to aim using the reticle and tap to fire.

Radar Map: Check the mini-map to spot targets outside your current camera view.

Health Kit: Tap when off cooldown (5s recharge) to restore health.

Recentre: Tap the recentre button anytime if you want to reset your forward direction.

🛠️ Tech Stack

Language: Kotlin

UI: Jetpack Compose

AR / Camera: CameraX

Sensors & Math: Custom orientation tracking (OrientationTracker.kt, Math3D.kt)

CI/CD: GitHub Actions (.github/workflows/build.yml)

📸 Screenshots & Demo

Gameplay Demo: Watch on YouTube (replace with your demo video link)

Add screenshots inside a screenshots/ folder and link them here:

Lobby Screen

Active Gameplay (Targets + Radar Map)

Wave Complete / Game Over

🧪 Tested On

Realme 8 5G (Android, 4 GB RAM) — stable offline performance.

👤 Developer

GitHub: @jainaadi098

Built as an indie / student portfolio project focused on shipping a stable, crash-free V1 release.

Code built with Google Antigravity under my direction. Logo and lobby art generated with ChatGPT.
Uses AndroidX and Kotlin libraries (Apache License 2.0).
The camera is used only for the live AR view. Nothing is recorded or uploaded.
Play in a safe, open space and stay aware of your surroundings.
© 2027 Aadi Jain. All rights reserved.
