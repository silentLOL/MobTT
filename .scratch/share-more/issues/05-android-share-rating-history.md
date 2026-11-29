---
status: ready-for-agent
blocked_by: [1]
---

# 05: Android: share a Player's Rating history

**What to build:** a Share button in the header of the Rating history section on the Player screen shares an image of the chart (Player's name, current Rating with its Deviation, date range, the same chart as on screen) with a short caption. See the spec's "Rating history share". It needs `ratingHistoryEnabled` on too.

**Blocked by:** 01

- [ ] `AppConfig` carries `ratingHistoryShareEnabled`: on for `deb` and `dev`, off for `beta` and `prod` until 15
- [ ] The Share button sits where the spec puts it, shown only when the section is in its Content state (never Loading, Error or Empty); platform share icon, 48dp touch target, announced as "Share Rating history"
- [ ] Tapping it logs `rating_history_share_tapped` (catalog row in `docs/ANALYTICS.md` first) and sends a one-off event carrying the share content (ViewModel test; with the flag off the state says it can't be shared)
- [ ] The image card follows the spec, drawn through the generic helper in the light style, one image whatever the content size
- [ ] A short caption in the app's language names what is shared; the share text builder is tested in English and German with and without each optional part
- [ ] Roborazzi previews for the card with a short and a long history, in light, dark and large text
- [ ] Strings added in English and German and pushed to Loco
- [ ] `./gradlew check` passes
