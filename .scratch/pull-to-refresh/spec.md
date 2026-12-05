---
---

# Pull to refresh

## Problem Statement

The app caches what it reads from XTTV: Clubs and Teams for about an hour, Fixtures and standings for about five minutes. A fan who knows a result was just posted, or who is standing at the table waiting for a Fixture to start, has no way to ask the app for newer data. The only ways out are to wait for the cache to expire or to leave the screen and come back, and neither guarantees fresher data, because a read inside the cache window returns the same entry. The only manual action today is Retry, and it exists only after a load has failed.

## Solution

On every screen that shows XTTV data, the fan can pull the content down from the top with the standard gesture of their platform. The screen keeps showing what it has, the native spinner shows that a **Refresh** is running, and when fresh data arrives it replaces the old content in place. A Refresh always asks XTTV, ignoring both the cache and the short pause the app takes after a failed request, but only for the data that screen shows.

If a Refresh fails, the old content stays on screen and the spinner ends. When the cause is no internet connection the app shows the existing "No internet connection" snackbar, and for any other cause a new "Couldn't refresh" snackbar. Nothing else about loading changes: first loads still show skeletons, a failed first load still shows the full-screen error with its Retry button, and passive reads still quietly serve stale data when XTTV is unreachable. Android and iOS ship together, one screen at a time.

## User Stories

1. As a fan, I want to pull a screen down to refresh it, so that I can get the latest data without leaving and reopening the screen.
2. As a fan, I want the pull to use my platform's own gesture and spinner, so that it feels like every other app on my phone.
3. As a fan, I want the content to stay on screen while a Refresh runs, so that the screen never flashes back to placeholders.
4. As a fan, I want fresh data to replace the old content in place when it arrives, so that I see the update without losing my place.
5. As a fan, I want a Refresh to fetch from XTTV even when the data was read a minute ago, so that pulling really gets newer data.
6. As a fan, I want a Refresh to work even right after a failed request, so that I am not told to wait when I deliberately ask again.
7. As a fan, I want a Refresh to touch only the data on the screen I am looking at, so that it is fast and does not load things I did not ask for.
8. As a fan on the League screen, I want a pull to refresh the hero card and the League table, so that the standings are current.
9. As a fan on the League screen, I want a pull to also refresh the Fixtures page if I have already opened it, so that a result just posted shows up.
10. As a fan on the League screen, I want a pull to also refresh the Player ranking if I have already opened it, so that the ranking matches the table.
11. As a fan on the League screen, I want tabs I never opened to stay unloaded during a pull, so that a Refresh does not spend data on pages I never looked at.
12. As a fan on the Club screen, I want to pull to refresh the Club and its Teams, so that a new Team or changed details appear.
13. As a fan on the Team screen, I want to pull to refresh the Team's standing and lineup, so that I see the latest position and Players.
14. As a fan on the Player screen, I want to pull to refresh the Player and the sections I have loaded, so that rating changes and Team changes show up.
15. As a fan on the Fixture screen, I want to pull to refresh the Fixture, so that I see a result or lineup the moment XTTV posts it.
16. As a fan on Home, I want to pull to refresh my cards, so that my next Fixture and my Team's standing are current when I open the app.
17. As a fan on the Players screen, I want to pull to refresh the list, so that a newly registered Player appears.
18. As a fan on the League tab, I want to pull to refresh the list of Leagues, so that new Leagues show up.
19. As a fan with a short screen of content, I want to pull even when everything fits without scrolling, so that the gesture does not silently do nothing.
20. As a fan, I want the spinner to end as soon as the data arrives or the request fails, so that I know the Refresh is over.
21. As a fan who pulls while offline, I want to be told "No internet connection", so that I know why nothing changed.
22. As a fan who pulls while XTTV has a problem, I want to be told "Couldn't refresh", so that I know the app tried and failed, and that the data on screen is still the old data.
23. As a fan whose Refresh failed, I want the old content to stay exactly as it was, so that a failed pull never costs me information I already had.
24. As a fan whose Refresh failed, I want to be able to pull again straight away, so that I can try again once my connection is back.
25. As a fan, I want the two failure messages to be distinct from each other, so that I can tell a connection problem from a server problem.
26. As a fan, I want the snackbar to appear above the bottom navigation like every other snackbar, so that it is not hidden.
27. As a fan, I want the snackbar text in my own language, so that I understand it in any of the seven supported languages.
28. As a fan who pulls twice in a row, I want the second pull ignored while the first is running, so that I do not trigger duplicate requests.
29. As a fan, I want the full-screen error to keep its Retry button, so that recovering from a failed first load works as before.
30. As a fan, I want a pull during the first load to do nothing, so that it does not fight with the skeleton that is already loading.
31. As a fan who never pulls, I want everything to behave as it does today, so that the feature costs me nothing.
32. As a fan who opens a screen offline with cached data, I want to keep seeing the cached data with the existing "No internet connection" message, so that passive behaviour is unchanged.
33. As a fan using TalkBack, I want the pull-to-refresh to work through TalkBack's own gesture, so that I can refresh without sight.
34. As a fan using VoiceOver, I want the pull-to-refresh to work through VoiceOver's own gesture, so that I can refresh without sight.
35. As a fan who rotates the device or changes appearance during a Refresh, I want the Refresh to finish normally, so that nothing is lost or stuck.
36. As a fan on Android and a fan on iOS, I want the same Refresh behaviour, so that the app feels the same on both.
37. As a developer, I want an explicit, default-off way to ask for a forced read through the use cases, so that existing callers keep their behaviour and a Refresh is visible at every call site.
38. As a developer, I want a forced read that fails to throw instead of serving stale data, so that the screen can tell the user the Refresh failed.
39. As a developer, I want a failed forced read to leave the cached entry and its freshness untouched, so that a failed pull does not delay the next passive read or make stale data look fresh.
40. As a maintainer, I want to see how often fans pull and how often it fails, so that I can judge whether the cache lifetimes are right.
41. As a maintainer, I want pulls and their failures logged without URLs or query strings, so that logs never carry credentials.
42. As a maintainer, I want the decision and the vocabulary written down, so that Refresh and Retry are not confused later.

