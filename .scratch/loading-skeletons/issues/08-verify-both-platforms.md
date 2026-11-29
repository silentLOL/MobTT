---
status: needs-human
blocked_by: [5, 6, 7]
---

# 08: Verify on both platforms

## What to build

A final pass that checks the whole feature on a real Android emulator and iOS simulator, using the run-mobtt skill.

## Acceptance criteria

- [ ] Every screen in the spec's scope shows a skeleton on first load, on both platforms (Android driven: Players list and the Association sheet; the other screens by previews and tests; iOS by an earlier temporary overlay and previews)
- [x] With the network off, each screen shows the no-connection snackbar once, keeps its content or its inline state, and Retry works once the network is back (Android, Players list: inline error plus snackbar with Try again, Retry loaded the list after the network returned; other screens by tests; iOS not driven)
- [x] A timeout or server error shows no snackbar (by the Ktor and ViewModel tests; not driven on a device)
- [ ] Reduce Motion stops the shimmer; TalkBack and VoiceOver announce "Loading" once and the snackbar when it appears (Android: a zero animator scale stops the shimmer and the accessibility tree holds one "Loading" element, but TalkBack was not run; iOS not run)
- [x] The snackbar sits above the bottom navigation and auto-dismisses (Android emulator and an iPhone simulator; auto-dismiss seen on Android)
- [x] `./gradlew check` and the iOS build pass (checked on a clean export of HEAD; the working tree currently fails only on another session's untranslated strings)

## Comments

- 2026-11-29: Driven on the Android emulator with the `dev` flavour and a real XTTV key: online the Players list and the pickers load; with airplane mode on the Association sheet shows a skeleton and then an empty list, and the Players list shows the skeleton, then the inline "Players unavailable" with the "No internet connection" snackbar and its Try again, above the bottom navigation; going online and tapping the snackbar's Try again loads the Players. A zero animator duration scale stops the shimmer (identical frames) and scale 1 shimmers. The accessibility tree during a skeleton holds one element, "Loading Player", and no blocks.
- 2026-11-29: Findings are in ticket 10: the picker sheet hides the snackbar and reads "No matches", and its label says "Loading Player".
- 2026-11-29: Still for a person: on an iOS simulator or device, switch the network off and check the snackbar for each screen, Retry, Reduce Motion (Settings, Accessibility, Motion), VoiceOver reading "Loading" once and the snackbar, the snackbar offset above the tab bar on an iPad and at a large Dynamic Type size, and TalkBack on Android. The iOS simulator panel was not accessible to me (the access request was not answered), and the simulator shares the Mac's network, so I could not take it offline without cutting this session's connection.

