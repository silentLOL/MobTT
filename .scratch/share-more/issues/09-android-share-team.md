---
status: resolved
blocked_by: [1]
---

# 09: Android: share a Team's details

**What to build:** a Share button in the Team hero card's trailing slot shares an image of the Team (name, Club, League, its place when known, its next Fixture when there is one; absent parts left out) with a short caption. See the spec's "Team share".

**Blocked by:** 01

- [x] `AppConfig` carries `teamShareEnabled`: on for `deb` and `dev`, off for `beta` and `prod` until 15
- [x] The Share button sits where the spec puts it, shown only when the section is in its Content state (never Loading, Error or Empty); platform share icon, 48dp touch target, announced as "Share Team"
- [x] Tapping it logs `team_share_tapped` (catalog row in `docs/ANALYTICS.md` first) and sends a one-off event carrying the share content (ViewModel test; with the flag off the state says it can't be shared)
- [x] The image card follows the spec, drawn through the generic helper in the light style, one image whatever the content size
- [x] A short caption in the app's language names what is shared; the share text builder is tested in English and German with and without each optional part
- [x] Roborazzi previews with and without a next Fixture and without a place, in light, dark and large text
- [x] Strings added in English and German (entering them in Loco is left to the owner, see Comments)
- [x] `./gradlew check` passes

## Comments

- 2026-11-29: Flag: `AppConfig.teamShareEnabled` (on for `deb` and `dev`) is bound as `TeamSharing(enabled)` in `:core:di` and read by `TeamDetailViewModel`. `TeamDetailUiState.Content.canShare` is true only when sharing is on, so Loading and Error never offer it. The Share button is a `BatIconButton` in the hero pill row's trailing slot, with end padding so it sits left of the Favorite button. The card (`TeamShareCard`, in a `ShareImageFrame` with no QR code: no Team link yet, ticket 12) shows name, Club, League, the place and the next Scheduled Fixture, each left out when absent. A place only exists with its League, so it is drawn inside the League block. The caption is the Team, Club and League when known.
- 2026-11-29: Loco, as in tickets 05 and 07: nothing was pushed. The four keys `team_detail_share_{button_cd,subject,text,text_league}` are in the repo in en, de and my machine drafts of hr, hu, ro, tr and uk, and need entering in Loco's editor; a `loco.sh pull` must not run before that.
- 2026-11-29: Review: the pill row moved out of the hero's merged-semantics Column so the Share button keeps its own TalkBack stop; check with TalkBack when the flags are turned on (ticket 15). Not changed, judged not worth the churn: a `TeamShare.from(detail)` factory for the three constructions, `canShare` being an alias of `shareEnabled` (mirrors the other shares), the `View` suffix on `TeamShareCard` (the other share cards have none), previews data in the view file.
