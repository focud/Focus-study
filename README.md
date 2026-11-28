# FOCUS – Study Companion (Android)

A native Android starter project for UPSC/MPSC study tracking.

## Included
- Pomodoro countdown timer with configurable focus and break durations
- Stopwatch mode
- Subject selection and subject-wise totals
- Daily study target and progress
- Local study history and summary reports
- Break-reminder preference toggle
- Leaderboard screen with clearly labelled sample aspirant entries

## Build the APK using GitHub Actions (no Android Studio required)
1. Upload the contents of this project folder to a GitHub repository's `main` branch.
2. The workflow in `.github/workflows/android-apk.yml` starts automatically after the upload.
3. In GitHub, open the repository's **Actions** tab and select **Build FOCUS Android APK**.
4. When the run succeeds, open it and download the **FOCUS-Study-Companion-APK** artifact.
5. Extract the downloaded artifact ZIP; it contains `app-debug.apk`. Transfer that APK to your Android phone and install it.

## Notes
- Data is stored locally on the device using SharedPreferences.
- The leaderboard is a local demo, not a live online ranking. A real multi-user leaderboard needs a backend, user accounts, and privacy controls.
- The break-reminder toggle currently stores the user's preference; OS-level scheduled notifications are not wired in this starter.
- Study time is recorded when a Pomodoro focus cycle completes, or when the user taps “Save focus session” in stopwatch mode.
