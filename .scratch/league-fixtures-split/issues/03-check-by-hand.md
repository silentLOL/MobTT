---
status: ready-for-human
blocked_by: [1, 2]
---

# 03: Check both platforms by hand

## What to build

A person runs both apps and checks the switch feels right: the next game is the first row, changing list keeps the screen calm, and the labels fit at large text, in light and dark mode.

## Acceptance criteria

- [ ] Android: the next game of a Team is the first Upcoming row with the Team filter on
- [ ] iOS: the same
- [ ] A finished League opens on Played on both platforms
- [ ] No label is cut off at 200% text on either platform
- [ ] TalkBack and VoiceOver announce each option and whether it is selected
- [ ] The four new strings (`league_detail_fixtures_upcoming_label`, `_played_label`, `_upcoming_empty_body`, `_played_empty_body`) are pushed to Loco with `./scripts/loco.sh push`
