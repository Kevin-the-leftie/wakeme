# WakeMe (`com.wakeme.app`)

A native Android alarm & commuter GPS wake-up application built with **Kotlin**, **Jetpack Compose (Material 3)**, and **MVVM**.

## Features

- **Smart Time Alarms**
  - Create, edit, toggle, and delete one-time or recurring weekday/weekend alarms.
  - Exact scheduling via `AlarmManager.setAlarmClock` with graceful fallback when `SCHEDULE_EXACT_ALARM` is not granted.
  - Live `"Rings in Xh Ym"` countdown banner and per-alarm chips.
  - Snooze intervals, vibration, and gradual volume fade-in.
  - Dismissal challenges: **Standard**, **Math Problem**, or **Shake Phone** (`SensorManager` accelerometer).
- **GPS Destination Wake-Up Alarms (GPS Sentinel)**
  - Arm destination stops with custom trigger radius (`100 m` – `5 km`), address geocoding, or one-tap current GPS coordinates.
  - Persistent `LocationTrackingService` (`ForegroundService` with `location` type) monitoring Haversine distance to armed stops and waking you upon arrival.
- **Full-Screen Wake Experience & Persistence**
  - `AlarmRingingService` (`mediaPlayback` foreground service) + `AlarmRingingActivity` configured for lock-screen wake (`showWhenLocked`, `turnScreenOn`, `USE_FULL_SCREEN_INTENT`).
  - Local SQLite (`WakeMeDatabase`) + `SharedPreferences` persistence across app restarts and device reboots (`BootCompletedReceiver`).
  - Permissions & Reliability dashboard for `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `ACCESS_FINE_LOCATION`, `ACCESS_BACKGROUND_LOCATION`, and `USE_FULL_SCREEN_INTENT`.

## Build & Verify

```bash
./gradlew assembleDebug testDebugUnitTest
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`
