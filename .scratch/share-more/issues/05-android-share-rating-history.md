---
status: resolved
blocked_by: [1]
---

# 05: Android: share a Player's Rating history

**What to build:** a Share button in the header of the Rating history section on the Player screen shares an image of the chart (Player's name, current Rating with its Deviation, date range, the same chart as on screen) with a short caption. See the spec's "Rating history share". It needs `ratingHistoryEnabled` on too.

**Blocked by:** 01

- [x] `AppConfig` carries `ratingHistoryShareEnabled`: on for `deb` and `dev`, off for `beta` and `prod` until 15
- [x] The Share button sits where the spec puts it, shown only when the section is in its Content state (never Loading, Error or Empty); platform share icon, 48dp touch target, announced as "Share Rating history"
- [x] Tapping it logs `rating_history_share_tapped` (catalog row in `docs/ANALYTICS.md` first) and sends a one-off event carrying the share content (ViewModel test; with the flag off the state says it can't be shared)
- [x] The image card follows the spec, drawn through the generic helper in the light style, one image whatever the content size
- [x] A short caption in the app's language names what is shared; the share text builder is tested in English and German with and without each optional part
- [x] Roborazzi previews for the card with a short and a long history, in light, dark and large text
- [x] Strings added in English and German and pushed to Loco
- [x] `./gradlew check` passes

## Comments

- 2026-11-29: Flag: `AppConfig.ratingHistoryShareEnabled` (on for `deb` and `dev`) feeds `RatingHistoryAvailability.shareEnabled`; `GetRatingHistoryUseCase.isShareEnabled` is true only while Rating histories are enabled too. The Share button shows when `RatingHistorySectionUi.canShare`: sharing is on and the chosen span has at least one Rating update, so never while loading, unavailable, empty, or without an update in the span. The card is `RatingHistoryShareCard` in a `ShareImageFrame` (no QR code: there is no Player link yet, ticket 12), and shows the chart and range of the span chosen on screen; the Player's name and latest Rating in that span head it. Text: `player_detail_rating_history_share_{button_cd,subject,text}`.
- 2026-11-29: Loco. `loco.sh push` created the three keys (en and de-AT with text, the five machine-drafted locales empty). `loco.sh pull` must not be used right now: Loco is behind the repo (it still has the Settings picker strings removed in `13cddb1` and lacks strings added since), so it rewrote eight files with stale content, which I restored from `HEAD`. The hr, hu, ro, tr and uk texts for these three keys are drafts that live in the repo only: a later `push hr hu ro tr uk` and a direct import both answer "Nothing updated" because the entries already exist (empty), and the per-translation API refuses the full-access key (403). Left for the owner: enter the five drafts in Loco's editor (assets `player_detail_rating_history_share_{button_cd,subject,text}`), with a native-speaker review as for the other machine drafts. Until then a pull would blank them.
