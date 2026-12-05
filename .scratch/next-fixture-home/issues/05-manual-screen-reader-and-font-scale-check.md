---
status: ready-for-human
blocked_by: [3, 4]
---

# 05: Manual check of the Home Next Fixture line on devices

## What to build

Check on a real or emulated device what the unit tests cannot: that the line reads and behaves as intended.

## Acceptance criteria

- [ ] TalkBack and VoiceOver: card and line are two separate controls; the line reads as the Next Fixture, the pairing, the time, and that it opens the Fixture
- [ ] 200% font scale (Android) and the largest Dynamic Type size (iOS): the line wraps, nothing is clipped, both targets stay reachable
- [ ] The light-on-dark line on the hero card is readable in light and dark appearance
- [ ] A line that fails to load disappears without a message; a pull while offline keeps the old lines and shows the "No internet connection" snackbar
- [ ] A Fixture whose start has passed and has no result shows as the next one on Home, the Team screen and the Club screen
