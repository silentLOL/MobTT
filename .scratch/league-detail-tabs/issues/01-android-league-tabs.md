---
status: resolved
blocked_by: []
---

# 01: Android League screen tabs

## What to build

On Android the League screen shows League table, Fixtures and Player ranking as tabs under the hero card, with swipe pages. It opens on the League table. Fixtures and Player ranking load the first time their tab is selected; a retry reloads the League and only the pages already opened. The collapsible sections are gone. The tab strip is a reusable design-system component. Picking a tab sends the new `league_detail_tab_selected` event, catalogued first in `docs/ANALYTICS.md`.

## Acceptance criteria

- [x] The screen opens on the League table, also with a highlighted Team
- [x] Selecting Fixtures or Player ranking loads only that page, once, and keeps its data
- [x] Retry reloads only the pages already opened
- [x] The "only this Team's fixtures" switch sits at the top of the Fixtures page and keeps its state across tabs
- [x] `league_detail_tab_selected` with `tab` is catalogued and sent on user selection only, never for the opening tab or the tab already shown
- [x] ViewModel tests cover the above; previews cover each tab, loading and empty states
