<img src="icon.png" alt="Blip icon" width="120" align="left">

# Blip

Restores the old blinking-notification behaviour on phones without a notification LED.

<br clear="left">


Blip restores the old blinking-notification behaviour on phones without a notification LED (tested on Samsung Galaxy S26 FE / One UI 6+, Android 13+). When an SMS arrives while the screen is off, the screen wakes and shows a small pulsing dot in the top-right corner that keeps blinking until you open or clear the message.

## What it does

- Listens for new SMS messages (uses Android's notification-listener access; nothing leaves the phone, there are no accounts, no analytics and no network permission at all)
- Wakes the screen and shows a full-screen black page with a pulsing dot, top-right
- The dot keeps blinking until you open or clear the message (up to 5 minutes, then it lets go)
- Works with the screen locked and Always-On Display off; on AOD-on phones the wake shows over the AOD
- Pick your colour in the app: 12 shades, and the choice drives the dot everywhere (in-app test, lock-screen wake)
- A hidden test button lets you fire a blink any time without a real SMS

## Install

1. Grab the latest APK from [Releases](../../releases) and sideload it (Play Protect will warn about unknown apps; choose *More details > Install anyway*).
2. Open Blip and grant the two things it asks for: notification access (to see incoming SMS) and notifications permission.
3. In Blip, set **Wake and blink** on for the dark-screen case.
4. For the cleanest result: turn AOD off (Settings > Lock screen and AOD > Always On Display) and leave Lock screen notifications on Show content so Messages still surfaces its own text if you want it.

Nothing else to configure. No cloud, no subscription, ~80 KB.

## How it works (for the curious)

Blip is a plain Android app (no dependencies, three small classes):

- `BlipService` is a `NotificationListenerService` that watches for newly posted Messages notifications, and holds the blink overlay logic (a `TYPE_APPLICATION_OVERLAY` dot plus a partial wake lock while it pulses)
- `TurnScreenOnActivity` is the wake screen: `setShowWhenLocked` + a full-screen-intent notification to light the screen from lock; the notification cancels itself the instant the wake screen appears
- `MainActivity` is the colour picker and status page

The wake notification only exists long enough to fire the full-screen intent; it is hidden on the lock screen and auto-cancels within 2 seconds even if the wake screen never appears.

## Build

    ./build.sh

Requires Android build-tools (aapt2, d8, zipalign, apksigner) and a JDK 8+ on PATH, plus `ANDROID_JAR`. Signing needs `KEYSTORE_PASS` in the environment (the keystore is not in the repo).

## Privacy

No internet permission. No accounts. SMS content is never read, stored or transmitted; the service only reacts to the fact that a message arrived.

## License

MIT
