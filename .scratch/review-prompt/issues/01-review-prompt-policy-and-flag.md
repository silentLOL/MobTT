---
status: resolved
blocked_by: []
---

# 01: Review prompt policy and flag, verified by unit tests

**What to build:** the shared brain of the Review prompt, with no UI. A new `:domain:review-prompt` module decides, from stored counters, whether a Review prompt is due, and publishes a "request the review now" signal that each platform shell can collect. See the spec's Implementation Decisions for every threshold and gate.

**Blocked by:** None (can start immediately)

- [x] The module records launches and Rating history views (once per visit, with distinct local days) in DataStore through `:core:preferences`; counters survive restarts
- [x] A visit object (handed out per Player detail visit) tracks "viewed" and "was Unavailable" for one Player detail visit; leaving it asks the policy only when a view was counted and no Unavailable state occurred
- [x] The policy gates on 5 views over 2 days, 3 launches, 3 days since first launch, 90 days since the last request, one request per app version, and `reviewPromptEnabled`; all are named constants
- [x] A due request is recorded at once, resets the view counter and day count, and is published on a singleton `Flow<Unit>`
- [x] The clock is injected; a "distinct day" is a local calendar date
- [x] `AppConfig.reviewPromptEnabled` is on for `beta` and `prod`, off for `deb` and `dev`, and bound for the domain in `:core:di`
- [x] `review_prompt_requested` has its catalog row in `docs/ANALYTICS.md` (no parameters; add it before any code that names it)
- [x] `GLOSSARY.md` defines **Review prompt**, with _Avoid_ terms, and keeps it apart from Rating
- [x] A new ADR records the decision and the alternatives (no pre-prompt, hardcoded thresholds, OS quota as the only backstop)
- [x] Unit tests cover every gate, the reset after a request, the per-version cap, the Unavailable visit, and a disabled flag
- [x] `./gradlew check` passes

## Comments

- 2026-11-29: `:domain:review-prompt` holds `RecordLaunchUseCase`, `RatingHistoryVisits` (hands out one `RatingHistoryVisit` per Player detail visit) and `ReviewPromptRequests`. `RatingHistoryVisit.onLeave()` returns whether it asked, so the platform ViewModels can log `review_prompt_requested` (ADR-0009 fires events from ViewModels only). Tickets 02 and 03 call these. Not a "UseCase" by name because it is a factory, and CLAUDE.md §2 wants use cases to be `suspend` or `Flow`.
- 2026-11-29: `AppConfig.reviewPromptEnabled` is derived from the environment like `fixtureSharingEnabled`, so no Android flavor or iOS `.xcconfig` wiring was needed. `:core:di` binds `ReviewPromptSettings(enabled, appVersion)` from it.
- 2026-11-29: `:shared-umbrella` now exports `:domain:review-prompt` so ticket 03 can reach it from Swift.
- 2026-11-29: Tests: 10 policy tests and 3 DataStore tests, green on the Android host and the iOS simulator. A mutation check (one change per gate, constant and reset) showed which tests could not fail; those were rewritten until every mutant was caught.
- 2026-11-29: The `review_prompt_requested` row in `docs/ANALYTICS.md` was written first but landed in commit 321f856, which another session made from the same checkout and which staged the whole file.
- 2026-11-29: Checked: `./gradlew check` passes, `./scripts/ios-build.sh` succeeds, and the Android app and the iOS framework build.
