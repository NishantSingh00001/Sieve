# Sieve

An on-device content filter for Instagram and YouTube: covers feed posts
and videos that don't match your interests, and flags scam/phishing/fake
"paid internship" content for review — all running locally on your Android
phone, with no backend, no analytics, and no network permission at all.

Scope for this build (confirmed with the project owner):
- **Android only** for now. True live filtering of the native Instagram/
  YouTube apps isn't possible on iOS without jailbreaking — there's no
  iOS equivalent of Android's AccessibilityService that a third-party app
  can use to read/alter another app's live screen.
- **Sideloaded**, not distributed via Play Store — installed as a direct
  APK, so Play Store review/listing requirements don't apply, though the
  in-app accessibility disclosure is included anyway (see
  `SECURITY_REVIEW.md`).
- **Both Instagram and YouTube, both feed types (Reels + Shorts), from v1.**

## How it works

1. `SieveAccessibilityService` is scoped (via
   `res/xml/accessibility_service_config.xml`) to receive events only from
   `com.instagram.android` and `com.google.android.youtube`.
2. On each relevant screen update, `FeedItemExtractor` walks the visible
   accessibility node tree and extracts one `FeedItem` per detected
   post/reel/video (text, any links, and its on-screen bounding box).
3. Each item is scored by `ScamHeuristics` (regex/keyword rules for
   fake-internship, urgency, and financial-scam patterns, plus
   suspicious/impersonating links) and by `RelevanceFilter` (keyword match
   against your own interest tags, learned lightly from feedback).
4. If either filter flags an item, `OverlayManager` draws a small cover
   directly over that item's bounds explaining why, with a "show anyway"
   button. Nothing is deleted or hidden from the real app's data — only
   visually covered in Sieve's own overlay window.
5. Every decision is written to a local, capped audit log you can review
   and correct from inside the app.

## ⚠️ Before this actually works on your phone

`FeedItemExtractor`'s logic for finding "one feed item" inside each app's
UI is a generic placeholder — Instagram and YouTube don't publish their
view hierarchies, and both change internal resource IDs across versions.
See the doc comment at the top of `FeedItemExtractor.kt` for how to
calibrate `itemContainerIdHints` against the actual app versions installed
on your phone (a `uiautomator dump` while a feed is open is the fastest
way to find the real container IDs). Until that's done, the fallback
heuristic (cluster by nearest scrollable ancestor) will run end-to-end but
won't reliably isolate one post per item.

## Known limitation, by design

Instagram has no public API for a personal feed at all, and the YouTube
Data API doesn't expose the ranked Home/Shorts feed either — only
subscriptions, playlists, and the user's own channel activity. That's why
this app reads the screen directly instead of calling an API; there's no
API that could do this job.

## Build

Standard Gradle/Android Studio project (`minSdk 26`, Kotlin + Jetpack
Compose).

**One-time setup before first open:** `gradle/wrapper/gradle-wrapper.jar`
is not committed to this repo (it's a binary and this project was
scaffolded in a sandbox with no network access to Gradle's distribution
servers to fetch it). Generate it once, from this repo's root, on a
machine with normal internet access and any local Gradle install:

```
gradle wrapper --gradle-version 8.9
```

That regenerates `gradlew`, `gradlew.bat`, and the missing jar consistently.
After that, open the repo root in Android Studio, let it sync, and
build/run the `app` module as normal. No signing config or secrets are
needed for a debug build; see `SECURITY_REVIEW.md` before adding any.

**Build status:** CI (`.github/workflows/android.yml`) compiles the app,
runs the JVM unit tests for the scam and relevance filters, and builds a
debug APK on every push and PR, so the code does compile. It has still not
been run on a phone: `FeedItemExtractor` is uncalibrated against the real
Instagram/YouTube view hierarchies (see above), so treat on-device behavior
as untested until that calibration is done.

Run the tests locally with `gradle testDebugUnitTest`. The CI workflow uses
Gradle 8.9 directly because the wrapper jar is not committed.

## Project docs

- `SECURITY_REVIEW.md` — full permission/data-flow audit.
- `CLAUDE.md` — standing rules for any coding agent working in this repo.
