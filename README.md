# کلیک‌یار (ClickYar) — Android 2.2.0

A Persian, offline-first, general-purpose Android tap utility for user-defined touch coordinates.

## Features
- Persian RTL interface.
- One to twenty user-defined points, entered as x,y pairs separated by semicolons or new lines.
- Persian and Arabic-Indic numerals are accepted.
- Coordinates are validated against the current physical display bounds before starting.
- Interval: 100–60,000 ms (Android gesture dispatch is not a guaranteed sub-100 ms scheduler).\n- One-time time-of-day reminder notification; the reminder never starts taps automatically and the user must open the app and press Start.
- Tap limit: 1–10,000; zero means unlimited and requires a separate confirmation.
- 0–60 second countdown.
- Draggable accessibility overlay with Pause, Stop and Close.
- Gesture completion callback: only completed gestures increment the counter; a cancelled or rejected gesture stops the run.
- A display-off or orientation/size change stops the run.
- Settings are stored locally. An old run never resumes after app/service reconnection.
- No INTERNET permission, accounts, analytics, ads, remote code, screen-content reading or data upload.

## Privacy and permission design
The app uses an Android AccessibilityService only to dispatch the exact screen coordinates the user enters. Its metadata declares canPerformGestures=true and canRetrieveWindowContent=false. The event handler intentionally does not inspect event text or window contents. The app displays a separate in-app disclosure and requires an affirmative consent tap before enabling the service flow.

The service is not marked isAccessibilityTool=true: this is a general-purpose automation utility, not a tool whose primary purpose is assisting people with disabilities. Do not submit it to Google Play without completing the current Accessibility API declaration and policy review. Direct APK installation is separate from Play Store approval.

## Safety limits
This is a generic touch utility. It does not log in to other apps, read passwords or OTPs, submit financial transactions, automatically start scheduled taps, schedule actions before a permitted session, jump queues, or bypass a target app's limits. Use only where automation is expressly allowed. Always test on a harmless screen first.

## Install on Samsung / Android
1. Download and open the APK, then allow installation from the file manager or browser you used.
2. Open ClickYar and read the in-app disclosure; tap the consent button.
3. Open Android Settings → Accessibility → Installed apps and try to enable the ClickYar service.
4. On Android 13 and later, a sideloaded APK may show “Restricted setting”. If that happens, open Settings → Apps → ClickYar → More (⋮) → Allow restricted settings, confirm only if you trust this app, then return to Accessibility and enable the service. The app includes a shortcut to its App info screen.
5. No “Display over other apps” permission is needed: the floating panel uses the AccessibilityService overlay type.
6. Optional: set a one-time reminder; Android may deliver inexact alarms later than the selected minute. The notification only opens the app; you must manually press Start.\n7. Enter coordinates in physical screen pixels, save settings, and start. Drag the panel's top handle to move it; use Pause or Stop at any time.

## Build and verification
GitHub Actions runs unit tests, Android lint, and an Android 16 (API 36) debug build. The APK is uploaded only if all steps succeed.
