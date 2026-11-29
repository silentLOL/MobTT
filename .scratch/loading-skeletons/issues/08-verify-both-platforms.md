---
status: ready-for-agent
blocked_by: [5, 6, 7]
---

# 08: Verify on both platforms

## What to build

A final pass that checks the whole feature on a real Android emulator and iOS simulator, using the run-mobtt skill.

## Acceptance criteria

- [ ] Every screen in the spec's scope shows a skeleton on first load, on both platforms
- [ ] With the network off, each screen shows the no-connection snackbar once, keeps its content or its inline state, and Retry works once the network is back
- [ ] A timeout or server error shows no snackbar
- [ ] Reduce Motion stops the shimmer; TalkBack and VoiceOver announce "Loading" once and the snackbar when it appears
- [ ] The snackbar sits above the bottom navigation and auto-dismisses
- [ ] `./gradlew check` and the iOS build pass
