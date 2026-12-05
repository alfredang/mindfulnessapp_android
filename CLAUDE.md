# CLAUDE.md

Guidance for Claude Code when working in this repository.

## What this app is

A native **Android** (Jetpack Compose) port of the iOS app
[alfredang/mindfulnessapp](https://github.com/alfredang/mindfulnessapp) — kept at feature parity
(v1.2): 4 sessions × 4 voices (`res/raw/<session>_<voice>[_intro|_outro].m4a`, copied from the iOS
`Resources/audio`, `-` → `_`), 6 Canvas backdrops, two bundled soundtracks (`res/raw/*.mp3`) plus
imported user files, **Music only** mode, Start ⇄ Stop and Pause ⇄ Resume, and Settings / Feedback /
About tabs. Flexible sessions (`original`) are intro + scaled silence + outro landing exactly at the
chosen length; fixed sessions are one clip. No login, no backend, no data collection.

**Background playback:** `PlaybackService` is a `mediaPlayback` foreground service that runs from
Start to Stop/end, so `PlayerEngine`'s coroutine timers (outro, fade-out, auto-stop) keep running
with the screen locked; a partial wake lock covers silent gaps. This needs the **Foreground service
declaration** (App content → Foreground service permissions → Media playback, with a demo video)
in Play Console. `fgs-demo-mediaPlayback.mp4` (gitignored) is that video.

## Build & run

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"   # JDK 17+
./gradlew :app:assembleDebug          # debug APK
./gradlew :app:bundleRelease          # signed release AAB (needs keystore.properties)
```

- Versions: AGP 8.7.3, Kotlin 2.0.21, Gradle 8.11.1, Compose BOM 2024.10.01, compileSdk/targetSdk 35, minSdk 26.
- The SDK path is in `local.properties` (gitignored). Source of truth for version/build/appId is
  `app/build.gradle.kts` (`versionName`, `versionCode`, `applicationId`).
- No third-party libraries beyond AndroidX/Compose. No tests or lint config.

## Architecture

See the table in README.md. Key rules:
- `PlayerEngine` and `PracticeSettings` are process singletons (`get(context)`); the UI calls
  `engine.configure(settings)` from a `LaunchedEffect` keyed on every setting — it only applies what
  changed, so recomposition never restarts audio.
- Narration resources are listed explicitly in `Catalog.narration` (no `getIdentifier`).
- Theme colours live in `Theme.kt` (mirrors iOS `Theme.swift`).

## Play Store

Release builds are signed with an upload keystore via a gitignored `keystore.properties`
(`storeFile=../upload-keystore.jks`). Upload `app/build/outputs/bundle/release/app-release.aab`
to the Play Console and enrol in Play App Signing. Full checklist in `PLAY_STORE.md`.
Phone-only, no account system — no account-deletion data-safety obligation.
