---
---

# League screen tabs

## Problem Statement

A user who opens a League sees the red hero card and the standings table, and nothing else that is visible. The League's Fixtures and its Player ranking sit far below the table as two collapsed sections. Many users never scroll that far, or do not recognise the collapsed headers as navigation, so they believe the app shows only the table. They cannot find the Fixtures or the Player ranking at all.

## Solution

Below the red hero card the League screen gets a tab strip with three entries: **League table**, **Fixtures** and **Player ranking**. Each tab is a page; the user taps a tab or swipes sideways to change page. The screen always opens on the League table. Fixtures and Player ranking load the first time their tab is opened, so a user who never opens them never waits for them.

The hero card scrolls out of the way as a page scrolls up, while the tab strip stays pinned at the top, so the three entries are always one tap away. Each page scrolls on its own and keeps its position when the user comes back to it. The collapsible Fixtures and Player ranking sections are gone. Android and iOS ship together.

## User Stories

1. As a fan, I want to see League table, Fixtures and Player ranking as tabs under the hero card, so that I find all three without scrolling.
2. As a fan, I want the screen to open on the League table, so that I see the League's standings first, as before.
3. As a fan, I want to tap a tab to change page, so that I can go straight to the Fixtures or the Player ranking.
4. As a fan, I want to swipe sideways between the pages, so that I can move between them with one thumb.
5. As a fan, I want the tab strip to stay on screen while I scroll a long list, so that I can switch page from anywhere in the list.
6. As a fan, I want the hero card to scroll away as I scroll down, so that the lists get the screen space.
7. As a fan, I want the hero card to come back when a page is at its top, so that I can see the League's name again.
8. As a fan, I want each page to keep its scroll position when I leave and return, so that I do not lose my place in the Fixtures.
9. As a fan, I want the Fixtures to load only when I open that tab, so that the screen opens quickly and uses no data for pages I skip.
10. As a fan, I want the Player ranking to load only when I open that tab, for the same reason.
11. As a fan, I want a page I have opened to keep its data when I switch away, so that coming back is instant.
12. As a fan, I want a loading indicator inside a page that is still loading, so that I know the tab works.
13. As a fan, I want a clear message inside a page whose data XTTV cannot supply, so that one failing page does not spoil the others.
14. As a fan, I want a retry to reload the League and the pages I have already opened, so that I can recover from a bad connection.
15. As a fan, I want an empty Fixtures or Player ranking page to say so, so that I know it is empty and not broken.
16. As a fan who came from one of My Teams, I want my Team highlighted in the table and in the Fixtures, so that I find it at once.
17. As a fan who came from a Team, I want the switch "only this Team's fixtures" at the top of the Fixtures page, so that I can narrow the list where it applies.
18. As a fan, I want that switch to keep its setting when I change tabs, so that I do not set it again.
19. As a fan, I want a tap on a standings row to open that Team, a tap on a Fixture's info button to open the Fixture, and a tap on a ranking row to open the Player, exactly as before.
20. As a fan, I want My Player marked in the Player ranking, so that I see how they rank.
21. As a screen-reader user, I want each tab announced as a tab and as selected or not, so that I know where I am.
22. As a screen-reader user, I want the tab labels to read the same as the former section titles, so that nothing is new to learn.
23. As a user with large text, I want the tab labels never cut off, so that I can read all three; the strip scrolls sideways instead.
24. As a user in any of the seven supported languages, I want the tab labels in my language, so that the screen is not half translated.
25. As a user in dark mode, I want the tab strip to follow the theme, so that it matches the rest of the screen.
26. As the developer, I want a `league_detail_tab_selected` event with the tab, so that I learn which pages users open.
27. As the developer, I want that event sent only when the user picks a tab, never for the opening tab, so that the numbers show real choices.
28. As the developer, I want the tab strip to be a reusable design-system component on both platforms, so that other screens can use it.

## Implementation Decisions

