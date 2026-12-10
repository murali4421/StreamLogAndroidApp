# StreamLog — Automatic On-Device OTT Watch History Tracker

**StreamLog** is an Android application (Kotlin + Jetpack Compose + Room) that automatically captures watched video history from OTT apps and mobile browsers on your device **without requiring OTT platform credentials, logins, or manual data entry**.

---

## Key Features

- **Zero-Credential Automatic Capture:** Automatically detects playback across native OTT apps and mobile browsers using Android's `NotificationListenerService`, `MediaSessionManager`, and `AccessibilityService`.
- **Rich Video Metadata Extraction:**
  - **Video Title & Episode Info:** Extracts show/movie names and formats season/episode tags (e.g., `S04 · E09`).
  - **Video Thumbnail & Tap-to-Reopen Link:** Captures playback artwork bitmaps locally (and derives YouTube thumbnails) plus the video URL or package link so tapping any row in the **Watch Log** reopens that video.
  - **Browser / App & Site Details:** Identifies whether the video was watched inside a **Browser** (e.g., Chrome) or a native **App** (e.g., Netflix, YouTube, Prime Video), along with the site domain (e.g., `m.youtube.com`).
  - **Watched Time & Total Duration:** Tracks live playback position (`MM:SS` / `H:MM:SS`), total video length, and watch progress percentage.
- **Swipe-to-Delete with Undo:** Swipe any watch log row left or right to delete it from the local database, with an **Undo** snackbar option.
- **Paginated & Date-Grouped Watch Log:** Instead of an endless flat scroll list, watch history is organized into clean pages (8 items per page with Previous/Next and page pills), **Timeframe Filters** (`All`, `Today`, `7 Days`, `30 Days`), **Date Group Headers** (`Today`, `Yesterday`, `This Week`, `Earlier`), and a **Compact / Detailed** density toggle.
- **100% On-Device Storage:** All watch logs and cached thumbnails remain strictly local on your device inside a Room SQLite database (`streamlog_local.db`).
- **Mandatory Device Access Gate:** On launch, StreamLog locks the Watch Log until both **Notification & Media Access** and **Accessibility Service** permissions are granted.

---

## Technologies, Skills & Tools Used

### Languages & Architecture
- **Kotlin** (100% Kotlin codebase, Java 11 bytecode target)
- **MVVM + Clean Repository Pattern** (`StreamLogViewModel`, `WatchHistoryRepository`, `OttCaptureCoordinator`)
- **Kotlin Coroutines & `Flow` / `StateFlow`** (asynchronous background capture, debounced search filtering, reactive Room queries)

### UI, Design & Media
- **Jetpack Compose & Material Design 3 (M3)** (`Scaffold`, `SwipeToDismissBox`, `NavigationBar` / adaptive `NavigationRail`, `FilterChip`, `LazyColumn`)
- **Edge-to-Edge & WindowInsets** (`enableEdgeToEdge()`, `WindowInsets.safeDrawing`)
- **Navigation Compose** (single-activity multi-screen routing)
- **Coil (`coil-compose`)** (downsampled async thumbnail loading and caching from local `file://` URIs and HTTPS artwork URLs)
- **Bundled Google Fonts (`font-util`)**: `Space Grotesk` (display/headings), `Plus Jakarta Sans` (body/UI), `JetBrains Mono` (timestamps/durations)
- **Custom Adaptive Launcher Icon & Hero Artwork** (generated foreground + density-specific mipmap fallbacks)

### Persistence & Android System Skills
- **Room Persistence Library + KSP** (`room-runtime`, `room-ktx`, `room-compiler`, SQLite schema `version = 2` with `MIGRATION_1_2`)
- **Android `NotificationListenerService` & `MediaSessionManager`** (`MediaController.Callback`, `MediaMetadata`, `PlaybackState` live position tracking)
- **Android `AccessibilityService`** (package-scoped window content traversal, player timestamp extraction, and mobile browser URL bar reading)
- **Android `PackageManager` Targeted `<queries>` & `Intent.ACTION_VIEW`** (detecting installed OTT apps and reopening watched videos without `QUERY_ALL_PACKAGES`)

### Build, Quality & Testing Tools
- **Gradle Kotlin DSL (`.gradle.kts`) & Version Catalog (`libs.versions.toml`)**
- **Android Gradle Plugin (AGP 9.1.1) & KSP (`2.3.14`)**
- **JUnit 4 & Robolectric (`4.16.1`)** (local JVM unit tests for platform detection, metadata sanitization, and time/URL parsing)

