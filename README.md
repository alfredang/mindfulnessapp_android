# Mindfulness (Android)

A native **Android** app for practicing mindfulness — **4 guided sessions × 4 voices** (English and
中文, female and male) played locally behind **6 animated backgrounds**, with calming **background
music** (two bundled soundtracks or your own files) and a **Music only** mode. Sessions keep playing
when the phone is locked. No account, no network, no data collection.

<p><a href="https://play.google.com/store/apps/details?id=com.tertiaryinfotech.mindfulnessapp"><img alt="Get it on Google Play" src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" height="80"></a></p>

This is a faithful native Android port of the iOS app
[alfredang/mindfulnessapp](https://github.com/alfredang/mindfulnessapp) — same sessions, voices,
backdrops and zen sage-green look (v1.2).

[![Get it on Google Play](https://img.shields.io/badge/Google%20Play-Get%20it%20now-34A853?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=com.tertiaryinfotech.mindfulnessapp)

> **Live on Google Play** as **Tertiary Mindfulness** (`com.tertiaryinfotech.mindfulnessapp`) —
> **[Get it on Google Play →](https://play.google.com/store/apps/details?id=com.tertiaryinfotech.mindfulnessapp)**

![Mindfulness — practice screen](screenshot.png)

## Tech Stack

![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white)
![Target SDK](https://img.shields.io/badge/target%20SDK-36-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)
![Material 3](https://img.shields.io/badge/Material%203-757575?logo=materialdesign&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-8.11-02303A?logo=gradle&logoColor=white)

- **Kotlin / Jetpack Compose** — bottom-tab UI (Practice / Settings / Feedback / About), Material 3
- **MediaPlayer** — intro + outro narration clips and a looping music player, on a wall-clock session timeline
- **Foreground service (`mediaPlayback`)** — keeps the session running with the screen locked, with Pause / Stop in the notification
- **Compose Canvas** — six generative backdrops animated at 30 fps
- **Storage Access Framework** — import your own audio files (device, Google Drive, …), copied into app storage
- **Gradle (AGP 8.7)** — signed App Bundle (`.aab`) build for the Play Store

## Features

- 🧘 **4 guided sessions** — Mindfulness Practice (flexible 5 / 10 / 15 / 20 min), Awareness of Breath
  (10 and 5 min) and Just Sitting (10 min), each ending with a struck-bowl bell
- 🗣️ **4 voices** — English female / male, 中文 女声 / 男声
- 🎵 **Background music** — on by default with two bundled soundtracks; import your own MP3 / M4A / WAV / OGG / FLAC
- 🎶 **Music only** — tap the music note to silence the narration and just play the soundtrack
- 🌌 **6 animated backgrounds** — Aurora, Breathing Orb, Ripples, Starry Night, Ocean Waves, Fireflies
- 🔒 **Keeps playing when locked** — lock-screen / notification Pause and Stop
- ▶️ **Start ⇄ Stop** plus **Pause / Resume**, with a draggable progress scrubber
- 📱 **Phone**, portrait, fully offline — nothing leaves the device

## Architecture

Kotlin files under [`app/src/main/java/com/alfredang/mindfulnesspractice/`](app/src/main/java/com/alfredang/mindfulnesspractice/):

| File | Role |
|------|------|
| `MainActivity.kt` | Edge-to-edge entry; bottom `NavigationBar` with the four tabs |
| `Catalog.kt` | Sessions (flexible / fixed), voices, bundled soundtracks; narration resource map |
| `PracticeSettings.kt` | Persisted choices (session, voice, length, backdrop, music, music only) — Compose state over SharedPreferences |
| `MusicSources.kt` | `MusicChoice`, `ResolvedMusic`, `ImportedMusic` (user files copied into app storage) |
| `PlayerEngine.kt` | Process-wide player: intro / scheduled outro / looping music on a wall-clock timeline, fade-out, auto-stop, audio focus, wake lock |
| `PlaybackService.kt` | `mediaPlayback` foreground service + notification (Pause / Resume, Stop) while a session is active |
| `PracticeScreen.kt` | Practice tab — top bar (session, length, backdrop, Music only), header, scrubber, Start ⇄ Stop |
| `SettingsScreen.kt` | Voice, live backdrop grid, music on/off + volume, soundtrack list, import |
| `InfoScreens.kt` | Feedback (WhatsApp) and About (developer, privacy, terms, version) |
| `Backdrops.kt` | The six Canvas backdrops |
| `Theme.kt` | Zen sage palette (mirrors iOS `Theme.swift`) |

> **Audio:** the narration clips in `app/src/main/res/raw/` are copied from the iOS repo
> (`MindfulnessPractice/Resources/audio/*.m4a`, `-` → `_`), where `scripts/generate_audio.py`
> builds them (kyutai `pocket-tts` for English, macOS `say` for 中文, synthesised bell). Re-copy
> them after regenerating there.

## Build & Run

Requires the Android SDK and a JDK 17+ (Android Studio's bundled JBR works). The SDK path is read
from `local.properties` (gitignored).

```bash
./gradlew :app:assembleDebug                  # debug APK → app/build/outputs/apk/debug/
./gradlew :app:bundleRelease                  # signed release AAB → app/build/outputs/bundle/release/

# install + run on a connected device / emulator
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.tertiaryinfotech.mindfulnessapp/com.alfredang.mindfulnesspractice.MainActivity
```

## Release signing & Play Store

Release builds are signed with an **upload keystore**. Signing is wired through a gitignored
`keystore.properties` at the repo root (see [`keystore.properties.example`](keystore.properties.example)):

```properties
storeFile=../upload-keystore.jks
storePassword=********
keyAlias=upload
keyPassword=********
```

Build the bundle and upload `app/build/outputs/bundle/release/app-release.aab` to the
**Google Play Console**. Enrol the app in **Play App Signing** so Google manages the final
app-signing key; you keep the upload key. See [`PLAY_STORE.md`](PLAY_STORE.md) for the full
step-by-step submission checklist.

The store-listing assets used for the submission are committed at the repo root:
`playstore-icon-512.png` (icon), `feature-graphic.png` (1024×500 feature graphic), and
`store_shot_1.png` / `store_shot_2.png` (9:16 phone screenshots).

![Feature graphic](feature-graphic.png)

## Acknowledgements

Built by [Tertiary Infotech Academy Pte Ltd](https://www.tertiaryinfotech.com/).
Native Android port of the iOS [Mindfulness](https://github.com/alfredang/mindfulnessapp) app.
