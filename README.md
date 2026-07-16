# Aura SoundWave 🎵

Aura SoundWave is an Apple Music–styled local MP3 player for Android, built with Jetpack Compose. It plays music straight from your device's storage and pairs a clean, glassy UI with a real 10-band equalizer, visual EQ presets, and persistent playlists.

## Features

- **Local library playback** — scans and plays MP3s stored on your device (title, artist, album, duration, and album art)
- **10-band equalizer** with adjustable band levels and a bass/virtualizer strength control
- **Built-in EQ presets** — Flat, Rock, Pop, Jazz, Classical, Bass Booster, Bass Reducer, Treble Booster, Treble Reducer, Vocal Booster, Loudness, and a Custom slot for your own settings
- **Persistent playlists** backed by a local Room database
- **Background playback** via a Media3 foreground service with full media-session/notification controls
- **Apple Music–inspired UI** built entirely in Jetpack Compose, including a frosted-glass ("glassmorphism") component style

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose, Material 3
- **Playback:** AndroidX Media3 (ExoPlayer + MediaSession)
- **Persistence:** Room (playlists), Jetpack DataStore (equalizer preferences)
- **Architecture:** MVVM (ViewModel + StateFlow)
- **Image loading:** Coil, with Palette for album-art color extraction
- **Networking (scaffolded):** Retrofit, Moshi, OkHttp

## Prerequisites

- [Android Studio](https://developer.android.com/studio) (recent stable version)
- JDK 11
- An Android device or emulator running **API 24 (Android 7.0)** or higher

## Getting Started

1. Clone this repository:
   ```bash
   git clone <https://github.com/Heshan01/Aura-SoundWave.git>
   cd aura
   ```
2. Open the project in Android Studio and let it sync/download the required Gradle dependencies.
3. Remove the debug signing line from `app/build.gradle.kts` before building a release build:
   ```kotlin
   signingConfig = signingConfigs.getByName("debugConfig")
   ```
4. Run the app on an emulator or a physical device.
5. Grant the audio/media permission when prompted so the app can scan your local music library.

## Project Structure

```
app/src/main/java/com/example/
├── data/
│   ├── database/     # Room entities & DAOs (playlists)
│   ├── datastore/     # Equalizer preference storage
│   ├── model/         # Song data model
│   └── repository/    # Media repository (library scanning)
├── media/              # Playback service, PlaybackManager, EqualizerManager
└── ui/
    ├── components/     # Reusable Compose UI (glass effects, shared widgets)
    ├── screens/        # App screens (library, player, equalizer, playlists)
    ├── theme/          # Colors, typography, theming
    └── viewmodel/      # PlayerViewModel, LibraryViewModel, EqualizerViewModel
```

## Permissions

The app requests the following permissions to function:

- `READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE` — to read local MP3 files
- `MODIFY_AUDIO_SETTINGS` — for equalizer/audio effects
- `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` — for background playback with media controls

## License

Add your preferred license here (e.g. MIT).
