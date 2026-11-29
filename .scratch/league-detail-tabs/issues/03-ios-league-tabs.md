---
status: resolved
blocked_by: []
---

# 03: iOS League screen tabs

## What to build

The same tabs, lazy loading, retry behaviour and `league_detail_tab_selected` event on iOS, with a reusable design-system tab strip that shares the width while the tabs fit and scrolls sideways otherwise.

## Acceptance criteria

- [x] The screen opens on the League table, also with a highlighted Team
- [x] Selecting Fixtures or Player ranking loads only that page, once, and keeps its data
- [x] Retry reloads only the pages already opened
- [x] The "only this Team's fixtures" switch sits at the top of the Fixtures page and keeps its state across tabs
- [x] `league_detail_tab_selected` is sent on user selection only, with the same `tab` values as Android
- [x] The selected tab carries the selected accessibility trait
- [x] Swift Testing ViewModel tests cover the above; previews cover each tab; `./scripts/ios-build.sh` and `./scripts/ios-test.sh` pass
