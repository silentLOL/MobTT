---
status: ready-for-human
blocked_by: [4, 5, 6, 7, 8, 9]
---

# 10: Manual gesture and screen-reader check

## What to build

A person runs the app on the Android emulator and the iOS simulator through the run-mobtt workflow and confirms pull to refresh feels right and is accessible on every screen: League, Club, Team, Player, Fixture, Home, Players and the League tab. Gesture feel and the screen-reader behaviour cannot be asserted in automated tests, so this ticket is the check. A gap found on TalkBack or VoiceOver is raised as a new ticket for a fallback; the decision was to rely on the native gesture until a check shows otherwise.

## Acceptance criteria

- [ ] Every listed screen is pullable on both platforms, including with short content
- [ ] The spinner shows during a Refresh and ends on success and on failure; the content never flashes back to skeletons
- [ ] Offline (airplane mode) a pull shows "No internet connection" once; with XTTV unreachable another way, "Couldn't refresh"; the old content stays
- [ ] A pull while the first load runs or on the full-screen error does nothing
- [ ] TalkBack can trigger the Refresh on Android; VoiceOver can on iOS
- [ ] The snackbar sits above the bottom navigation and reads correctly in at least two of the seven languages
- [ ] Any gap found is written up as a new ticket
