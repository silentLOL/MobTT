---
status: resolved
---

# Ask for an app review after the Rating history proves useful

## Problem Statement

We want more App Store and Play Store ratings, and we want to ask for them right after a good experience, not at launch and not after an error. The app has no review prompt and no memory of how a user has used it.

## Solution

The operating system's own review request (a **Review prompt**) is shown when a user leaves Player detail after having viewed a Rating history there, once they have done so often enough and are otherwise eligible. Neither platform tells us whether the user rated, so we count requests, not ratings.

## Implementation Decisions

- **View**: the Rating history section reaches its loaded state with data during a visit to Player detail. Counted once per visit, for any Player. Unavailable or empty states and rotations do not count.
- **Threshold**: 5 views in total, spread over at least 2 distinct local calendar days since the last request.
- **Fire point**: leaving Player detail after a visit that counted a view, never while the screen is open. The platform waits about 1 second so the prompt appears on the list, and cancels if the app goes to the background.
- **Gates, checked only at fire time**: at least 3 cold-start launches and 3 days since first launch; no request in the last 90 days; no second request in the same app version; the Rating history or Player detail was not Unavailable at any point in the visit; `AppConfig.reviewPromptEnabled` is on.
- **Counting**: views and launches count from the first launch, the eligibility floor never pauses them, and counters survive app updates. Only the per-version cap looks at the version.
- **After a request**: recorded at once, the view counter and day count reset and the 90-day clock starts. A request the OS silently ignores still counts.
- **Environment**: `reviewPromptEnabled` is derived from the environment like `fixtureSharingEnabled`: on for `beta` and `prod`, off for `deb` and `dev`. Thresholds are hardcoded constants.
- **Consent**: counting and deciding never leave the device and ignore Usage Consent. Only the `review_prompt_requested` analytics event follows it.
- **Architecture**: a new `:domain:review-prompt` module holds the policy, a DataStore repository on `:core:preferences` and an injected clock. A Koin singleton exposes the request as a `Flow<Unit>`; the native shell (Android Activity, iOS root view) collects it and launches the platform API. ViewModels never hold a `Context`.
- **No pre-prompt** ("Enjoying MobTT?") and no debug UI. A new ADR records the decision.

## Testing Decisions

Unit tests in `:domain:review-prompt` with a fake clock and fake store cover every gate and the reset. Each platform ticket adds a ViewModel test and a manual check (`FakeReviewManager` on Android, a debug build on iOS). Ship to `beta` first and check that `review_prompt_requested` fires at a sensible rate before `prod`.

## Out of Scope

A Settings > About "Rate the app" row that deep-links to the store page. It has no gates and shares no logic with this feature.
