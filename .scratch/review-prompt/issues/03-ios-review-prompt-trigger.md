---
status: resolved
blocked_by: [1]
---

# 03: iOS: ask for a review after the Rating history is viewed

**What to build:** on iOS, a Player who opens Rating histories often enough is asked for a review through `requestReview` when they leave Player detail. See the spec's Implementation Decisions.

**Blocked by:** 01 (Review prompt policy and flag)

- [x] The app counts a launch on cold start
- [x] The Player detail Swift ViewModel starts a visit, reports the Rating history reaching Loaded and any Unavailable state, and reports leaving; it logs `review_prompt_requested` when the policy requests
- [x] The root view collects the request flow through SKIE, waits about 1 second, and calls `requestReview`; going to the background in that second cancels it
- [x] Swift test: a counted view and a clean leave request; an Unavailable visit does not
- [x] Checked in a debug build with the flag on
- [x] The iOS build passes (`xcodebuild`, per `docs/DEVELOPMENT.md`)

## Comments

- 2026-11-29: The Player detail ViewModel owns one visit (a `ReviewVisit`, wrapping the shared `RatingHistoryVisit`), counts the Rating history view once it has loaded with at least one Rating update, reports Unavailable, and ends the visit in `deinit`: `PlayerDetailRoute` keeps it in `@State` in the navigation stack, so a push or a rotation keeps it and a pop releases it. `deinit` cannot await, so it starts a task that copies what it needs and waits for the view to be counted; `review_prompt_requested` is logged from there (an exception to the `onAction` rule, in the ADR-0013 iOS addendum).
- 2026-11-29: `iOSApp` counts a launch per process start and puts `asksForReviews()` on the root. It collects the shared request flow in a task keyed on the scene phase, waits 1 second and calls `requestReview`. Leaving the foreground cancels the wait; the `inactive` moments do too, which drops a request that was already counted.
- 2026-11-29: The review of this ticket found that an empty Rating history counted as a view on both platforms. Both now count nothing for it, each with a test (Android in ticket 02's ViewModel test file).
- 2026-11-29: Checked: 225 iOS tests pass, including 12 new ones; a mutation check showed each change to the visit wiring and the 1-second wait is caught; `./gradlew check` and `./scripts/ios-build.sh` pass. Commit 8a82b96 holds most of this work: another session working in the same checkout committed it before this ticket was finished, so the review fixes and this Resolve come in a second commit.
- 2026-11-29: Question for a human: the on-device check is not done. The system decides whether the review shows, and `AppConfig.reviewPromptEnabled` is off in `Debug`/`Dev`, and iOS cannot be tapped from here. Please run a build with the flag forced on and the thresholds in `ReviewPolicy` (`ReviewPromptPolicy.kt`) lowered to 1, open a Player with a Rating history, go back, and see whether the system review appears about 1 second later (it shows in debug builds; it never shows in TestFlight). Then tick the last box and set this ticket to `resolved`, or tell me to.
- 2026-11-29: Hand back: the owner ran the on-device check on iOS with a flag-on build and reported that it works. Recorded on their word; the agent never saw the prompt. The temporary flag-on build was thrown away, and the emulator's `.deb` app was reinstalled from `develop`.
