# Security Review — Sieve

Audited against the standard 5-mistake checklist, plus the risk surface
that's actually specific to this app (AccessibilityService + overlay
permissions, since this app has no backend at all).

## The 5 standard mistakes

| # | Mistake | Status | Notes |
|---|---|---|---|
| 1 | Secrets in frontend code | N/A | No API keys, no backend, no `.env` needed by the app itself. `.gitignore` still excludes `.env*`/keystores as a standing rule. |
| 2 | Data access without rules | N/A | No database, no multi-user data model. All storage is this app's own private internal storage (`Context.filesDir`), which the OS sandboxes to this app's UID alone. |
| 3 | Unlimited uploads | N/A | No upload feature exists. `AndroidManifest.xml` requests no `INTERNET` permission at all, so the app is structurally unable to upload anything even if a bug tried to. |
| 4 | Paid features unchecked server-side | N/A | No payments, no server, no paid tier. |
| 5 | Uncapped AI/agent endpoints | N/A | No AI API is called. All classification (`ScamHeuristics`, `RelevanceFilter`) runs as plain Kotlin logic in-process. |

The common thread: this app has no network surface at all, so an entire
class of mistakes doesn't apply by construction, not by policy. That's
deliberate — see "No INTERNET permission" below.

## This app's actual risk surface

### 1. `BIND_ACCESSIBILITY_SERVICE` / AccessibilityService scope
- `accessibility_service_config.xml` restricts `packageNames` to exactly
  `com.instagram.android` and `com.google.android.youtube`. The service
  cannot receive events from, or act on, any other app — not banking apps,
  not messaging apps, not the system UI.
- `eventTypes` is limited to `typeWindowContentChanged|typeWindowStateChanged`.
  No touch-exploration mode, no key-event interception, no gesture capture.
- The prominent in-app disclosure (`OnboardingScreen` + the
  `accessibility_service_description` string) is shown before the user is
  sent to Android's accessibility settings, names exactly what is read and
  why, and is not folded into a general privacy policy — matching Play
  Store's disclosure requirement even though this build is sideloaded, not
  distributed on the Store.

### 2. `SYSTEM_ALERT_WINDOW` / overlay windows
- Overlays are added as `TYPE_ACCESSIBILITY_OVERLAY`, the window type an
  `AccessibilityService` is allowed to add without the separate "draw over
  other apps" permission dialog. They are positioned only at the exact
  bounds of a flagged item (`OverlayManager.showCover`), never full-screen.
- Every overlay is removed either when the user taps "show anyway" or when
  `pruneStale()` detects the underlying item is no longer present — no
  overlay can persist after its target scrolls away or the app is closed.

### 3. No INTERNET permission
- The manifest requests no `android.permission.INTERNET`. This is the main
  hard guarantee behind "nothing leaves the device": it's not a promise
  about what the code does, it's a constraint the OS enforces regardless
  of what the code does. Any future contributor adding a network call will
  hit a `SecurityException` at runtime until this permission is explicitly
  added back — which should itself trigger a security-review discussion,
  not be a casual addition.

### 4. Local data minimization
- `AuditLogStore` keeps only an 80-character text preview per entry
  (`textPreview`), not full captured post/caption text, and caps the log
  at 500 entries (oldest dropped first). The goal is "enough for the user
  to recognize what was filtered," not "a transcript of their feeds."
- `InterestProfile` and the audit log are both plain JSON in app-private
  internal storage, excluded from cloud backup by
  `data_extraction_rules.xml` (`<exclude domain="root" />` under
  `cloud-backup`), so neither survives a device restore to a new phone via
  Google's backup service.
- No content (captions, usernames, URLs, or classification scores) is
  logged to Logcat in release-shaped code paths. Exceptions in the
  extraction/filter pipeline are caught and swallowed to `emptyList()`
  rather than logged with payload content.

### 5. Scam-link handling
- `ScamHeuristics` never resolves, fetches, or follows any URL it detects
  — it pattern-matches on the literal link text only. This is intentional:
  a scam-filtering feature that itself fetches attacker-controlled URLs
  would be a bigger risk than the scams it's trying to catch.

## Known open risk (not a code issue — a policy/legal one)

Reading another app's screen content and acting on it sits in a gray zone
against Instagram's and YouTube's Terms of Service around automated
interaction with their apps, independent of anything in this codebase.
Since this build is sideloaded and personal-use only (not distributed via
Play Store, per the project's current scope), Play Store accessibility
policy enforcement doesn't apply, but the platforms' own ToS risk still
does. This was flagged to the project owner before implementation began
and is a standing, accepted risk for personal use — not something further
code changes can resolve.

## What a future contributor should re-check before merging anything

- Any new `implementation(...)` dependency: does it open a network path
  (analytics, crash reporting, ad SDKs)? If yes, stop and discuss before
  merging — it breaks the "no network permission at all" guarantee above.
- Any change to `AndroidManifest.xml` permissions: re-run this review.
- Any change to what `AuditEntry`/`InterestProfile` stores: keep it to the
  minimum needed to explain a filter decision, not raw feed content.

## Build and test tooling (added with the CI workflow)

- `junit:junit:4.13.2` is a `testImplementation` dependency only. It is not
  packaged into the APK and adds no runtime code or network path.
- `.github/workflows/android.yml` has read-only `contents` permission, uses
  the runner's preinstalled Android SDK, and needs no secrets. It builds an
  unsigned debug APK only; no signing keys belong in this repo or in CI.
- `testOptions.unitTests.isReturnDefaultValues = true` only affects the
  local JVM test classpath, so tests can construct `FeedItem` objects.
