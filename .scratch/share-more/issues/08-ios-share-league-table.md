---
status: resolved
blocked_by: [2, 7]
---

# 08: iOS: share a League's table

**What to build:** the same as ticket 07 on iOS, using the glossary name settled there.

**Blocked by:** 02, 07

- [x] `AppConfig` carries `leagueTableShareEnabled`: on for `deb` and `dev`, off for `beta` and `prod` until 15
- [x] The Share button sits where the spec puts it, shown only when the section is in its Content state (never Loading, Error or Empty); platform share icon, 44pt touch target, announced as "Share League table"
- [x] Tapping it logs `league_table_share_tapped` (catalog row in `docs/ANALYTICS.md` first) and sends a one-off event carrying the share content (ViewModel test; with the flag off the state says it can't be shared)
- [x] The image card follows the spec, drawn through the generic helper in the light style, one image whatever the content size
- [x] A short caption in the app's language names what is shared; the share text builder is tested in English and German with and without each optional part
- [x] Previews for a small and a large table and with a marked Team row, in light, dark and large text
- [x] Strings added in English and German (entering them in Loco is left to the owner, see Comments)
- [x] iOS build and tests pass (`docs/DEVELOPMENT.md`)

## Comments

- 2026-11-29: Mirrors Android (ticket 07). The flag is `AppConfig.leagueTableShareEnabled` from 07, read through `KoinHelper.isLeagueTableShareEnabled()`. `LeagueDetailUi.canShare` is sharing on and at least one Team in the table; the Share button sits in the hero's pill row and shows only on the League table tab (`showsShare`), and the hero's text is then not combined into one VoiceOver element so the button keeps its own. Tapping logs `league_table_share_tapped` (catalog row exists from 07) and sends `.shareLeagueTable(LeagueTableShare)`. The caption comes from `LeagueTableShare.content(locale:)`; the day uses the medium date style (`DateFormatter`, device time zone) so it reads like Android ("Nov 29, 2026", "29.11.2026"). The card is `LeagueTableShareCardView` in a `ShareImageFrame`, no QR code (no League link yet, ticket 11 to 13). `ios-test.sh`: 291 tests passed.
- 2026-11-29: Strings only in the repo's `Localizable.xcstrings` (en, de and the five machine drafts, the same as Android); nothing pushed to Loco (see tickets 05 to 07): enter `league_detail_table_share_button_cd`, `league_detail_table_share_subject %@`, `league_detail_table_share_text %@ %@` and `league_detail_table_share_as_of %@` in Loco's editor; a `loco.sh pull` must not run before that.
- 2026-11-29: Review notes left as they are: the share sheet wiring repeats the Player screen's (a shared modifier is a later cleanup), and the marked row is the Team the screen highlights ("My Team" or "This Team"), as on Android.
