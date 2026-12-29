# Master KBM for TV

An Android TV (Kotlin + Jetpack Compose) utility that intercepts physical USB/Bluetooth **keyboard and mouse** events system-wide via an `AccessibilityService`, mapping desktop shortcuts directly to Android TV navigation, hardware HDMI inputs, and app management.

---

## Features

### System-Wide Keyboard Mappings
| Shortcut | Action | Notes |
| --- | --- | --- |
| `Win` / `Meta` (Left or Right) | **Home** (`GLOBAL_ACTION_HOME`) | Works across all apps |
| `Escape` | **Back** (`GLOBAL_ACTION_BACK`) | Consumes key repeat |
| `Backspace` (short press) | **Back** (`GLOBAL_ACTION_BACK`) | Guarded when a text input field is focused |
| `Backspace` (hold ≥ 600ms) | **Clear All Apps** | Opens Recents and clicks "Clear all"; gracefully falls back to Recents + safe background cleanup + toast if blocked by Android TV OS |
| `Alt` (tap) | **Recent Apps** (`GLOBAL_ACTION_RECENTS`) | Fires on `ACTION_UP` only when no chord key was pressed (`Alt+Tab` is preserved) |
| `Ctrl + 1..9` | **Switch HDMI Input** | Uses `TvInputManager` (`TYPE_HDMI`) + `TvContract.buildChannelUriForPassthroughInput`, remappable in Dashboard |

### Mouse Input Support
- **Hover, Click & Scroll**: Full pointer focus and scroll-wheel handling inside the Compose dashboard.
- **Configurable Button Remapping** (persisted via DataStore):
  - **Left Click** → Pass through (default)
  - **Right Click** → Back (`GLOBAL_ACTION_BACK`)
  - **Middle Click** → Home (`GLOBAL_ACTION_HOME`)
  - **Side Back Button** → Back
  - **Side Forward Button** → Recents
- **Scroll Wheel Chord**: Optional `Ctrl + Scroll` for Volume Up/Down (or zoom hint).
- **Accessibility Gesture Dispatch (Optional Kill-Switch)**: Toggleable `dispatchGesture` fallback (`OFF` by default so D-pad users are never trapped).

### Leanback / Compose Dashboard
- Accessibility Service status badge + 1-tap `Settings.ACTION_ACCESSIBILITY_SETTINGS` shortcut
- HDMI input detector & `Ctrl + 1..9` slot remapper
- Mouse button & scroll chord configurator
- **Live Key & Mouse Tester** showing keycodes, modifiers, mouse buttons, scroll deltas (`ΔX, ΔY`), and consume status
- Read-only **TV Connection Helper** showing detected/last-used TV IP and ADB status

---

## Setup Instructions

### 1. Enable Wireless ADB on Your Android TV
1. On your TV: **Settings → System → About → Build** (click 7 times to enable Developer Options).
2. Open **Settings → System → Developer options**.
3. Enable **USB debugging** and/or **Wireless debugging**.
   - **Classic TCP/IP (port 5555)**: Note your TV's IP address (shown in the app's Connection Helper card or TV Wi-Fi settings).
   - **Android 11+ Wireless Debugging**: Note the **IP**, **Pairing Port**, and **6-digit Pairing Code**.

### 2. Deploy & Push with `scripts/deploy_and_push.sh`
Copy `.env.example` to `.env` and fill in your TV IP:
```bash
cp .env.example .env
# Edit .env with TV_IP, optional ADB_PAIR_PORT/ADB_PAIR_CODE, and GITHUB_REPO
```

Run the pipeline:
```bash
chmod +x scripts/deploy_and_push.sh
./scripts/deploy_and_push.sh
```

Useful flags:
- `--tv-only` / `--no-push` — Build and deploy to TV, skip Git commit & push
- `--release` — Build release APK instead of debug
- `--no-launch` — Install APK without launching the Leanback activity
- `--dry-run` — Preview commands without executing ADB install or Git push
- `-m "Commit message"` — Specify a custom commit message

### 3. Enable the Accessibility Service on Your TV
1. Launch **Master KBM for TV** on your Android TV.
2. Click **Enable Accessibility Service** (opens `Settings.ACTION_ACCESSIBILITY_SETTINGS`).
3. Select **Master KBM for TV Key & Mouse Interceptor** and toggle it **On**.

*(Or enable it via ADB for testing — verify the component name matches your ROM):*
```bash
adb shell settings put secure enabled_accessibility_services com.masterkbm.tv/.service.KeyInterceptorService
adb shell settings put secure accessibility_enabled 1
```

---

## Hardware & OS Caveats

### HDMI Input Switching (`Ctrl + 1..9`)
- Requires the TV to expose hardware `TvInputInfo.TYPE_HDMI` passthrough inputs via `TvInputManager`.
- Emulators, Chromecast with Google TV, and streaming sticks without HDMI-in ports will report **0 HDMI inputs** — the app handles this safely and displays a toast instead of crashing.
- Some vendor TV ROMs require a custom launcher or permission to switch HDMI inputs; if blocked, an on-screen message explains the error.

### Mouse Visibility & Limitations on Android TV
- **Cursor Visibility / Auto-Hide**: Android TV controls the system mouse pointer rendering and auto-hide timeout at the OS/WindowManager level. Apps cannot force a permanently visible custom cursor globally without drawing an overlay.
- **Relative Mouse Capture**: Games or remote-desktop apps that request pointer capture (`View.requestPointerCapture()`) bypass standard Accessibility hover events.
- **Third-Party App Support**: Some Leanback streaming apps ignore mouse hover or scroll wheel events and only respond to D-pad events. Use the optional **Gesture Dispatch** toggle only if needed, and keep it **OFF** if you primarily navigate with a D-pad remote.
- **Clear All Apps**: Recent Android TV OS versions restrict silent background task killing. When the Recents screen does not expose a clickable "Clear all" button, the app falls back to opening Recents, running safe `killBackgroundProcesses()` for non-system apps, and showing a toast.

---

## GitHub Repository & CI
- Suggested repository name: **`Master KBM for TV`** (GitHub URL slug: `Master-KBM-for-TV`).
- `.github/workflows/android-ci.yml` automatically runs:
  - `./gradlew testDebugUnitTest`
  - `./gradlew lintDebug`
  - `./gradlew assembleDebug`
  - Uploads the debug APK as a workflow artifact.

---

## Project Structure
```text
├── .github/workflows/android-ci.yml
├── .env.example
├── .gitignore
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/gradle-wrapper.properties
├── scripts/
│   └── deploy_and_push.sh
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── res/
        │   │   ├── drawable/ (tv_banner.xml, ic_launcher_*.xml)
        │   │   ├── mipmap-anydpi-v26/ic_launcher.xml
        │   │   ├── values/ (strings.xml, themes.xml)
        │   │   └── xml/accessibility_service_config.xml
        │   └── java/com/masterkbm/tv/
        │       ├── MasterKbmApp.kt
        │       ├── data/ (SettingsRepository.kt, LiveInputBus.kt)
        │       ├── model/Models.kt
        │       ├── service/ (KeyInterceptorService.kt, KeyShortcutStateMachine.kt,
        │       │             TvInputHelper.kt, TextInputGuard.kt,
        │       │             ClearAllAppsHelper.kt, MouseGestureHelper.kt)
        │       ├── ui/ (MainActivity.kt, DashboardScreen.kt, theme/Theme.kt)
        │       └── util/TvDiagnostics.kt
        └── test/java/com/masterkbm/tv/KeyShortcutStateMachineTest.kt
```
