# EasyTrader Clicker (Android)

A user-controlled Android accessibility clicker for repeatable screen taps.

## Safety and scope
- General-purpose touch automation utility.
- It does not connect to a brokerage API, submit orders, bypass trading-session restrictions, or attempt to jump a securities order queue.
- The user must open the target app, choose coordinates, and manually press Start.
- Use only where automated tapping is permitted by the app/service and applicable rules.

## Build
GitHub Actions builds a debug APK on every push to `main`. Download it from the workflow run's **Artifacts** section.

## Install / first run
1. Install the APK on Android 7.0 or later.
2. Open the app and tap **Accessibility settings**.
3. Enable **EasyTrader Clicker** in Android Accessibility settings.
4. Return to the app. Enter screen coordinates as `x,y`; multiple points can be separated by semicolons, e.g. `500,1200;800,1200`.
5. Enter interval and tap limit, then press Start. Press Stop at any time to halt.
6. Disable the accessibility service when you no longer need it.

Coordinates are physical screen pixels. Check them carefully in a harmless test app first.
