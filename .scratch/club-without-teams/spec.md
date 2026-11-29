---
status: resolved
---

# Player search: Clubs without Teams

## Problem Statement

A user searching for a Player picks an Association and types part of a Club name. The Club list also offers Clubs that XTTV holds no Teams for, such as the Spielgemeinschaft "SG Raiffeisenbank Mistelbach + Sportunion St. Andrä-Wördern" (NÖTTV). Choosing such a Club shows an empty list, which looks the same as "this Club has no Players matching my search". The user cannot tell that XTTV simply lists nothing for this Club, and that the Player they want is under a sibling entry (here "SG St. Andrä-Wördern / Zeiselmauer"), which does have Teams. XTTV links the two entries nowhere, so the app cannot follow the link for the user.

## Solution

A Club that XTTV lists with no Teams is recognised as such, and the Players list says so: "XTTV lists no Teams or Players for this Club", with a hint to look for a similarly named Club in the same Association. A Club with Teams but no matching Players keeps today's behaviour. Nothing is guessed or mapped between Clubs.

## User Stories

1. As a fan, I want the Players list of a Club with no Teams to say XTTV lists nothing for it, so that I do not think the Player does not exist
2. As a fan, I want that message to be different from "no Player matches my search", so that I know whether to change my query or my Club
3. As a fan, I want a hint to try a similarly named Club in the same Association, so that I can find an SG's Players under its active entry
4. As a fan, I want typing in the search field to keep working on a Club that has Players, so that this change costs me nothing
5. As a fan, I want a Club with Teams but no Players on its lineups to be told apart from a Club with no Teams, so that the message is true
6. As a fan, I want the message to appear as soon as the Club is chosen, so that I am not left on a spinner
7. As a fan, I want a failed XTTV request to still say "unavailable, try again", so that a network error is never reported as "no Teams"
8. As a fan, I want to choose another Club after seeing the message, so that I can carry on searching
9. As a fan, I want the message to read the same on Android and iOS, so that the two apps feel like one product
10. As a fan using a screen reader, I want the message announced as the screen's state, so that I learn the Club has no Teams
11. As a fan using large text, I want the message to wrap and stay readable, so that it is not cut off
12. As a fan, I want the message in my app language, so that I understand it
13. As a developer, I want the "no Teams" outcome to be a distinct result of the Club Players use case, so that both platforms share the rule and each draws its own state
14. As a developer, I want a real XTTV `<team_list/>` response in the test samples, so that the shape that caused this is pinned

## Implementation Decisions

- The Club Players use case distinguishes a Club with no Teams from a Club whose lineups are empty. Today both return an empty list. The result type carries the difference; the use case remains `suspend` and returns data, and errors still propagate as today (see `docs/SKIE_BRIDGE.md` for how iOS receives them).
- Detection is "the Club's Team list is empty", read from the data the use case already fetches. No extra XTTV request.
- Presentation stays native on each platform. On Android the Players list state gains a "Club has no Teams" case beside Loaded and Unavailable. On iOS the Swift ViewModel and view gain the same case.
- The message and the hint are localised strings: `strings.xml` on Android, `.xcstrings` on iOS. Wording is the same on both.
- No mapping between Clubs (for example 360 → 1353), no matching by name, no hiding of Clubs from the Club list. XTTV gives no link between an SG entry and its active entry, and listing Clubs without Teams would cost one XTTV request per Club.
- The empty state uses the existing design system empty-state component and tokens. No new `Bat*` component.
- Logging and analytics: no new events. If the Logger already records Club Players loads, the "no Teams" outcome is logged once at info level without personal data.

## Testing Decisions

- A good test drives external behaviour only: given a Club with no Teams, the visible result says "no Teams"; given a Club with Teams and no lineup Players, it does not. No assertions on call order or internals.
- Seam 1: the Club Players use case, in the `domain/club` common tests with the fake Team repository. Prior art: the player search scope tests there.
- Seam 2: the Android Players ViewModel, in its existing unit tests. Prior art: the tests of the loaded and unavailable states. They assert that a Club without Teams yields the new state and that a failure still yields Unavailable.
- One new XTTV sample: a `getClubDetails` response with an empty `team_list`, asserting the XTTV Team repository returns no Teams for it. Prior art: the existing "club without teams" sample.
- iOS is verified by hand in the simulator against the real NÖTTV entry "SG Raiffeisenbank Mistelbach + Sportunion St. Andrä-Wördern". There is no automated iOS test seam for this.
- Run `./gradlew check` and the iOS build, since `iosApp/` is touched.

## Out of Scope

- Finding Players of an SG through its sibling or partner Clubs, and any Club alias table.
- Removing Clubs without Teams from the Club picker.
- The Club screen (Teams and standings) for such a Club. It already shows what XTTV gives.
- Any change to XTTV caching or request volume.

## Further Notes

Findings from the live XTTV API (NÖTTV, federation 188), 2026-11-29: Club 360 "SG Raiffeisenbank Mistelbach + Sportunion St. Andrä-Wördern", Club 540 "SP St. Andrä-Wördern + Wolfpassing" and Club 63 "Sportunion Raiffeisenbank Mistelbach" all return an empty `team_list`. Club 1353 "SG St. Andrä-Wördern / Zeiselmauer" returns 12 Teams, each carrying `club_id` 1353, and its lineups hold the Player the user searched for. If a future XTTV version links SG entries, this spec's empty-state remains the right fallback.