## Implementation Decisions

- **Vocabulary.** A **Refresh** is a user-requested re-read of a screen's data that skips the cache. **Retry** stays the name of the button on a failed first load. Avoid "reload", "sync" and "reset" in code and copy. This becomes a glossary entry.
- **Gesture.** Each platform uses its standard pull-down-from-top gesture and spinner. There is nothing custom and no gesture at the bottom of a list.
- **Scope of screens.** Every scrollable screen that shows XTTV-backed data: Home, Club, Team, Player, League, Fixture, Players and the League tab. Settings and other static screens are out.
- **States.** Only the content state of a screen responds. The content area must be pullable even when it is shorter than the screen. The loading state ignores a pull, and the full-screen error keeps its Retry button and does not accept a pull.
- **No skeleton on Refresh.** A Refresh does not go through the loading state. Each screen's state carries an "is refreshing" flag that drives the native spinner, and the previous content stays until the new content replaces it. The Retry path keeps restarting through the loading state.
- **Multi-section screens.** A Refresh covers the screen's primary data plus every lazily loaded section that has already been loaded. Sections never opened stay unloaded. This applies to the League screen (hero card, table, Fixtures page, Player ranking; the hero shows only the League name, which comes from the cached League directory and is not forced, see ADR-0016) and to the other multi-section screens by the same rule.
- **Forced read through the layers.** The use cases, repository methods and the XTTV access layer gain a default-off "force refresh" parameter. Existing callers do not change. The URL knowledge stays in the XTTV data module and no screen learns which addresses it reads.
- **Cache semantics of a forced read.** A forced read skips the freshness check and also the post-failure pause, and fetches from XTTV. It still shares an identical request that is already in flight. On success it stores the new entry with the normal lifetime. It applies to the data that screen reads and leaves every other cache entry alone.
- **Failure semantics of a forced read.** A forced read that fails throws the same domain errors a first load throws: "no connection" when the device is offline and "data unavailable" otherwise. It never serves the stale entry, and it leaves the stale entry and its freshness untouched, with no backoff applied. Passive reads keep today's behaviour of serving the stale entry.
- **Failure feedback.** The screen keeps the current content and ends the spinner on failure. A "no connection" error shows the existing "No internet connection" snackbar, raised from the thrown error and not from the stale-served report, so it is never shown twice. Any other error shows a new "Couldn't refresh" snackbar. Both go through the existing app-scoped snackbar controller. Only a user's pull raises the new snackbar; passive refreshes stay silent as today.
- **Copy and localization.** One new string, "Couldn't refresh", added in all seven languages on Android and in the iOS string catalog.
- **No throttle.** There is no cooldown or minimum spinner time. The native gestures block a new pull while one is running, and in-flight sharing in the XTTV access layer dedupes identical concurrent requests. The spinner ends when the data lands or the fetch fails.
- **Presentation.** The ViewModels stay native and separate on each platform. A single pull action goes through the existing action handler on Android and the equivalent async entry point on iOS, which must return when the Refresh finishes so the native spinner ends at the right moment.
- **Analytics and logging.** One new event, "pull to refresh", with the screen and a result of success or failure and no user data. Its row goes into the analytics catalog before the code. The data layer and the ViewModels log each pull and each failure with the project logger, without addresses or query strings.
- **Accessibility.** The platform's own handling of the pull gesture is the accessible path on both platforms. There is no extra visible button, and a gap found in the manual check on either screen reader is handled then.
- **Documentation.** A new ADR records the forced-refresh decisions: the explicit parameter over cache invalidation, the throw-instead-of-stale rule for forced reads, and the screen-level refreshing flag. The glossary gains the Refresh entry. The loading-skeletons spec already refers to pull-to-refresh spinners that do not exist yet; this work makes that statement true.
- **Delivery.** A first tracer slice proves the whole pattern: the data layer with its tests, the new snackbar string, the analytics event, the League screen on both platforms, the ADR and the glossary entry. After it come one mechanical ticket per remaining screen: Club, Team, Player, Fixture, Home, and Players with the League tab.

