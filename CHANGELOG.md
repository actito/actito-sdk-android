# CHANGELOG

## Upcoming release

- Add `trackerId` prop to `ActitoNotification` and `ActitoInAppMessage`
- Fix uncaught exception from notification open event during quick action reply
- Fix launch flow by ensuring the post launch flow runs independently
- Fix notification center not being cleared on unlaunch when the inbox module is not used
- Fix notification lifecycle events being emitted more than once
- Fix missing finished presenting event for URL scheme notifications
- Fix finished presenting event being emitted before presented for rate and store notifications
- Fix rate and store notifications reporting as presented when no app could open them
- Fix close window query parameter being ignored for web links in notifications
- Fix notification presentation events being emitted when presenting a callback action on its own
- Fix missing action events when the camera permission is denied
- Fix video notifications crashing instead of failing to present when their content is invalid
- Fix events lost when the service can't be reached, including events sent in the background on Android 15+. They are now stored and sent when possible
- Skip the inbox sync during launch when the inbox is disabled

## 5.3.0

- Add string resources support for beacons foreground service notification title and text
- Fix alert type notification dismissal during configuration changes
- Fix notification activity action bar state during configuration changes
- Fix scrolling for alert notification with actions when required

## 5.2.0

- Add framework detection
- Add new Pass notification type (`re.notifica.notification.Pass`)
- Add integration with Qualifio SDK
- Fix notification UI crash when the required data is unavailable
- Fix trampoline intent flow when the open events fail 

## 5.1.0

- Add a hook to customise the notification generated for the lock screen. 

## 5.0.0

Prior to upgrading to v5.x, consult the [Migration Guide](./MIGRATION.md), which outlines all necessary changes and procedures to ensure a smooth migration.

**Important changes since v4.x:**

- Device and Events components must be accessed though `Actito.device()` and `Actito.events()`
- Updated to Kotlin 2.0
- Improved network request retry mechanism
- Exposed Firebase Messaging handlers
- Added name and size restrictions to tag names, event names and event payloads.
- Crash reporting is deprecated and disabled by default. We recommend using another solution to collect crash analytics.
- Removed Java compatibility classes `*Compat` in favor of Java-compatible module implementations.
- Add required referrer for embedded YouTube videos
- Fix conflicting flags in geo pending intents
- Simplify core component loading and align naming conventions
- Move `device()` and `events()` to `Actito`, removing the need for the KTX import

## 5.0.0-beta.2

- Add required referrer for embedded YouTube videos
- Fix conflicting flags in geo pending intents
- Simplify core component loading and align naming conventions
- Move `device()` and `events()` to `Actito`, removing the need for the KTX import

## 5.0.0-beta.1

- Updated to Kotlin 2.0
- Improved network request retry mechanism
- Exposed Firebase Messaging handlers
- Added name and size restrictions to tag names, event names and event payloads.
- Crash reporting is deprecated and disabled by default. We recommend using another solution to collect crash analytics.
- Removed Java compatibility classes `*Compat` in favor of Java-compatible module implementations.

Prior to upgrading to v5.x, consult the [Migration Guide](./MIGRATION.md), which outlines all necessary changes and procedures to ensure a smooth migration.
