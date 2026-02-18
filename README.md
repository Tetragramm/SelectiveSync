# SelectiveSync

An Android app for selectively syncing audiobooks (or any folder-per-item library) with [Syncthing](https://syncthing.net/). When you have more content than phone storage, SelectiveSync lets you choose exactly which items to download by managing Syncthing's `.stignore` file through its REST API.

## How it works

Syncthing's ignore patterns let you exclude files from syncing. SelectiveSync uses a whitelist approach:

```
!/Book Title \[ID\]/

*
```

The `*` at the bottom ignores everything. Lines starting with `!/` before it are exceptions — whitelisted folders that **will** sync. SelectiveSync reads and writes these patterns via the Syncthing REST API, so Syncthing itself handles the actual file transfer.

When you **uncheck** a downloaded item, SelectiveSync:
1. Removes its whitelist entry from `.stignore` (stops future syncing)
2. Deletes the local folder from your device (frees the space immediately)

## Features

- Browse all available items from Syncthing's **global index** — including ones not yet downloaded
- Search by name
- Filter by: **All**, **Downloaded**, **Not Downloaded**
- Per-item download toggle with confirmation dialog before deletion
- Works with Syncthing's self-signed HTTPS certificate

## Requirements

- Android 10 (API 29) or higher
- [Syncthing for Android](https://github.com/syncthing/syncthing-android) installed and running
- Syncthing configured with at least one folder whose top-level subdirectories are the items you want to selectively sync (e.g. one folder per audiobook)

## Setup

### 1. Find your Syncthing API key

Open the Syncthing web UI (usually `http://localhost:8384` on desktop, or via the Android app's "Web GUI" button). Go to **Actions → Settings → API Key**.

### 2. Configure SelectiveSync

On first launch, tap the ⚙ icon and enter:

- **Syncthing URL** — e.g. `https://localhost:8384` (use `https://` if Syncthing has TLS enabled, which is the default on Android)
- **API Key** — from step 1
- Tap **Load Folders**, then select the folder containing your audiobooks (or other library)
- Tap **Save**

### 3. Grant storage permission

To delete local files when you uncheck an item, SelectiveSync needs the **All Files Access** permission (`MANAGE_EXTERNAL_STORAGE`). A banner will appear on the main screen — tap **Grant** to open the system settings page.

### 4. Use it

The main screen lists every top-level subfolder in your chosen Syncthing folder. Check an item to download it; uncheck to remove it from the device. Use the search bar or filter chips to find what you want.

## Building from source

### Prerequisites

| Tool | Version | Install |
|------|---------|---------|
| JDK | 17 or 21 | `sudo apt install openjdk-21-jdk` |
| Android SDK | API 35 | [Android Studio](https://developer.android.com/studio) or `sdkmanager` |
| Build Tools | 35.0.0 | `sdkmanager "build-tools;35.0.0"` |

### Build

```bash
git clone https://github.com/yourname/SelectiveSync.git
cd SelectiveSync
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

## Notes and limitations

**Global index required** — SelectiveSync fetches the full list of available items using `global=true` on the Syncthing browse API, which shows what's available on remote peers. If your device isn't currently connected to any Syncthing peer, only locally-present items will appear.

**Top-level folders only** — The app manages one level of subfolders inside the chosen Syncthing folder. Nested folder structures are not supported.

**One Syncthing folder** — Only one folder is designated as the library. To change it, go back to Settings.

**Self-signed certificates** — SelectiveSync accepts Syncthing's self-signed TLS certificate. Do not expose your Syncthing API to untrusted networks.

**`.stignore` coexistence** — SelectiveSync only manages lines of the form `!/name/` and the `*` catch-all. Other patterns you've added manually are preserved.

## Technical overview

| Layer | Technology |
|-------|-----------|
| UI | Jetpack Compose + Material3 |
| State | ViewModel + StateFlow |
| Networking | Retrofit 2 + OkHttp 4 |
| Persistence | Jetpack DataStore |
| Build | Gradle 8.11 with version catalog |

### Syncthing API endpoints used

| Method | Endpoint | Purpose |
|--------|----------|---------|
| GET | `/rest/config/folders` | List all folders |
| GET | `/rest/db/browse?folder=…&levels=1&global=true` | List top-level items |
| GET | `/rest/db/ignores?folder=…` | Read current `.stignore` |
| POST | `/rest/db/ignores?folder=…` | Write updated `.stignore` |
