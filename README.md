# Event Inspector

Chucker-style inspector for analytics events on Android. Every event you log shows up in a
notification (last 5 events) and in a searchable list screen with full parameters. Debug builds only:
release builds use a no-op artifact with the same API.

Works with any analytics SDK (Firebase, Braze, Adjust, Facebook, RevenueCat, ...). You call
`EventInspector.log` next to your existing analytics call.

## Setup

Add JitPack to `settings.gradle`:

```groovy
dependencyResolutionManagement {
    repositories {
        maven { url "https://jitpack.io" }
    }
}
```

Add both artifacts:

```groovy
debugImplementation "com.github.UtkuGlsvn.event-inspector:eventinspector:<version>"
releaseImplementation "com.github.UtkuGlsvn.event-inspector:eventinspector-no-op:<version>"
```

If you have extra build types that don't inherit from `release` (for example the ones the
baselineprofile plugin creates), add the no-op artifact to them as well.

## Usage

No initialization is needed. The library picks up the application context at startup.

```kotlin
// Bundle, e.g. right before FirebaseAnalytics.logEvent(name, bundle)
EventInspector.log(EventInspector.Source.FIREBASE, name, bundle)

// Map
EventInspector.log(EventInspector.Source.BRAZE, "paywall_viewed", mapOf("placement" to "home"))

// User properties
EventInspector.logUserProperty(EventInspector.Source.FIREBASE, "plan", "premium")

// Open the list screen yourself, e.g. from a debug menu
startActivity(EventInspector.getLaunchIntent(context))

// Optional
EventInspector.configure(maxEvents = 1000, showNotification = true)
```

## Notes

- Events are kept in memory only (default 500, oldest dropped first). They are gone after process
  death.
- On Android 13+ the notification needs the `POST_NOTIFICATIONS` runtime permission. The debug
  artifact declares it; your app must request it. Without it, events are still recorded and visible
  in the list screen.
- Notification updates are debounced (300 ms), so bursts of events don't hit the system rate limit.
- Nested Bundles (such as Firebase `items`) are expanded in the detail screen.

## Modules

| Module | Purpose |
|---|---|
| `eventinspector` | Debug implementation: store, notification, Compose UI |
| `eventinspector-no-op` | Same public API, empty bodies |
| `sample` | Demo app |

## License

Apache License 2.0. See [LICENSE](LICENSE).
