---
status: ready-for-agent
blocked_by: [2]
---

# 03: Android: a Next Fixture line on every Home card

## What to build

On Android, the hero card and every Favorite row on Home show a compact Next Fixture line (opponent, home or away, date and time; the free-week wording when none; Team and Club labels per the spec). The hero uses a light-on-dark variant of the shared Next Fixture view. The line is its own 48dp tap target with its own screen reader label and opens the Fixture; the rest of the card opens the Player, Club or Team as before. Lines load per card with a skeleton, hide quietly when their load fails (logged, no snackbar), and are replaced by a successful pull to refresh; a failed pull keeps the old cards and lines and shows the existing snackbar. Opening a Fixture from Home reports `detail_opened` (kind fixture, from home).

## Acceptance criteria

- [ ] Hero (My Player, My Club) and Team, Club and Player Favorite cards show the line; a Club or Player line carries the Team and Club labels
- [ ] The line is a separate control from the card with a 48dp minimum, a screen reader label (Next Fixture, pairing, when, opens the Fixture), wraps at 200% font scale; a free week is not a control
- [ ] Each line shows a skeleton while loading, is hidden if its load fails, with the other lines unaffected and no snackbar; the failure is logged
- [ ] Tapping the line opens the Fixture screen and reports `detail_opened`; tapping the card still opens the Player, Club or Team
- [ ] A successful pull replaces the lines; a failed pull keeps old cards and lines and shows the existing snackbar
- [ ] `HomeViewModelTest` covers lines per card kind, the loading line, a failed line hidden without a snackbar, both taps, the analytics event, Refresh success and Refresh failure
- [ ] New strings in every shipped language; previews for the compact, on-hero, free-week, loading and long-name cases; `scripts/check-conventions.sh`, `./gradlew ktlintFormat check` and the Android debug build pass
