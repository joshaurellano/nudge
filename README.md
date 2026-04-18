# Nudge 📱

A Flutter app that monitors your app usage and sends nudges/reminders to help you reduce screen time and build healthier digital habits.

---

## Features

- Tracks foreground time for all apps on your device
- Sends nudges and reminders when you've been using an app too long
- Works on Android (including ColorOS/OPPO devices)

---

## Requirements

- [Flutter](https://flutter.dev/docs/get-started/install) SDK
- Android Studio **or** VS Code with the Flutter/Dart extensions
- An Android device or emulator running **Android 5.1 (API 22)** or higher
- ADB (Android Debug Bridge) for device testing

---

## Getting Started

### 1. Clone the repository

```bash
git clone https://github.com/your-username/nudge.git
cd nudge
```

### 2. Install dependencies

```bash
flutter pub get
```

### 3. Run the app

Connect your Android device via USB (or start an emulator), then:

```bash
flutter run
```

---

## Android Permissions

Nudge requires the **Usage Access** permission to read app usage data. This is a special permission that cannot be granted automatically — the user must enable it manually.

When prompted, go to:

```
Settings → Privacy (or Digital Wellbeing) → Usage Access → Nudge → Allow
```

> **Note for OPPO/ColorOS users:** If you are on a ColorOS device, standard usage stats APIs may not return accurate data. Nudge works around this by reading raw activity events directly from the system instead of relying on aggregated stats.

---

## Project Structure

```
nudge/
├── android/
│   └── app/src/main/kotlin/com/example/nudge/
│       └── MainActivity.kt       # Native Android usage stats bridge
├── lib/
│   └── main.dart                 # Flutter UI and app logic
└── pubspec.yaml
```

---

## How It Works

Nudge uses a native Android `MethodChannel` to communicate between Flutter and the Android platform layer.

On the Android side, `MainActivity.kt` uses the `UsageStatsManager` API to query raw `ACTIVITY_RESUMED` and `ACTIVITY_PAUSED` events, then manually calculates the total foreground time per app. This approach is more reliable than the standard aggregated stats API, which does not populate correctly on some devices (notably ColorOS/OPPO).

The data is passed back to Flutter, where the UI displays usage summaries and triggers nudges based on configurable thresholds.

---

## Contributing

Pull requests are welcome! If you find a bug or want to suggest a feature, feel free to open an issue.

---

## Credits & References

The native Android `UsageStatsManager` implementation in this app is based on the following article:

**Track App Usage in Flutter: How I Fetched Screen Time for WhatsApp, Facebook & Others**
by Naeem Ahmed
https://medium.com/@naeemahmedpnl/track-app-usage-in-flutter-how-i-fetched-screen-time-for-whatsapp-facebook-others-e237c7205a41