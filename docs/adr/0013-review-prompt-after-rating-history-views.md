# ADR-0013: Ask for an app review after a Player has viewed the Rating history often enough

**Status:** Accepted
**Date:** 2026-11-29
**Deciders:** Stefan Irndorfer

## Context
We want more App Store and Play Store ratings, and we want to ask right after a good experience, not at launch and not after an error. Both platforms ship their own review request (`SKStoreReviewController` on iOS, the Play In-App Review API on Android).

Forces:
- Neither API says whether the prompt was shown or whether the user rated. Both apply their own quota and may show nothing, so the app can only count requests.
- Apple and Google both discourage gating the store prompt on a user's mood, so we may time it but not steer unhappy users away from it.
- The two apps must behave the same way, so the rule belongs in the shared domain (ADR-0002), while ViewModels and the platform call stay native.
- No part of the app measures a "positive" moment today. The Rating history on Player detail (ADR-0010) is the clearest sign a user finds the app useful: they came back for it.
- Nothing in the app tracks launches, sessions or first launch yet. The glossary defines no session.

## Decision
We will ask for a review when a Player leaves Player detail after viewing a Rating history often enough, and only once they are established and have not been asked recently. A shared `:domain:review-prompt` module decides, keeps its counters in DataStore, and publishes the request on a `Flow<Unit>` that each platform's shell collects before it calls the system API; it is enabled for `beta` and `prod` through `AppConfig.reviewPromptEnabled`.

The gates are:
- At least 5 views of a Rating history, spread over at least 2 local calendar days since the last request.
- At least 3 launches, and at least 3 days since the first launch.
- No request in the last 90 days, and none in the same app version.
- No visit in which the Rating history or Player detail was Unavailable.

## Options Considered

### Option A: Shared policy, native triggers and platform call — chosen
| Dimension        | Assessment |
|------------------|------------|
| Complexity       | Medium: one new domain module, two thin native collectors |
| Cost             | A few counters in DataStore |
| Scalability      | Thresholds change in one place |
| Team familiarity | High: same shape as the Usage Consent and Favorites persistence (ADR-0004) |

**Pros:** both apps ask by the same rule; the policy is unit-tested without a device; no `Context` or scene reaches a ViewModel.
**Cons:** a small new module; thresholds are constants, so tuning needs a release.

### Option B: Each platform implements its own rule
| Dimension        | Assessment |
|------------------|------------|
| Complexity       | Low per platform, twice |
| Cost             | Two policies to keep equal |
| Scalability      | Poor: they drift |
| Team familiarity | High |

**Pros:** no shared module.
**Cons:** the rule is business logic and would be written, tested and tuned twice.

### Option C: An "Enjoying MobTT?" step before the system prompt
**Pros:** sends fewer unhappy users to the store.
**Cons:** both stores' guidelines frown on steering who can rate, and it adds a screen. Not chosen for v1.

### Option D: Firebase Remote Config for the thresholds
**Pros:** tunable without a release.
**Cons:** Remote Config is not a dependency, and flags here are `AppConfig` booleans (ADR-0006, ADR-0010). Revisit if the numbers need tuning often.

## Trade-off Analysis
The system prompt is rationed by the OS, so it should be spent on users who have shown they find the app useful, and counting from the first launch costs almost nothing. A shared policy beats two native copies because the rule is the part most likely to change. Counting and deciding stay on the device and ignore Usage Consent, since nothing is sent; only the `review_prompt_requested` event follows consent. A request is recorded the moment it is made, because the OS never reports back, so a request the system silently drops still starts the 90-day clock. Both stores' quotas remain a backstop; we do not model them.

## Consequences
- Easier: the same rule on both platforms, tested in the domain, with the rate of requests visible in `review_prompt_requested`.
- Harder: a user whose Rating dropped can still be asked, since the trigger does not look at sentiment. The Unavailable gate and the 90-day cap limit that, but do not remove it.
- Revisit: add a pre-prompt if the store ratings that follow are low, or Remote Config thresholds if we tune them more than once or twice. Ship to `beta` first and check that the rate of `review_prompt_requested` is sensible before `prod`.
- A Settings > About "Rate the app" row that links to the store page is not part of this decision.

## Addendum: the Android trigger (2026-11-29)
- **Leaving is a ViewModel being cleared.** Player detail's ViewModel counts a Rating history view when the section loads and finishes the visit in `onCleared`, because a pop is the one moment that is neither a rotation nor a push to another screen. `viewModelScope` is cancelled by then, so counting and leaving run on an app-wide scope (`named("playerDetailVisitScope")` in the players Koin module); leaving first waits for the view to be counted.
- **The analytics event follows that moment.** `review_prompt_requested` is logged from `onCleared`, not from `onAction`, which is an exception to the rule in `docs/ANALYTICS.md` that events fire from `onAction`. It runs on the app scope, so it can be lost if the process dies right then; the count of requests is a rate to watch in `beta`, not a ledger.
- **A request can be lost.** The shell collects requests only while the app is started and waits 1 second before it asks the system, so backing out of the app or sending it to the background in that second drops the request. The counters were already reset, so the 90-day clock has started. That is the price of never showing a prompt on top of a transition; the same holds for a request the system ignores.
- **Launches are counted per process start,** including starts the user did not make (a broadcast or background work). Close enough for a floor of 3.
- **Play SDK terms.** Android uses the Play In-App Review library (`review-ktx`), whose license is Google's Play Core SDK terms of service (`PCSDKToS`), not an open source license. It was added to the license allow-list with the owner's approval, see `docs/LICENSES.md`.

## Addendum: the iOS trigger (2026-11-29)
- **Leaving is the ViewModel being released.** `PlayerDetailRoute` keeps the ViewModel in `@State` inside the navigation stack, so pushing a Club or Team on top, or rotating, keeps it, and popping releases it. Its `deinit` finishes the visit and logs `review_prompt_requested`, the iOS counterpart of Android's `onCleared`, and an exception to the same `docs/ANALYTICS.md` rule. `deinit` cannot await, so it starts a task that copies what it needs (not `self`) and waits for the view to be counted first. Each time the route struct is re-initialised it builds a ViewModel that `@State` then discards; its visit never counted a view, so it asks nothing.
- **The request is collected while the app is active.** A view modifier on the root, `asksForReviews()`, collects the request flow in a task keyed on the scene phase and waits 1 second before it calls `requestReview`. Leaving the foreground cancels the wait, and so do the `inactive` moments (a banner, Control Center, the app switcher). A dropped request still counts, as on Android.
- **An empty history is not a view.** A Rating history with no Rating update shows an empty chart; on both platforms it counts nothing.
- **Launches** are counted once per process start, in `iOSApp.init`.
- **Not verified on a device:** the system decides whether the review is shown, and it appears only in a debug build with the flag on, so the real prompt was not seen.

