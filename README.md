# Event DND

An Android app that turns on Do Not Disturb while a calendar event is happening and turns it off afterwards. Needs Android 15 or newer.

## Which events count

Timed events on visible calendars, unless they are marked "free", declined or cancelled. All-day events are ignored. To change this, edit `silencesPhone` in `app/src/main/java/com/localtouch/eventdnd/Planner.kt`.

Alarms and media still play. Calls and messages follow your phone's own DND exceptions.

## Install

1. On GitHub, open **Actions**, choose the latest **Build APK** run and download **event-dnd-apk**.
2. Unzip it on your phone and open `app-debug.apk`. Allow installs from that app if asked. Samsung's **Auto Blocker** (Settings > Security and privacy) blocks sideloaded apps, so you may need to turn it off while installing.
3. Open Event DND, grant the three permissions and turn on the switch.

Each GitHub build is signed with a new debug key, so uninstall the old version before installing a newer one.

## How it works

`Syncer.sync()` reads the next 24 hours of events, sets DND to match, and sets an alarm for the next start or end. It also runs when the calendar changes, after a restart, and at least every 6 hours.

The app has no internet permission, so calendar data stays on the phone.

## Build it yourself

`./gradlew testDebugUnitTest assembleDebug` (needs JDK 17+ and the Android SDK).
