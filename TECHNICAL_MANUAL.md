# Technical Manual: Smart Call Recorder Implementation

This document details the architecture and technical strategies used to overcome recording restrictions on Android 15.

## 🏗 Architecture

The app follows a modular engine pattern:

### 1. CallDetectionService
A Foreground Service that listens to telephony states using `TelephonyCallback` (Android 12+) and `PhoneStateListener` (Legacy).
*   **Android 15 Fix**: Declares `foregroundServiceType="microphone"` and calls `startForeground()` immediately in `onCreate` with a notification to avoid `ForegroundServiceStartNotAllowedException`.

### 2. RecorderEngine Interface
Abstracts the recording logic into two implementations:
*   **StandaloneEngine**: Uses `MediaRecorder` with `AudioSource.VOICE_RECOGNITION`. This source provides higher sensitivity on modern kernels to capture the earpiece vibrations.
*   **ShizukuEngine**: Executes privileged shell commands. It uses `IShizukuService` to run `tinycap` or `appops` modifications to access protected audio streams.

## 🔓 Xiaomi/HyperOS Bypass Technique

On Xiaomi devices, the native recorder is hidden by a "Google Overlay". We bypass this using Shizuku's shell privileges:

```bash
# Removing the restriction overlay
pm uninstall -k --user 0 com.android.phone.cust.overlay.miui
# Re-enabling the hidden Xiaomi In-Call UI
pm install-existing com.android.incallui
```

This modification is persistent across reboots and allows the user to set the Xiaomi Dialer as the default phone app, which supports silent recording.

## 🛡 Android 15 Security Compliancy

*   **Package Visibility**: Added `<queries>` for Shizuku's package (`moe.shizuku.privileged.api`) to the Manifest to allow detection on API 30+.
*   **Storage Access**: Recordings are saved in the app's private external directory (`getExternalFilesDir`) to bypass the strict scoped storage rules for public folders without requiring "Manage All Files" permission.
*   **Light Status Bar**: Programmatic theme adjustment to ensure e-ink/black status bar icons on light backgrounds.

## 🌐 Localization
Uses the `AppCompatDelegate.setApplicationLocales()` API for runtime language switching without activity restart artifacts.
