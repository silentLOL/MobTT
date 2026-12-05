---
---

# Next Fixture on every Home card

## Problem Statement

A fan opens Home to see what is coming up. Home shows the hero card (My Player or My Club) and the Favorites (Players, Clubs and Teams), but none of them says when the next game is. To find out the fan has to open each Team or Club in turn. The Club and Team screens already show a **Next Fixture**, and the app already knows how to compute it, so the answer is one tap deeper than it needs to be.

The Club and Team screens also disagree with the glossary about what "upcoming" means: they drop a Fixture whose start has passed but whose result is not posted yet, so a match that is being played right now, or whose result XTTV has not entered, shows as a free week.

## Solution

Every card on Home carries one compact **Next Fixture** line: the opponent, whether the Fixture is at home or away, and the date and time.

- A **Team** card shows that Team's own Next Fixture, or the existing free-week wording when it has none.
- A **Club** card shows the earliest Next Fixture across all of the Club's Teams, labelled with the name of the Team that plays it.
- A **Player** card shows the Next Fixture of the Player's Club until lineups exist (XTTV links Players to Clubs, not Teams), and the line says which Club it is.
- The hero card carries the same line, in a light-on-dark variant.

The line is its own tap target and opens the Fixture screen; the rest of the card still opens the Player, Club or Team. Cards appear at once; each Fixture line shows a skeleton while it loads and disappears quietly if its load fails. The existing pull to refresh also reads the Fixtures again from XTTV, all or nothing: if any read fails, the old cards and old lines stay and the existing snackbar says so. Android and iOS ship together.

"Upcoming" follows the glossary everywhere: the Next Fixture is the earliest Fixture without a result, even when its start has passed. That fixes the Club and Team screens too.

## User Stories

1. As a fan, I want to see the next game of my hero card on Home, so that I know what is coming without opening anything.
2. As a fan with a Team Favorite, I want its next opponent, home or away, date and time on the card, so that I can plan around it.
3. As a fan with a Team Favorite that has no Fixture left, I want the free-week wording, so that I know nothing is scheduled rather than that something failed.
4. As a fan with a Club Favorite, I want the earliest Fixture across all of its Teams, so that I see when the Club plays next.
5. As a fan with a Club Favorite, I want the line to name the Team that plays, so that I know which Team the date belongs to.
6. As a fan with a Club whose Teams all have a free week, I want the free-week wording, so that I am not shown a stale date.
7. As a fan with a Player Favorite, I want the Player's Club's next Fixture, so that I see when their Club plays.
8. As a fan with a Player Favorite, I want the line to say which Club it is, so that I do not mistake it for the Player's own Team.
9. As a fan whose hero is My Player, I want the same line on the hero card, so that the most prominent card is also the most useful.
10. As a fan whose hero is My Club, I want the same line on the hero card.
11. As a fan, I want the hero card's line to be readable on its dark background, so that contrast never hides the date.
12. As a fan, I want to tap the Fixture line to open that Fixture, so that I reach the lineup, the venue and the result in one tap.
13. As a fan, I want a tap on the rest of the card to still open the Player, Club or Team, so that nothing I already rely on changes.
14. As a fan, I want the Fixture line to be a separate target from the card, so that I never open the wrong screen by accident.
15. As a fan, I want the cards to appear immediately, so that a slow Fixture read never delays Home.
16. As a fan, I want a skeleton where the Fixture line will be, so that I can tell the line is on its way.
17. As a fan, I want a line whose load failed to disappear without any message, so that one unreachable Team does not nag me.
18. As a fan, I want the other cards' lines to keep showing when one line fails, so that one failure does not hide the rest.
19. As a fan, I want a Fixture whose start has passed but has no result to still show as the next one, so that a match in progress or awaiting its result does not look like a free week.
20. As a fan, I want the Club and Team screens to agree with Home about the Next Fixture, so that the same Team never shows two different answers.
21. As a fan, I want to pull Home down to refresh, so that the lines are current when I open the app.
22. As a fan, I want a Refresh to read the Fixtures from XTTV again, so that a rescheduled Fixture shows its new date.
23. As a fan, I want a failed Refresh to keep the old cards and old lines, so that I never lose what I already had.
24. As a fan, I want a failed Refresh to show the existing "No internet connection" or "Couldn't refresh" snackbar, so that I know why nothing changed.
25. As a fan, I want a Refresh that fails for one Team to fail as a whole, so that I never see a mix of fresh and stale lines without being told.
26. As a fan whose hero and a Favorite name the same Club or Player, I want it listed once, so that Home stays uncluttered.
27. As a fan who changes the hero or adds a Favorite, I want the new card to load its own line, so that nothing needs a manual refresh.
28. As a fan who removes a Favorite, I want its line gone with it.
29. As a fan using a screen reader, I want the line read as one control that says it is the Next Fixture, who plays whom, when, and that it opens the Fixture, so that I understand it without sight.
30. As a fan using a screen reader, I want the card and the line to be two separate controls, so that I can choose either.
31. As a fan with the largest font size, I want the line to wrap instead of truncating or overlapping, so that it stays readable at 200%.
32. As a fan, I want each target to be at least 48dp on Android and 44pt on iOS, so that I can hit it reliably.
33. As a fan who reads German or any other shipped language, I want the line's labels in my language.
34. As a fan on Android and a fan on iOS, I want the same lines, labels and behaviour, so that the apps feel the same.
35. As a maintainer, I want one shared use case that resolves a Next Fixture for a Player, Club or Team, so that both platforms and the Refresh agree on the rules.
36. As a maintainer, I want the old, unused upcoming-Fixtures use case removed, so that two answers to the same question do not live side by side.
37. As a maintainer, I want to see how often fans open a Fixture from Home, so that I can judge whether the line is used.
38. As a maintainer, I want a failed line load logged without URLs, so that support is not blind to quiet failures.

