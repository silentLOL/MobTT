---
status: resolved
blocked_by: [1]
---

# 02: Android: ask for a review after the Rating history is viewed

**What to build:** on Android, a Player who opens Rating histories often enough is asked for a review through the Play In-App Review when they leave Player detail. See the spec's Implementation Decisions.

**Blocked by:** 01 (Review prompt policy and flag)

- [x] The app counts a launch on cold start
- [x] The Player detail ViewModel starts a visit, reports the Rating history reaching Loaded and any Unavailable state, and reports leaving; it logs `review_prompt_requested` when the policy requests
- [x] The main Activity collects the request flow, waits about 1 second, and launches the Play In-App Review; going to the background in that second cancels it
- [x] No `Context` reaches a ViewModel; the platform call is a private `Context` extension in the shell
- [x] ViewModel test: a counted view and a clean leave request; an Unavailable visit does not
- [x] Checked with `FakeReviewManager` on a build with the flag on
- [x] `./gradlew check` passes

## Comments

- 2026-11-29: The Player detail ViewModel starts a visit when it is created, counts the view when the Rating history section is loaded, reports Unavailable, and finishes the visit in `onCleared` (a pop; not a rotation or a push). `viewModelScope` is cancelled by then, so counting and leaving run on an app-wide scope bound in the players Koin module, and leaving waits for the view to be counted. `review_prompt_requested` is logged from there, which departs from the "events fire from `onAction`" rule; ADR-0013 has an addendum.
- 2026-11-29: `MainActivity` collects the request flow only while the app is started, waits 1 second, then asks the Play In-App Review. Sending the app to the background in that second cancels it. A request made while the app is stopped is lost, and the counters were already reset, so the 90-day clock has started (ADR-0013 addendum).
- 2026-11-29: The Play In-App Review library is under Google's Play Core SDK terms (`PCSDKToS`), not an open source license. It was added to the allow-list in `androidApp/build.gradle.kts` after the owner said yes; `docs/LICENSES.md` lists it. The iOS licenses list is unchanged.
- 2026-11-29: The domain seam went public (`ReviewPromptStore`, `ReviewPromptState`, constructors of `RatingHistoryVisits`, `RecordLaunchUseCase`, `ReviewPromptRequests`) so this module's tests can use an in-memory store, and `RatingHistoryVisit` got a lock because it is now called from a background scope.
- 2026-11-29: Checked: 7 new ViewModel tests (one more than the first plan) plus the 32 existing ones pass, a mutation check showed each change to the visit wiring is caught, `./gradlew check` and `./scripts/ios-build.sh` pass.
- 2026-11-29: Question for a human: the on-device check is not done. The Android emulator's picker could not reach a Player with a Rating history in `deb` (XTTV returns no Players for the clubs tried), so nothing confirmed that the real Play review is asked after the delay. Please run a `deb` build with `AppConfig.reviewPromptEnabled` forced on and the thresholds in `ReviewPromptPolicy.kt` lowered to 1 (and `FakeReviewManager` from `com.google.android.play:review-testing` swapped in if the Play Store is not signed in), open a Player with a Rating history, go back, and see whether the review appears about 1 second later. Then tick the last box and set this ticket to `resolved`, or tell me to.
- 2026-11-29: Hand back: the owner ran the on-device check on Android with a flag-on build and reported that it works. Recorded on their word; the agent never saw the prompt. The temporary flag-on build was thrown away, and the emulator's `.deb` app was reinstalled from `develop`.
