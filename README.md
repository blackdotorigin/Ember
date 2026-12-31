<p align="center">
  <img src="assets/ember-logo.png" alt="Ember Logo" width="144" />
</p>

<h1 align="center">Ember</h1>

<p align="center">
  Minimalist, 120fps native Android habit streak tracker with Apple-grade motion and 3D glass cards.
</p>

Ember is a minimalist, high-craft Android habit streak app built with **Kotlin** and **Jetpack Compose**. Every interaction—from finger-tracked 3D card tilts to zero-allocation spark bursts and milestone medallions—is designed to run smoothly at up to **120Hz** with zero clutter and strict offline-first persistence.

## Download APK from GitHub

Every push to `main` (and manual run) automatically runs unit tests and builds a downloadable Android APK via [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml):

1. Open your repository on GitHub and click the **Actions** tab.
2. Select the latest **Build Ember APK** workflow run.
3. Scroll down to **Artifacts** and download **`Ember-debug-apk`**.
4. Unzip and install `Ember-debug.apk` on your Android phone (Android 8.0+).

To publish a permanent **GitHub Release** with the APK attached directly:

```bash
git tag v1.0.0
git push origin v1.0.0
```

## Highlights

- **Apple-inspired Obsidian Glass UI**: Breathing OLED-friendly radial aura backdrop (`AmbientBackdrop`), tabular numerals (`tnum`), custom Canvas-drawn glyphs, and edge-to-edge dark & light theme support.
- **120fps Interactive 3D Architecture**:
  - `MainActivity` requests the display's highest supported refresh rate (90Hz / 120Hz / 144Hz) at the current physical resolution.
  - `HabitCard3D` pairs scroll-safe touch tilt (`rotationX` / `rotationY` + moving specular reflection) with a 180° Y-axis flip revealing stats, tier progress, and Undo / Edit / Delete actions.
  - `ParticleBurstOverlay` runs a pooled, zero-GC physics engine via `withFrameNanos` purely in the Draw phase and idles at 0% CPU.
  - `StreakSkeletonScreen` mirrors the live screen geometry with a staggered diagonal shimmer while DataStore loads, then cross-fades cleanly into the live deck.
- **Independent Strict Missed-Day Streak Rule**:
  - Each habit is evaluated strictly on its own timeline using `LocalDate`.
  - Completing today after completing yesterday increments that habit's streak by 1; missing a full calendar day resets **only that habit's** `currentStreak` to `0` on reconciliation (app open, resume, or midnight rollover) while preserving `bestStreak` and total completions.
  - Backwards clock jumps are guarded so historical progress isn't wiped unexpectedly.
- **Milestone Reward Tiers & Trophies**:
  - Unlockable metallic medallions across **8 milestone tiers**: Spark (1d), Ember (3d), Flame (7d), Blaze (14d), Solar (30d), Nova (60d), Supernova (100d), and Eternal (365d).
  - Full-screen `MilestoneCelebrationOverlay` with a gently oscillating 3D crest coin and custom haptic waveform on unlock.
  - `TrophiesSheet` displays every tier in a 2-column grid with interactive press-tilt on unlocked medallions.
- **Offline Persistence**: Stores habits, completion history, and unlocked milestones locally using **Jetpack DataStore Preferences** and **Kotlinx Serialization**.

## Project Structure

```text
Ember/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/ember/streaks/
│       │   │   ├── EmberApp.kt                     # Application container (lazy DataStore repository)
│       │   │   ├── MainActivity.kt                 # Edge-to-edge, splash screen, max refresh rate, day rollover
│       │   │   ├── data/
│       │   │   │   └── HabitRepository.kt          # DataStore-backed snapshot persistence
│       │   │   ├── domain/
│       │   │   │   ├── StreakEngine.kt             # Pure strict streak rules & 7-day timeline builder
│       │   │   │   └── model/Habit.kt              # Habit, HabitAccent, HabitIcon, RewardTier, DayDot
│       │   │   └── ui/
│       │   │       ├── components/
│       │   │       │   ├── AmbientBackdrop.kt
│       │   │       │   ├── HabitCard3D.kt
│       │   │       │   ├── HabitEditorSheet.kt
│       │   │       │   ├── HabitGlyphs.kt
│       │   │       │   ├── HapticsController.kt
│       │   │       │   ├── HeroProgressHeader.kt
│       │   │       │   ├── MilestoneCelebrationOverlay.kt
│       │   │       │   ├── ParticleBurstOverlay.kt
│       │   │       │   ├── SkeletonLoader.kt
│       │   │       │   └── TrophiesSheet.kt
│       │   │       ├── screen/StreaksScreen.kt
│       │   │       ├── state/StreakViewModel.kt
│       │   │       └── theme/                      # Color, Motion, Theme, Type
│       │   └── res/
│       └── test/
│           └── java/com/ember/streaks/domain/
│               └── StreakEngineTest.kt             # Unit tests for independent streak & tier rules
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/gradle-wrapper.properties
├── build.gradle.kts
└── settings.gradle.kts
```

## Requirements

- **JDK 17**
- **Android SDK 35** (`minSdk = 26`, `targetSdk = 35`)
- **Gradle 8.10.2** (configured in `gradle/wrapper/gradle-wrapper.properties`) or **Android Studio** (Ladybug or newer)

## Getting Started

> **Note:** The binary `gradle-wrapper.jar` (and `gradlew` scripts) are not checked into this repository.

### Option 1: Android Studio (Recommended)

1. Open `/home/mac/Ember` in Android Studio.
2. Let Android Studio sync Gradle and download dependencies.
3. Run the `app` configuration on a physical device (recommended for 120Hz + haptics) or an API 26+ emulator.

### Option 2: Gradle CLI

If you have Gradle 8.10.2+ installed locally, generate the wrapper once and then build or run unit tests:

```bash
cd /home/mac/Ember
gradle wrapper --gradle-version 8.10.2
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

To install the debug APK on a connected device/emulator:

```bash
./gradlew installDebug
```

## Reward Tiers

| Tier | Streak Required | Tagline |
| --- | ---: | --- |
| Spark | 1 day | First flame lit |
| Ember | 3 days | Momentum building |
| Flame | 7 days | One full week strong |
| Blaze | 14 days | Two weeks unstoppable |
| Solar | 30 days | Thirty days forged |
| Nova | 60 days | Ironclad discipline |
| Supernova | 100 days | Centurion streak |
| Eternal | 365 days | A full year legendary |
