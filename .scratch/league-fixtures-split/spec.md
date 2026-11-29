---
---

# Upcoming and Played Fixtures on the League screen

## Problem Statement

The Fixtures tab of the League screen lists every Fixture of the League in one list, oldest first. Most users open it to see the next game of their Club, but that game sits somewhere in the middle of the list, below all the finished ones. They have to scroll and work out where the played Fixtures end and the coming ones begin.

## Solution

The Fixtures tab gets a two-way switch at the top, **Upcoming** and **Played**. It opens on Upcoming, with the soonest Fixture first, so the next game is the first row. Played shows the finished Fixtures with the latest result first. If the League has no upcoming Fixture, as at the end of a season, the tab opens on Played so it is never empty. Leaving the screen forgets the choice: it always opens on Upcoming again. Android and iOS ship together.

## User Stories

1. As a fan, I want to see the coming Fixtures first, so that I find the next game without scrolling.
2. As a fan, I want the soonest Fixture at the top of Upcoming, so that the next game is the first row.
3. As a fan, I want to switch to Played, so that I can look up past results.
4. As a fan, I want the latest result at the top of Played, so that I see the most recent games first.
5. As a fan whose League season is over, I want the tab to open on Played, so that I do not meet an empty list.
6. As a fan following my Team, I want to combine the switch with "only my Team's fixtures", so that the first Upcoming row is my Team's next game.
7. As a fan, I want the "only this Team's fixtures" setting to apply to both Upcoming and Played, so that I set it once.
8. As a fan, I want an empty Upcoming or Played list to say what is empty, so that I know it is not broken.
9. As a fan, I want a Fixture whose result has not been posted yet to stay in Upcoming, so that a game that was just played is not lost between the lists.
10. As a fan, I want the switch to reset when I leave the screen, so that it always opens on what I look for most.
11. As a screen-reader user, I want each option announced as selected or not, so that I know which list I am on.
12. As a user with large text, I want the option labels never cut off.
13. As a user of any of the seven languages, I want the option labels in my language.
14. As the developer, I want the split to be a pure view of the loaded Fixtures, so that no extra data is fetched.

## Implementation Decisions

- The split is a view over the Fixtures already loaded for the League. No new data, use case or shared-domain change: the existing use case already returns Fixtures by start time, and the two lists are made from it in each platform's ViewModel.
- A Fixture is Played when its status is finished, and Upcoming otherwise. A Fixture that is past its start time without a posted result stays Upcoming, because XTTV sometimes posts results late.
- Upcoming is ordered soonest first; Played is ordered latest first.
- The choice between the two lists is part of the League screen state, held in each ViewModel, with a new action to change it. It starts as Upcoming and is not saved across visits. Once the Fixtures have loaded, if none is upcoming and at least one is played, the shown list becomes Played, until the user chooses.
- The switch is the existing segmented control of the design system on each platform, at the top of the Fixtures page, above the "only this Team's fixtures" switch.
- The "only this Team's fixtures" filter applies to whichever list is shown.
- The labels Upcoming and Played, and one empty-state message per list, are four new strings in all seven languages, added to Loco. The segmented control announces each option and whether it is selected, so no separate screen-reader description is added.
- No new analytics event: the tab selection event already tells how often Fixtures is opened.
- No ADR: a presentation change on one page that contradicts no ADR. The glossary gets the terms Upcoming and Played Fixture if the domain wording needs them.

## Testing Decisions

- A good test drives the ViewModel through its public actions and reads the state, never composables or views.
- Main seam: the League detail ViewModel on each platform. Cases: Upcoming is soonest first and Played latest first; finished Fixtures are Played and scheduled ones Upcoming, also when the start time has passed; the screen opens on Upcoming; with no upcoming Fixture it opens on Played; a user's choice is not overridden after it is made; the Team filter narrows both lists; empty lists give the empty states.
- Prior art: the existing League detail ViewModel tests on both platforms, changed in place.
- Second seam: the preview renders of the Fixtures page for both lists, the empty states and 200% text.
- Not covered by automated tests: the feel of the switch and the scroll position when changing list, checked by hand.

## Out of Scope

- Grouping Fixtures by round or date headers.
- A "next game of my Club" card elsewhere, for example on Home.
- Saving the chosen list across visits.
- Changing how Fixtures are fetched or ordered in the shared layer.
- Notifications about the next Fixture.

## Further Notes

- Agreed with the user: a two-way switch inside the Fixtures tab, not extra tabs, because a fourth tab crowds the strip at large text.
