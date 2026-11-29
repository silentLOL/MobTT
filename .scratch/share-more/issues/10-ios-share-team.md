---
status: resolved
blocked_by: [2]
---

# 10: iOS: share a Team's details

**What to build:** the same as ticket 09 on iOS.

**Blocked by:** 02

- [x] `AppConfig` carries `teamShareEnabled`: on for `deb` and `dev`, off for `beta` and `prod` until 15
- [x] The Share button sits where the spec puts it, shown only when the section is in its Content state (never Loading, Error or Empty); platform share icon, 44pt touch target, announced as "Share Team"
- [x] Tapping it logs `team_share_tapped` (catalog row in `docs/ANALYTICS.md` first) and sends a one-off event carrying the share content (ViewModel test; with the flag off the state says it can't be shared)
- [x] The image card follows the spec, drawn through the generic helper in the light style, one image whatever the content size
- [x] A short caption in the app's language names what is shared; the share text builder is tested in English and German with and without each optional part
- [x] Previews with and without a next Fixture and without a place, in light, dark and large text
- [x] Strings added in English and German (entering them in Loco is left to the owner, see Comments)
- [x] iOS build and tests pass (`docs/DEVELOPMENT.md`)

## Comments

- 2026-11-29: Mirrors Android (ticket 09). `KoinHelper.isTeamShareEnabled()` reads `TeamSharing.enabled`. `TeamDetailUi.canShare` is sharing on, so Loading and Error never offer it; `TeamDetailUi.share` builds the `TeamShare` (a free week is left out; a place only exists with its League, so it is drawn in the League block). The Share button is a `BatIconButtonView` in the hero pill row's trailing slot, padded by one touch target so it sits left of the Favorite button; the pill row is outside the combined name and Club element so the button keeps its own VoiceOver stop. The text comes from `TeamShare.content(locale:)`; the card is `TeamShareCardView` in a `ShareImageFrame` (no QR code: no Team link yet, ticket 13).
- 2026-11-29: Loco, as in tickets 06 and 08: nothing was pushed. The four iOS keys `team_detail_share_button_cd`, `team_detail_share_subject %@`, `team_detail_share_text %@ %@` and `team_detail_share_text_league %@ %@ %@` are in the repo in en, de and my machine drafts of hr, tr, ro, hu and uk, and need entering in Loco's editor; a `loco.sh pull` must not run before that. `ios-test.sh`: 300 tests passed.
- 2026-11-29: Review: the overline pill is no longer in the same VoiceOver element as the name and Club (the Share button needs its own stop); check with VoiceOver when the flags are turned on (ticket 15). Not changed: `canShare` as an alias of `shareEnabled` (mirrors the other shares), the hero text duplicated in the card, the end padding assuming the Favorite button's width.
