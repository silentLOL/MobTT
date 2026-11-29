---
status: resolved
blocked_by: []
---

# 02: iOS Upcoming and Played Fixtures

## What to build

The same Upcoming and Played switch, ordering, default and filter behaviour on iOS, using the existing segmented control and the same strings as Android.

## Acceptance criteria

- [x] The tab opens on Upcoming with the soonest Fixture first
- [x] Played shows finished Fixtures, latest first
- [x] A scheduled Fixture past its start time stays in Upcoming
- [x] With no upcoming Fixture the tab opens on Played, and a later user choice is not overridden
- [x] The Team filter narrows the shown list
- [x] Empty Upcoming and Played lists show their own message
- [x] The switch uses the design-system segmented control
- [x] The four new strings match Android's keys and exist in all seven languages
- [x] Swift Testing ViewModel tests and previews cover the above; `./scripts/ios-build.sh` and `./scripts/ios-test.sh` pass
