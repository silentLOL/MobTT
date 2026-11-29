---
status: resolved
blocked_by: [2]
---

# 06: iOS: share a Player's Rating history

**What to build:** the same as ticket 05 on iOS.

**Blocked by:** 02

- [x] `AppConfig` carries `ratingHistoryShareEnabled`: on for `deb` and `dev`, off for `beta` and `prod` until 15
- [x] The Share button sits where the spec puts it, shown only when the section is in its Content state (never Loading, Error or Empty); platform share icon, 44pt touch target, announced as "Share Rating history"
- [x] Tapping it logs `rating_history_share_tapped` (catalog row in `docs/ANALYTICS.md` first) and sends a one-off event carrying the share content (ViewModel test; with the flag off the state says it can't be shared)
- [x] The image card follows the spec, drawn through the generic helper in the light style, one image whatever the content size
- [x] A short caption in the app's language names what is shared; the share text builder is tested in English and German with and without each optional part
- [x] Previews for the card with a short and a long history, in light, dark and large text
- [x] Strings added in English and German (entering them in Loco is left to the owner, see Comments)
- [x] iOS build and tests pass (`docs/DEVELOPMENT.md`)

## Comments

- 2026-11-29: Mirrors Android (ticket 05). `KoinHelper.isRatingHistoryShareEnabled()` reads `GetRatingHistoryUseCase.isShareEnabled` (needs both `ratingHistoryEnabled` and `ratingHistoryShareEnabled`). `RatingHistorySectionUi.canShare` is sharing on and at least one Rating update in the chosen span. The share text comes from `RatingHistoryShare.content(locale:)`; the string lookup moved out of `FixtureShare` into `Common/Share/ShareStrings`, which both use. The card is `RatingHistoryShareCardView` in a `ShareImageFrame` (no QR code: no Player link yet, ticket 13).
- 2026-11-29: Strings are only in the repo's `Localizable.xcstrings` (en, de and the five machine-drafted locales, the same drafts as Android). Nothing was pushed to Loco: its bulk import ignores entries that exist (see ticket 05), so the three iOS keys need entering in Loco's editor too: `player_detail_rating_history_share_button_cd`, `player_detail_rating_history_share_subject %@` and `player_detail_rating_history_share_text %@ %lld %lld`. A `loco.sh pull` must not run before that. `ios-test.sh`: 282 tests passed.

