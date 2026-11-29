---
status: resolved
blocked_by: []
---

# 01: Android Upcoming and Played Fixtures

## What to build

On Android the Fixtures tab shows an Upcoming and Played switch above the list. It opens on Upcoming, soonest first. Played lists finished Fixtures, latest first. With no upcoming Fixture it opens on Played. The Team filter applies to both lists. The two labels are new strings in all seven languages, pushed to Loco.

## Acceptance criteria

- [x] The tab opens on Upcoming with the soonest Fixture first
- [x] Played shows finished Fixtures, latest first
- [x] A scheduled Fixture past its start time stays in Upcoming
- [x] With no upcoming Fixture the tab opens on Played, and a later user choice is not overridden
- [x] The Team filter narrows the shown list
- [x] Empty Upcoming and Played lists show their own message
- [x] The switch uses the design-system segmented control
- [x] Four new strings exist in all seven languages (pushing them to Loco is in ticket 03)
- [x] ViewModel tests and previews cover the above; `./gradlew check` passes
