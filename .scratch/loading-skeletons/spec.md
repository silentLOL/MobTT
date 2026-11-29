---
---

# Loading skeletons and no-connection snackbar

## Problem Statement

While a screen or a section loads, the app shows a small spinner in the middle of an empty area. The user sees no hint of what is coming, and the layout jumps when the data arrives. When there is no internet connection, a load simply fails into the same "Can't load" text as any other failure, so the user cannot tell that their connection is the problem and not the app or the server. Nothing in the app tells the user about a failure that happens while content is already on screen.

## Solution

Every initial load shows a skeleton: a grey placeholder shaped like the content that is coming, with a soft shimmer. Screens, independently loading sections, Home and the directory pickers all use skeletons instead of spinners. Pull-to-refresh and the retry action keep their native spinners, because the user started those.

When a load fails because the device has no internet connection, the app shows a snackbar: "No internet connection", with a Retry action. It appears whether the screen has content (a refresh or retry failed) or not (the initial load failed; the inline "Can't load" state stays and the snackbar joins it). Failures of any other kind, such as a timeout or a server error, keep today's inline behaviour and show no snackbar. The snackbar is a reusable design-system component and a single app-wide mechanism, so any future feature can show one with a single call. Android and iOS ship together.

## User Stories

1. As a fan, I want to see a placeholder shaped like the screen while it loads, so that I know what is coming and the layout does not jump.
2. As a fan, I want the Club screen to show a skeleton while it loads, so that I am not looking at an empty page.
3. As a fan, I want the League screen to show a skeleton for its hero card and standings, so that the page feels ready quickly.
4. As a fan, I want the Fixtures and Player ranking pages to show skeletons while they load, so that I see they are on their way.
5. As a fan, I want the Team screen to show a skeleton while it loads, so that I see its structure early.
6. As a fan, I want the Fixture screen to show a skeleton while it loads, so that I see where the result and lineups will appear.
7. As a fan, I want the Player screen to show a skeleton for the player header, so that the screen does not look broken while it loads.
8. As a fan, I want each Player section (Club, Teams, Rating history) to show its own skeleton, so that a slow section does not block the rest.
9. As a fan, I want the Players list to show a skeleton rows while it loads, so that I see that a list is coming.
10. As a fan, I want the League tab to show a skeleton while it loads, so that the screen is never blank.
11. As a fan, I want Home to show a skeleton while my cards load, so that I see where my Player and Team will appear.
12. As a fan, I want the Licenses list to show a skeleton, so that it behaves like the rest of the app.
13. As a fan, I want the directory pickers (Association, Club, Player) to show skeletons while their lists load, so that picking never starts with an empty sheet.
14. As a fan, I want the shimmer to stop when I have Reduce Motion on, so that the app does not animate against my setting.
15. As a screen reader user, I want each skeleton announced once as "Loading", so that I am not read a list of empty blocks.
16. As a screen reader user, I want the screen to announce its content when the skeleton is replaced, so that I know the load finished.
17. As a fan, I want pull-to-refresh to keep its native spinner, so that refreshing feels like the rest of my phone.
18. As a fan, I want a clear "No internet connection" message when my connection is the reason a load failed, so that I know what to fix.
19. As a fan, I want the message in a snackbar, so that it does not cover or replace content I can already see.
20. As a fan, I want a Retry action on the snackbar, so that I can try again as soon as my connection is back.
21. As a fan, I want Retry on the snackbar to do the same as the inline retry, so that the app behaves in one way.
22. As a fan, I want the content I already have to stay when a refresh fails for no connection, so that being offline does not blank my screen.
23. As a fan, I want the inline "Can't load" state to stay when the first load fails, so that I still have a retry on the page itself.
24. As a fan, I want only one snackbar at a time even if several sections fail together, so that I am not flooded with messages.
25. As a fan, I want no snackbar for a server error or a timeout, so that the app only says "no connection" when that is true.
26. As a fan, I want the snackbar to disappear by itself after a few seconds, so that I do not have to dismiss it.
27. As a fan, I want the snackbar to sit above the bottom navigation, so that I can still reach the tabs.
28. As a fan using TalkBack or VoiceOver, I want the snackbar announced when it appears, so that I know about the failure without looking.
29. As a fan, I want the snackbar to look the same on Android and iOS apart from native motion, so that the brand is consistent.
30. As a fan, I want the message and the action in my app language, so that I understand them.
31. As a developer, I want to show a snackbar with one call from a ViewModel, so that every future feature can reuse it.
32. As a developer, I want repeated identical messages deduplicated, so that a retry storm does not stack snackbars.
33. As a developer, I want the domain to tell "no connection" apart from other failures, so that the UI can choose between a snackbar and inline-only.
34. As a developer, I want a skeleton slot on the shared section views, so that every section gets a skeleton without its own spinner logic.
35. As a developer, I want a loading-state preview for each skeleton, so that the standards for previews hold.
36. As the product owner, I want a `no_connection_shown` analytics event with the screen, so that I can see how often users are offline and where.
37. As the product owner, I want being offline to stay out of the crash reports, so that real bugs are not buried.

