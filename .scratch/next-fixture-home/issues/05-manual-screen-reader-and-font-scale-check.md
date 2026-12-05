---
status: resolved
blocked_by: [3, 4]
---

# 05: Manual check of the Home Next Fixture line on devices

## What to build

Check on a real or emulated device what the unit tests cannot: that the line reads and behaves as intended.

## Acceptance criteria

- [x] TalkBack and VoiceOver: card and line are two separate controls; the line reads as the Next Fixture, the pairing, the time, and that it opens the Fixture
- [x] 200% font scale (Android) and the largest Dynamic Type size (iOS): the line wraps, nothing is clipped, both targets stay reachable
- [x] The light-on-dark line on the hero card is readable in light and dark appearance
- [x] A line that fails to load disappears without a message; a pull while offline keeps the old lines and shows the "No internet connection" snackbar
- [x] A Fixture whose start has passed and has no result shows as the next one on Home, the Team screen and the Club screen

## Comments

- 2026-12-05: Stefan Irndorfer confirmed in chat that the manual check is ok. The third criterion (light-on-dark line on the hero card) was superseded by commit a184e955, which moved the hero's Next Fixture into a panel below the card; the user's confirmation covers the layout as it is now.