## Implementation Decisions

- **Rule of "upcoming".** The Next Fixture of a Team is its earliest Fixture without a result, whatever its start time. This replaces the current rule (start at or after now, and scheduled) in the one place that computes it, so the Team screen, the Club screen and Home cannot diverge. It no longer needs the current time, so the clock the Team and Club use cases carry for it goes away.
- **One shared use case in the user domain** resolves a Next Fixture for one Home card, identified by the Favorite that names it (My Player is a Player card, My Club a Club card, so the hero needs no key of its own). It takes a `forceRefresh` flag, default off.
  - Team: the Team's own Fixtures, through the shared rule.
  - Club: the Club's Teams, each through the shared rule, then the earliest Scheduled one across them; the result carries the name of the Team that plays it. A Club whose Teams all have a free week, or that has no Teams, is a free week.
  - Player: the Player's Club's result, plus the Club's name so the line can say which Club it is.
  - A card whose Player, Club or Team can no longer be resolved has no line.
  - The result is a small value: the Next Fixture (scheduled or free week), the Team name when a Club or Player card needs one, and the Club name when a Player card needs one.
  - It does not use the Club overview use case: the overview also reads lineups and standings, which a Home card does not show and which would multiply the reads of a Refresh.
- **Failure contract.** Like the other forced reads (ADR-0016), a read that fails throws, and with `forceRefresh` it never serves stale data. Passive callers catch the failure per card and hide that card's line.
- **The old upcoming-Fixtures use case and its result type are deleted**, together with their test and Koin registration, after confirming nothing else references them.
- **Refresh of Home** (the existing use case) additionally reads every card's Next Fixture with `forceRefresh` and returns them with the hero and the Favorites, so a Refresh is one all-or-nothing call: if any lookup throws, nothing is applied and the screen's existing failure handling (snackbar, analytics, spinner) runs unchanged. No new refresh trigger and no polling.
- **Native ViewModels** (Android and Swift) keep a line state per card: loading, loaded, or hidden. On first load and when the set of cards changes, each card's line loads on its own, so lines arrive independently; a card already loaded keeps its line. A successful Refresh replaces all lines from the returned values. A failed passive load logs a warning and hides that line, with no snackbar.
- **Cards.** The hero card and the Favorite rows each show the line below their existing content. The hero uses a light-on-dark variant of the existing Next Fixture view, which gains a compact form (opponent with home or away, date and time) beside its detail form on both platforms. A free week shows the existing free-week title. A Club or Player line is prefixed with the Team name and, for a Player, the Club name.
- **Tap targets.** The line is a separate control from the card's own tap area, with a minimum 48dp / 44pt touch target and its own screen reader label ("Next Fixture", the pairing, when, and that it opens the Fixture). A free-week line is not a control. A tap sends the existing Fixture-detail navigation, the same one the League fixture row uses.
- **Platform bridge.** The iOS side reaches the use case through the Koin helper as a call that answers `DataResult`; the Refresh result gains the Next Fixtures.
- **Analytics.** Opening a Fixture from the line reports the existing `detail_opened` event with kind `fixture` and `from` `home`. The catalog row is updated first (it lists only Player, Team, League and Club). No new event: the Refresh outcome is already reported by `pull_to_refresh`. A failed passive line load is logged with Kermit (tag per class, no URLs, no names) and not reported.
- **Strings** for the line's new labels (the Next Fixture control's screen reader label, the loading label, the Team and Club prefixes) in every shipped language on both platforms: English and German first, the other shipped languages as previous features did.
- **Glossary.** The **Next Fixture** term is added to the glossary; nothing else in it changes. No new ADR.