## Implementation Decisions

- **No-connection signal (domain).** A new subtype of `DataUnavailable` marks a no-connection failure. The data sources (`:core:xttv`, `:core:ratings-central`) classify it from the Ktor failure (unresolved host, no route, connect or socket failure). A timeout or a 5xx stays a plain `DataUnavailable`. There is no platform connectivity monitor; classification comes from the failing request itself.
- **Stale cache.** `XttvApi` keeps serving a stale cache entry on failure. A no-connection failure while a stale entry is served still raises the snackbar signal even though the screen shows data.
- **iOS bridge.** `DataResult` gains a case for no connection, because Kotlin exceptions do not reach Swift as typed errors (SKIE). Every wrapper that can raise it is updated in `KoinHelper`.
- **Logging.** No-connection failures are logged below error level and produce no Crashlytics non-fatal.
- **Snackbar component.** `BatSnackbar` is new in the design system on both platforms: a message, an optional action and a variant (`Error`, `Info`), with identical token names. `BatToast` is a separate success component and stays unchanged. Android renders it through a Material snackbar host in the shell scaffold; iOS through a SwiftUI overlay modifier at the shell root. It sits above the bottom navigation, auto-dismisses (longer when there is an action) and announces to TalkBack and VoiceOver.
- **SnackbarController.** An app-scoped controller (a Koin `single` on Android, an injected `@Observable` on iOS) holds a message queue that the shell host renders. ViewModels call it directly. Identical consecutive messages are deduplicated; at most one snackbar shows per screen at a time. This extends the one-off-event rule in CLAUDE.md the way the existing result bus does, and is recorded in an ADR.
- **Rule for raising.** A no-connection failure raises the snackbar whether or not the screen has content. Other failures never do. When several sections of one screen fail together they produce one snackbar.
- **Retry.** The snackbar's Retry reuses the screen's existing retry (`RetryTrigger` on Android, the equivalent on iOS). Nothing reloads automatically when the connection returns.
- **Skeletons.** A shared shimmer plus primitives (line, block, circle) in the design system. Each screen and section supplies its own skeleton shaped like its loaded content. The shared section views (`SectionStateView`, `LazySectionView` and their iOS twins) take a skeleton slot in place of the spinner. Scope: Club, League (League tab and League detail pages), Team, Fixture, Player and its sections, Players list, Home, Licenses and the directory pickers. Settings has no loading state.
- **Motion and accessibility.** The shimmer is off under Reduce Motion (iOS) and a zero animator duration scale (Android), leaving a static placeholder. Each skeleton is one accessibility element announcing "Loading", with its blocks hidden. Previews cover every skeleton in its loading state.
- **Analytics.** One `no_connection_shown` event with a `screen` parameter, catalogued in `docs/ANALYTICS.md` before use and sent on both platforms.
- **Copy.** Two strings, the message "No internet connection" and the action "Retry" (reused if it already exists), added in every shipped language on both platforms through the existing localization setup.
- **ADR.** One ADR records the app-scoped `SnackbarController`, written with the snackbar ticket.

## Testing Decisions

- A good test checks external behaviour only: the UI state a ViewModel ends in and the message it sends, never how it gets there.
- **ViewModels (main seam), both platforms.** A fake loader fails with no connection; the test asserts the resulting state and that exactly one no-connection message reaches the controller. A plain `DataUnavailable` shows no snackbar. A failed retry with content keeps the content. Prior art: `LeagueDetailViewModelTest` and the iOS `*ViewModelTests`.
- **`XttvApi` and `:core:ratings-central`.** A Ktor mock engine raises connect and unresolved-host failures and the test asserts the no-connection result; a timeout or a 5xx gives the plain one; a stale cache entry is still served. This is the only place the Ktor exception mapping is tested. The iOS `DataResult` wrapper is covered through the iOS ViewModel tests.
- **`SnackbarController`.** A small unit test covers deduplication and queue order.
- Skeletons, `BatSnackbar` and the shell hosts have no automated tests: previews per the coding standards and a manual run on the Android and iOS apps.

## Out of Scope

- A connectivity monitor and automatic reload when the connection returns.
- Telling timeouts, server errors or parse errors apart in the UI.
- Replacing the native spinners of pull-to-refresh and the retry action.
- Changes to `BatToast`.
- Offline mode or caching beyond what `XttvApi` already does.
- Skeletons for Settings, which has no loading state.

## Further Notes

- The League screen files have uncommitted work from the League detail tabs change. The League tickets wait until that work is committed.
- `scripts/check-conventions.sh` fails on analytics events missing from `docs/ANALYTICS.md`, so the catalog row comes first.
