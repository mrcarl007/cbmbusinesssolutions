# Event DND

An Android app that turns on Do Not Disturb while a calendar event is happening and turns it off afterwards. Needs Android 15 or newer.

## Which events count

Timed events on visible calendars, unless they are marked "free", declined or cancelled. All-day events are ignored. To change this, edit `silencesPhone` in `app/src/main/java/com/localtouch/eventdnd/Planner.kt`.

Alarms and media still play. Calls and messages follow your phone's own DND exceptions.

## Install

1. On your phone, download [event-dnd.apk](https://github.com/mrcarl007/cbmbusinesssolutions/releases/latest/download/event-dnd.apk) and open it. If it saved under another name, rename it to `event-dnd.apk`.
2. Allow installs from that app if asked. Samsung's **Auto Blocker** (Settings > Security and privacy) blocks sideloaded apps, so you may need to turn it off while installing.
3. Open Event DND, grant the three permissions and turn on the switch.

From version 1.2, the app shows an **Update** button when you open it and a newer version is out. Tap it, then open the download to install it over the old one. Version 1.0 was signed with a temporary key, so uninstall that one first.

## Publish a new version

Raise `versionCode` and `versionName` in `app/build.gradle.kts` and push to the default branch. GitHub tests, signs and publishes it. This needs two repository secrets, `SIGNING_KEY_BASE64` and `SIGNING_KEY_PASSWORD`. Never commit the key: without it, existing users can't update.

## How it works

`Syncer.sync()` reads the next 24 hours of events, sets DND to match, and sets an alarm for the next start or end. It also runs when the calendar changes, after a restart, and at least every 6 hours.

Calendar data stays on the phone. The app uses the internet only to ask GitHub for the newest version number when you open it.

## Build it yourself

`./gradlew testDebugUnitTest assembleDebug` (needs JDK 17+ and the Android SDK).