## Testing Decisions

- A good test checks external behaviour only: what a caller gets back, what state the screen shows, what snackbar is raised. It does not assert which internal functions were called or how the cache is stored.
- **Seam 1, the XTTV access layer in the shared test source set.** Using the existing mock-engine setup, cover: a forced read skips a fresh entry and fetches; a forced read that fails with no connection throws the "no connection" error; one that fails for another reason throws "data unavailable"; after a failed forced read the stale entry is unchanged and a passive read behaves as if the forced read never happened; the post-failure pause does not block a forced read; a successful forced read replaces the entry; concurrent identical requests are still shared; passive reads behave exactly as before. Prior art is the existing XTTV access-layer and repository tests for failed refreshes and offline reports.
- **Seam 2, each platform's ViewModel with fake use cases.** Cover on both platforms: a pull on content keeps the content and raises then clears the refreshing flag; fresh data replaces the old data; a no-connection failure shows the offline snackbar once; another failure shows "Couldn't refresh"; content is unchanged after a failure; a pull ignores loading and error states; on the League screen only loaded sections refresh and unopened tabs stay unloaded; a second pull while one runs is ignored; the analytics event is tracked with the right result. Prior art is the existing League-detail ViewModel tests on Android and the existing League-detail ViewModel tests on iOS.
- No UI gesture tests. Gesture feel and the TalkBack and VoiceOver check are manual, run on the emulator and the simulator through the run-mobtt workflow.
- The check that must stay green before commit is the project's full check, plus the iOS build because `iosApp` and the shared framework are touched.

## Out of Scope

- Any gesture other than the standard pull from the top, including swipe-up at the bottom of a list.
- A visible refresh button, a toolbar action, or any non-gesture way to refresh.
- Automatic or periodic refresh, background refresh, and pull-based changes to the cache lifetimes.
- Refreshing screens that show no XTTV data, such as Settings.
- Making the full-screen error accept a pull. Retry stays its recovery.
- A cooldown, a rate limit or a minimum spinner time.
- Changing how passive reads serve stale data or how the "No internet connection" message works for them.
- Other data sources such as the ratings history, unless one of them turns out to share the screens above. That is decided in that screen's ticket.

## Further Notes

- Today no screen implements pull-to-refresh on either platform, although the loading-skeletons spec assumes it exists. Existing screens load through a Retry trigger that restarts a flow through the loading state, and lazily loaded sections load only when their tab is selected. The Refresh path has to sit beside that and not reuse the restart.
- The existing app-wide offline report is raised when a passive read serves a stale entry. Because a forced read throws instead, the pull's offline snackbar comes from the error and the two must not both fire for the same pull.
- Open assumption: no minimum spinner duration. If the spinner flickers on fast responses, a short minimum is a later tweak, not part of this spec.
