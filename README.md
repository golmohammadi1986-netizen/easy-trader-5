# EasyTrader Clicker — Android

A general-purpose Android accessibility clicker with multi-point tapping, a configurable interval, a tap limit, a start countdown, and a floating Stop panel.

## What it does
- User-defined screen coordinates (`x,y`); use semicolons to cycle through multiple points.
- Configurable interval (100–60,000 ms), tap limit (0 = unlimited), and start countdown (0–60 seconds).
- Floating status and emergency Stop control while another app is open.
- No account login, password, OTP, broker API, or network access.

## Important limits
This app is a generic touch-automation utility. It does **not** place securities orders, automate order submission, send orders before the exchange/broker's permitted time, bypass queue rules, or evade rate limits. Use automated taps only where the target app and applicable rules permit them. Always test coordinates in a harmless app first.

## Build
GitHub Actions is configured to build a debug APK on pushes to `main`. Open the repository's **Actions** tab, open the latest **Build Android APK** run, and download the `EasyTraderClicker-debug-apk` artifact when the run succeeds.

## Install and setup
1. Install the APK on Android 7.0 or later.
2. Open the app and enable its Accessibility service in Android Accessibility settings.
3. Grant **Display over other apps** permission for the floating Stop panel.
4. If you grant overlay permission after enabling Accessibility, turn the service off and on once so the panel can initialize.
5. Enter coordinates in physical screen pixels. Example: `500,1200;800,1200`.
6. Set interval, tap limit, and countdown; press **Start**.
7. Switch to the target app. Use the floating **Stop** button or reopen EasyTrader Clicker and press **Emergency Stop**.

## Project
Native Java Android app. Package: `com.moneypilot.easyclicker`.
