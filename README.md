<p align="center">
  <img src="docs/images/urara.jpeg" alt="Urara Logo" width="240" />
</p>

# Urara

A simple, fast Android Bluesky (AT Protocol) client written in Kotlin.

[日本語版 README (Japanese)](docs/JA/README.ja.md)

## Features

- App Password Authentication: Sign in with a Bluesky App Password, resolve the account's actual PDS endpoint from `didDoc`, and serialize token refreshes with `Mutex`.
- Home Timeline: Smooth `LazyColumn` timeline with pull-to-refresh, cursor pagination, image grids, and UTF-8 byte-offset `facets` rich text rendering.
- Optimistic Interactions: Instant UI updates for likes and reposts with automatic rollback on failure, plus text post creation.
- Modern Android UI: Material 3 with Dynamic Color (Android 12+), edge-to-edge layout, and Android 13+ monochrome themed icon support.

## Tech Stack

| Area | Technology |
| --- | --- |
| Language & UI | Kotlin, Jetpack Compose (Material 3), Navigation Compose |
| DI & Async | Hilt, Kotlin Coroutines & Flow |
| Network & Serialization | Ktor Client (OkHttp), `kotlinx.serialization` |
| Media & Storage | Coil 3, Jetpack DataStore |
| Testing | JUnit4, `kotlinx-coroutines-test`, Ktor `MockEngine`, Robolectric, Compose UI Test |

## Prerequisites

- Android Studio with **Android SDK 37.1** (`minSdk = 26`, `targetSdk = 37`)
- **JDK 17+** (Android Studio's bundled JBR works out of the box)

## Getting Started

1. Clone the repository and open it in Android Studio:

   ```bash
   git clone https://github.com/rmc8/Urara.git
   ```

2. (Optional) Prefill debug login credentials by copying `.example.env` to `.env`:

   ```bash
   cp .example.env .env
   ```

   > [!IMPORTANT]
   > `.env` is read only in `debug` builds to populate `BuildConfig.DEV_BSKY_*` and is ignored by Git. Never commit `.env` or personal credentials.

3. Build and install the debug APK:

   ```bash
   ./gradlew assembleDebug
   ```

   > [!TIP]
   > If `JAVA_HOME` is not set in your terminal, pass Android Studio's bundled JBR:
   > `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew assembleDebug`

## Testing

Run all local unit tests and Robolectric Compose UI tests without a device or emulator:

```bash
./gradlew testDebugUnitTest
```

Run a single test class:

```bash
./gradlew testDebugUnitTest --tests "com.rmc8.android.urara.ui.util.RichTextParserTest"
```
