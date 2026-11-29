---
---

# Settings reuses the choose flows for My Player and My Club

## Problem Statement

A user who taps "Change" next to My Player or My Club in Settings does not get the flow they met when they first chose. Settings carried its own picker: a different drill-down for Players, a different Club search, a marker on the current choice, and its own back handling. The two flows behaved differently and drifted apart on Android and iOS, so a fix to one never reached the other.

## Solution

"Choose" and "Change" in Settings open exactly the screens Home opens for the first choice: the Players search for My Player and the Association, then Club search for My Club. The user picks, the choice is saved, and they land back on Settings showing the new My Player or My Club. Settings no longer contains a picker. Both platforms behave the same.

## User Stories

1. As a Player, I want "Change" next to My Player to open the same Player search I used the first time, so that I do not have to relearn it.
2. As a Player, I want "Change" next to My Club to open the same Association, then Club search I used the first time, so that it feels familiar.
3. As a Player with nothing chosen, I want "Choose" in Settings to behave exactly like "Choose" on Home, so that both entry points are one flow.
4. As a Player, I want to return to Settings after choosing, so that I see my new My Player or My Club and its derived Club and Association.
5. As a Player, I want Back from the choose screen to return to Settings without changing my choice, so that I can back out safely.
6. As a Player on Android, I want the system Back gesture to leave the choose screen like any other pushed screen, so that Back is predictable.
7. As a Player on iOS, I want the edge swipe to leave the choose screen like any other pushed screen, so that Back is predictable.
8. As a Player who opened Settings from the Home, League, Club or Players tab, I want choosing to work the same from each, so that the tab I came from does not matter.
9. As a Player who changes My Player to My Club, or the reverse, I want the other choice replaced, so that exactly one of them is set.
10. As a Player, I want a failed save to leave the choose screen open so I can retry, as it does on first choice.
11. As a Player using VoiceOver or TalkBack, I want the choose screens' labels and focus order in both entry points, so that nothing is lost by coming from Settings.
12. As a Player, I want my Favorites untouched when I change My Player or My Club, so that bookmarks are independent.
13. As the developer, I want one implementation of the choose flow per platform, so that a fix reaches both entry points.
14. As the developer, I want the analytics to keep telling Home and Settings apart, so that `my_player_selected` and `my_club_selected` still report where the choice started.
15. As the developer, I want the dead picker code and its strings deleted, so that nothing unused is left to maintain.
16. As a Player, I want the choose screens to show no marker for a current choice, so that the flow is identical to the first time.

## Implementation Decisions

- Settings raises an event for "open choose Player" and "open choose Club"; its screen host forwards them to the app navigation, which pushes the existing choose destinations on the current tab's stack. Settings holds no picker state.
- The choose destinations take a `fromSettings` flag that changes only the analytics `source` (`home` or `settings`); the Players and Club choose view models receive the source as a parameter.
- After a choice made from Settings the choose screen pops one level, back to Settings. After a first choice it keeps today's behaviour: Android pops one level, iOS pops to the tab's root.
- On iOS the choose destination is registered on every tab's stack, not only Home and League, because Settings can be opened from any tab.
- Removed: the Settings picker state, actions, views and previews on both platforms; the Android back handler tied to the picker; the iOS back-swipe strip and VoiceOver escape for the picker; the three `settings_picker_*` strings in every language and in the iOS string catalog.
- Kept because Home's favourite picker still uses them: the player drill-down, league player, league and club search use cases, and the shared directory views.
- The shell chevron's back-dispatcher route stays; ADR-0012 anticipates a second user.
- Recorded in ADR-0014, which supersedes the part of ADR-0012 that kept the pickers inside Settings. No GLOSSARY change: My Player and My Club keep their definitions.

## Testing Decisions

- A good test asserts external behaviour at the view-model boundary: events emitted, state shown, analytics logged. It does not assert how the picker is built.
- The seam is the existing view-model level on both platforms, the highest one that already exists. No new seam is introduced.
- Settings view models: "Choose" and "Change" actions emit the open-choose-Player and open-choose-Club events; a saved Player shows its Club and Association; an unresolvable saved choice reads as unset.
- Players and Club choose view models: choosing with the `settings` source logs `my_player_selected` and `my_club_selected` with `source = settings`; the default source logs `home`.
- Prior art: the existing Settings, Players and ChooseClub view-model tests on Android, and the Swift Testing suites for the Settings and Players view models on iOS.
- Navigation wiring (pop back to Settings, destination on every tab) has no automated test; it needs a manual check on a device or simulator.

## Out of Scope

- Redesigning the choose flows themselves.
- Showing the current choice inside the choose screens.
- Changing how Home or the League tab open the choose flows.
- Removing the shell chevron's back-dispatcher route.
- Changing translations beyond deleting the unused keys.

## Further Notes

- Implemented on `develop` and not yet committed when this spec was written; `./gradlew check`, the iOS build and the iOS tests passed. The manual navigation check above is still open.
- Translations are loco-managed: confirm the next loco sync does not restore the deleted keys.
- A Spec takes no triage role under this repository's tracker rules, so none is applied.
