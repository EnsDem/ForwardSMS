# ForwardSMS

**ForwardSMS** is an Android app that automatically forwards incoming SMS messages to designated phone numbers based on customizable rules.

## Features (v2.0)

- **Flexible Sender Rules**: Forward SMS from specific phone numbers, alphanumeric sender IDs (e.g., bank names like `GARANTI`), or all senders (`*`).
- **Smart Phone Number Matching**: Handles formatting and country-code variations automatically (e.g., `0532 111 22 33` matches `+905321112233`) while preventing area-code or shortcode collisions.
- **Keyword Filtering**: Optionally match only messages containing specific comma-separated keywords (e.g., `kod, şifre`), with Turkish case-insensitive matching.
- **Per-Rule & Global Controls**: Pause/resume all forwarding with a master switch, toggle individual rules, edit existing rules, or delete with Undo.
- **Sender Context Option**: Choose whether forwarded messages include `[Gelen: <sender>]` at the top or send only the raw message body.
- **Long & Multipart SMS Support**: Properly combines incoming multipart SMS segments and splits long outgoing messages via `sendMultipartTextMessage`.
- **Loop & Duplicate Guards**: Prevents forwarding an incoming SMS right back to its sender and avoids duplicate sends to the same destination.
- **Forwarding History & Notifications**: Track sent/failed forwards in the **Geçmiş** tab and optionally receive status notifications.
- **Rule Tester (Dry Run)**: Simulate an incoming sender and SMS message in **Kural Testi** without sending any real SMS.
- **Modern Material 3 UI**: Clean Turkish interface with light/dark mode support, Edge-to-Edge layout, and contact picker integration.

## Permissions

- `RECEIVE_SMS` — Read incoming SMS broadcasts when they arrive.
- `SEND_SMS` — Forward matching messages to destination numbers.
- `POST_NOTIFICATIONS` (Android 13+) — Show optional forwarding status notifications.

## Opening & Editing the Project

- **Android Studio (Recommended)**: Open the root `ForwardSMS` folder in Android Studio to inspect Java code, preview XML layouts, build APKs, or test in the Android Emulator (you can simulate incoming SMS under **Extended Controls (`...`) → Phone → SMS message**).

## Building & Testing from CLI

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew lintDebug
```

The generated debug APK will be located at `app/build/outputs/apk/debug/app-debug.apk`.
