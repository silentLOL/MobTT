---
status: ready-for-agent
blocked_by: [2]
---

# 04: iOS: a Next Fixture line on every Home card

## What to build

The same as ticket 03 on iOS: the hero card and every Favorite row show the compact Next Fixture line through the iOS Next Fixture view, with a light-on-dark variant for the hero, as its own 44pt tap target with its own VoiceOver label that opens the Fixture while the rest of the card opens the Player, Club or Team. Per-card skeleton, quiet hide on a failed load, replacement by a successful pull, old cards and lines kept on a failed pull with the existing snackbar, `detail_opened` on opening a Fixture.

## Acceptance criteria

- [ ] Hero (My Player, My Club) and Team, Club and Player Favorite cards show the line with the Team and Club labels
- [ ] The line is a separate control from the card with a 44pt minimum, a VoiceOver label (Next Fixture, pairing, when, opens the Fixture), and wraps at the largest Dynamic Type sizes; a free week is not a control
- [ ] Each line shows a skeleton while loading and is hidden if its load fails, others unaffected, no snackbar
- [ ] Tapping the line opens the Fixture screen through the app's existing Fixture navigation and reports `detail_opened`; tapping the card still opens the Player, Club or Team
- [ ] A successful pull replaces the lines; a failed pull keeps old cards and lines and shows the existing snackbar
- [ ] The Swift Home ViewModel tests cover lines per card kind, the loading line, a failed line hidden, both taps, the analytics event, Refresh success and Refresh failure
- [ ] New strings in every shipped language in the string catalog; previews for the same cases as Android; `./scripts/ios-build.sh` and `./scripts/ios-test.sh` pass
