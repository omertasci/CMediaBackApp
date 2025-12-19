# CMediaBackApp (Android)

Android 12+ app that runs a lightweight **HTTP file server** on your phone so you can browse/download files from a computer on the same Wi‑Fi/LAN using the phone’s local IP (example: `http://192.168.1.38:8080/files/`).

## Features (implemented)
- **Foreground service**: server keeps running until you stop it (or the OS stops it).
- **Folder sharing (SAF)**: pick a folder to share using the system folder picker.
- **Web UI**:
  - `GET /` → redirects to `/files/`
  - `GET /files/` → HTML directory listing
  - `GET /files/<path>` → streams file download
- **Start/Stop** from the app, plus a persistent notification with a Stop action.

## Features (scaffolded / ready to extend)
- **Schedules**: data model + UI screen stub; background workers for start/stop are included, but the schedule creation UI is intentionally minimal.
  - Note: exact “start at 08:00 every day” reliability may require **exact alarms** and user approval on Android 12+; this repo uses WorkManager (best-effort) as the default.

## Build
Open the project in **Android Studio** (Giraffe+ recommended) and Run on a device with Android 12+.

## Security notes
This app is designed for **local networks**. There is **no auth** in this baseline implementation. Don’t expose the port to the internet.