---

## Supported OTT Platforms & Browsers

- **OTT Apps:** Netflix, YouTube, Amazon Prime Video, Disney+, JioHotstar, Max, Hulu, Crunchyroll, Apple TV+, JioCinema, SonyLIV, ZEE5, Plex, Twitch.
- **Mobile Browsers:** Google Chrome, Chrome Beta/Dev, Samsung Internet, Mozilla Firefox, Brave, Microsoft Edge, Opera, Android Browser.

---

## Architecture Overview

| Component | Purpose |
| --- | --- |
| `MainActivity.kt` | Edge-to-edge Compose host, mandatory access gate routing, Watch Log / Auto-Capture navigation, and permission refresh on `onResume()`. |
| `OttMediaNotificationListenerService.kt` | Extends `NotificationListenerService`; observes `MediaSessionManager` active sessions, `MediaMetadata` (title, subtitle, duration, artwork, `MEDIA_URI`), `PlaybackState`, and media notifications with a 5-second live progress ticker while playing. |
| `OttAccessibilityCaptureService.kt` | Extends `AccessibilityService` (scoped via `res/xml/accessibility_service_config.xml`); reads active OTT player titles, episode markers, seekbar timestamps, and mobile browser URL bars (`url_bar` / `location_bar`). |
| `OttCaptureCoordinator.kt` | Sanitizes extracted metadata, resolves browser vs. app labels and site domains, caches artwork bitmaps to `filesDir/thumbnails/`, and smartly merges/upserts watch sessions within a 4-hour window. |
| `StreamLogDatabase.kt` & `WatchEntryDao.kt` | Local Room SQLite database (v2 with `MIGRATION_1_2`) exposing reactive `Flow<List<WatchEntryEntity>>` queries. |
| `InstalledOttDetector.kt` | Detects installed OTT apps via manifest `<queries>` and launches videos or source apps when a watch log row is tapped. |

---

## Required Setup (Android Device or Emulator)

### Important Note About Android Installation & Permissions
Android's OS security model does **not** allow an APK installer to block installation until `NotificationListenerService` or `AccessibilityService` is enabled—those two special permissions must be toggled manually by the user in **Android System Settings** immediately after installation. To enforce mandatory access, **StreamLog blocks access to the Watch Log on launch until both required permissions are granted.**

### Step-by-Step Setup on Mobile

1. **Install the App:**
   - Build and install the APK onto a physical Android device (Android 7.0+ / API 24+, target API 36) or a **local Android Studio emulator with a Google Play system image**.
   - *(Note: Minimal AOSP cloud emulators without Google Play Store cannot install/update third-party OTT apps such as Netflix or the YouTube app; on those, you can test using Chrome at `m.youtube.com`.)*
2. **Launch StreamLog (Mandatory Access Screen):**
   - On launch, StreamLog displays the **Mandatory Device Access Required** screen.
3. **Grant Permission 1 — Notification & Media Access:**
   - Tap **Enable Notification Access** (`Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS`).
   - Select **StreamLog Media Listener** and toggle **Allow notification access** ON.
   - Return to StreamLog.
4. **Grant Permission 2 — Accessibility OTT Watch Reader:**
   - Tap **Enable Accessibility Service** (`Settings.ACTION_ACCESSIBILITY_SETTINGS`).
   - Open **Downloaded apps** (or **Installed services**) → select **StreamLog OTT Watch Reader** → toggle **Use StreamLog OTT Watch Reader** ON and confirm.
   - *(On Android 13+ sideloaded APKs, if the Accessibility toggle is greyed out as "Restricted setting", open **Settings → Apps → StreamLog → ⋮ (top-right menu) → Allow restricted settings**, then return and enable Accessibility.)*
5. **Start Watching:**
   - Once both permissions are active, StreamLog automatically unlocks the **Watch Log**.
   - Open any supported OTT app or play a video in Chrome (`m.youtube.com`)—StreamLog automatically records the thumbnail, title, link, browser/app, site, watched time, and total duration.

---

## Build & Test Commands

```bash
# Run unit & Robolectric tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug
```

---

## Distribution & Play Policy Note

This application declares `android.permission.BIND_NOTIFICATION_LISTENER_SERVICE` and `android.permission.BIND_ACCESSIBILITY_SERVICE` to capture system-wide OTT playback metadata locally. Because both permissions are prohibited on the **Google Play Creator Program**, this app is intended for local/sideloaded testing or standard distribution review rather than Creator Program publishing.