- The League detail screen is built as the hero card, then a pinned tab strip, then a pager of three pages. The strip and the pager stay in step: selecting a tab moves the pager, and settling on a page selects its tab.
- The pages are the League table, the Fixtures and the Player ranking, in that order. The screen always opens on the League table, also when a Team is highlighted.
- The selected tab is part of the screen's state, owned by each platform's ViewModel, and survives rotation. A new `TabSelected` action carries the chosen tab. The two collapse toggles, their actions and their expanded flags are removed.
- Fixtures and Player ranking use the existing lazy section loading: each loads on the first selection of its tab and keeps its result afterwards. A retry reloads the League detail and only the pages already opened. The League-level loading and error screens stay.
- Each page shows the existing section states (loading, unavailable, loaded) unchanged, without the collapsible header. The section titles inside the pages are dropped, since the tab label names the page.
- The "only this Team's fixtures" switch stays at the top of the Fixtures page, shown only when a Team is highlighted, with its state in the ViewModel.
- The tab labels reuse the existing League table, Fixtures and Player ranking strings, already translated into all seven languages. No new strings.
- A shared design-system tab strip is added on each platform with the same token names: on Android built on Material's primary tab row with a horizontal pager; on iOS a custom SwiftUI strip over a paged `TabView`. The tabs share the width while they fit and the strip scrolls sideways when text is large, so no label is truncated. The selected tab carries the selected accessibility trait.
- The hero card collapses as the shown page scrolls up and returns when the page is at its top, with the tab strip pinned beneath it. Each page scrolls independently. On Android a nested-scroll header drives this; on iOS the shown page's scroll offset does. On iOS the hero follows the shown page's own offset, so switching tabs may show it in that page's state.
- Analytics: a new `league_detail_tab_selected` event with a `tab` parameter (`standings`, `fixtures`, `ranking`) is added to the catalog first, then to both platforms. It fires from the ViewModel when the user picks a tab different from the one shown, by tap or swipe, never for the opening tab. The event and its values follow the catalog rules (enum values only).
- No ADR is added: the change replaces a UI pattern on one screen and contradicts no existing ADR.

## Testing Decisions

- A good test drives the ViewModel through its public action and reads the state and the events sent, never its internals. Tests do not assert on composables or views.
- Main seam: the League detail ViewModel on each platform. Cases: the screen opens on the League table; the first selection of Fixtures or Ranking loads only that page; a page is loaded once and kept; leaving and returning does not reload; retry reloads only the pages already opened; the team filter still narrows the Fixtures; selecting a tab sends `league_detail_tab_selected` with the right `tab`; the opening tab and re-selecting the shown tab send nothing; unavailable data shows as the page's own state.
- Prior art: the existing League detail ViewModel tests on both platforms, which already cover lazy sections, the team filter and analytics, are changed in place.
- Second seam: the `@BatScreenPreview` and SwiftUI preview renders. They cover each tab, loading and empty states, long names, dark mode and 200% text. The Android renders run in `./gradlew check`; a crash fails the build and nothing is compared against golden images.
- Not covered by automated tests: the collapsing hero, the swipe between pages and per-page scroll position. They are checked by hand on both platforms, at normal and 200% text.

## Out of Scope

- Tabs on any other screen, though the design-system strip is reusable.
- Changes to the standings, the Fixture rows or the Player ranking rows beyond removing their section headers.
- New data, new use cases or any change to the shared domain or core layers.
- A tab to open on by deep link, or remembering the last tab across visits.
- Removing the collapsible section component, which other screens may still use.
- New strings or translations.

## Further Notes

- The screen's behaviour is Android and iOS in lockstep, but the two platforms keep native feel: Material tabs and pager on Android, a SwiftUI strip and paged `TabView` on iOS.
- The word "vertical pager" in the original request meant tabs with sideways swipe pages, agreed with the user: a pager that swiped up and down would fight with scrolling the long lists.
