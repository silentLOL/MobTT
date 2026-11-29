---
status: ready-for-agent
blocked_by: [1]
---

# 09: Android: share a Team's details

**What to build:** a Share button in the Team hero card's trailing slot shares an image of the Team (name, Club, League, its place when known, its next Fixture when there is one; absent parts left out) with a short caption. See the spec's "Team share".

**Blocked by:** 01

- [ ] `AppConfig` carries `teamShareEnabled`: on for `deb` and `dev`, off for `beta` and `prod` until 15
- [ ] The Share button sits where the spec puts it, shown only when the section is in its Content state (never Loading, Error or Empty); platform share icon, 48dp touch target, announced as "Share Team"
- [ ] Tapping it logs `team_share_tapped` (catalog row in `docs/ANALYTICS.md` first) and sends a one-off event carrying the share content (ViewModel test; with the flag off the state says it can't be shared)
- [ ] The image card follows the spec, drawn through the generic helper in the light style, one image whatever the content size
- [ ] A short caption in the app's language names what is shared; the share text builder is tested in English and German with and without each optional part
- [ ] Roborazzi previews with and without a next Fixture and without a place, in light, dark and large text
- [ ] Strings added in English and German and pushed to Loco
- [ ] `./gradlew check` passes