## Testing Decisions

- A good test drives external behaviour through the use case or the ViewModel with fakes and asserts what the screen would show, never how it got there.
- **Seam 1, the shared use case** with fake repositories: earliest Fixture without a result (including one whose start has passed, and a Finished one being ignored); Team, Club and Player resolution (Club picks the earliest across Teams and names the Team; Player uses the Club's and names it); free week; unresolvable card; `forceRefresh` passes through to every read and one failing read fails the whole call. Prior art: the existing upcoming-Fixtures test, whose fakes it reuses before deleting it, and the Club overview and Team detail tests.
- **Seam 2, the Home ViewModels.** Android `HomeViewModelTest` and the Swift Home ViewModel tests: lines per card for hero and each Favorite kind, loading state before a line arrives, a failed line hidden without a snackbar while the others stay, tap on the line opens the Fixture and is reported, tap on the card still opens the Player, Club or Team, Refresh replaces lines, Refresh failure keeps old cards and lines and shows the existing snackbar. Prior art: the existing Refresh tests on both platforms.
- The existing Team and Club tests that assumed the old rule are updated with the rule (a past-start Fixture without a result is now the next one).
- No screenshot tests. New views get previews under the existing preview rules (`@BatScreenPreview`, `#Preview` with the preview matrix), which the Android build renders and so catches a crash.

## Out of Scope

- Lineups naming Players, and so a Player's own Team. The Player line uses the Club's until they exist.
- Changing what My Teams means in the glossary.
- Showing a venue, a countdown, a live score or a result on the Home line.
- Any new refresh trigger, polling, notification or widget.
- A new analytics event, a new ADR, or screenshot tests.
- Reworking the Team, Club or League screens beyond the corrected Next Fixture rule.

## Further Notes

- Android and iOS ship together; ViewModels and views stay native, only the use case is shared.
- The change of rule affects the Team and Club screens and their tests. It is made in the single function that computes the Next Fixture, not forked for Home.
- Builds in a fresh worktree need the git-ignored local files (local properties, Firebase config files, the Xcode secrets file and the iOS scheme) copied from the main checkout.
