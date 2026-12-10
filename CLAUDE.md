# CLAUDE.md — Sieve

Guidance for any Claude session (or other coding agent) working in this repo.

## What this project is

An Android-only, sideloaded, on-device content filter for the Instagram and
YouTube apps, built around an `AccessibilityService`. See `README.md` for
the project brief and `SECURITY_REVIEW.md` for the full security posture.

## Security rules (apply to every change in this repo)

- **Never add the `INTERNET` permission, a network client library, or any
  analytics/crash-reporting SDK** without first flagging it to the user and
  updating `SECURITY_REVIEW.md`. The entire premise of this app is "nothing
  leaves the device" — that must stay enforced by the manifest, not just by
  convention.
- **Never widen `accessibility_service_config.xml`'s `packageNames`** beyond
  Instagram and YouTube, and never add `eventTypes` or flags (touch
  exploration, key events, gesture capture) beyond what's already there,
  without discussing why with the user first.
- **Never log raw feed content** (captions, usernames, full post text) to
  Logcat or persist more than the existing 80-char preview in the audit
  log. Exceptions in the extraction/filter pipeline should fail closed
  (return empty/no-op) rather than crash or verbosely log payload content.
- **Never resolve, fetch, or follow a URL found in feed content.**
  `ScamHeuristics` pattern-matches on literal text only — keep it that way.
- **No secrets, ever, anywhere in this repo.** There are none today by
  design (no backend, no API keys). If a future feature seems to need one,
  that's a signal to re-examine the feature, not to add a `.env` file.
  Gitleaks runs in CI (`.github/workflows/gitleaks.yml`) on every push and
  PR.
- **Keep the dependency list short.** Every third-party library is a
  potential data path off the device; justify additions in the PR
  description.

## Workflow

- Deliver changes as a pull request for the user to review and merge
  themselves — never commit directly to the default branch.
- Don't add Claude as a commit author, co-author, or contributor anywhere
  (no `Co-Authored-By` / "Generated with" lines); commits are authored
  under the user's own name.
- `FeedItemExtractor`'s item-boundary detection is NOT yet calibrated
  against real Instagram/YouTube view hierarchies (see the file's own
  doc comment). Don't assume it correctly isolates one item per post/reel
  until that calibration work has actually been done on a real device.
