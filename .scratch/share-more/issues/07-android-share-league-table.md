---
status: resolved
blocked_by: [1]
---

# 07: Android: share a League's table

**What to build:** a Share button on the League screen's table section shares an image of the whole table (League name, rank, Team, results as the screen shows them, the date drawn, and the viewer's followed Team's row marked) with a short caption. Settle the name of a League's table first: use the screen's own label and add it to `GLOSSARY.md` under Competition. The Player ranking is not part of this share. See the spec's "League table share".

**Blocked by:** 01

- [x] The name of a League's table is added to `GLOSSARY.md` (the screen's own label) and used in code, strings and analytics
- [x] `AppConfig` carries `leagueTableShareEnabled`: on for `deb` and `dev`, off for `beta` and `prod` until 15
- [x] The Share button sits where the spec puts it, shown only when the section is in its Content state (never Loading, Error or Empty); platform share icon, 48dp touch target, announced as "Share League table"
- [x] Tapping it logs `league_table_share_tapped` (catalog row in `docs/ANALYTICS.md` first) and sends a one-off event carrying the share content (ViewModel test; with the flag off the state says it can't be shared)
- [x] The image card follows the spec, drawn through the generic helper in the light style, one image whatever the content size
- [x] A short caption in the app's language names what is shared; the share text builder is tested in English and German with and without each optional part
- [x] Roborazzi previews for a small and a large table and with a marked Team row, in light, dark and large text
- [x] Strings added in English and German (entering them in Loco is left to the owner, see Comments)
- [x] `./gradlew check` passes

## Comments

- 2026-11-29: Name: **League table** (the screen's own label, German "Ligatabelle"), added to `GLOSSARY.md`; a row of it stays `Standing` in code (renaming the type would be a wide refactor). New identifiers use it: `leagueTableShareEnabled`, `LeagueTableSharing`, `LeagueTableShare`, `league_table_share_tapped`, `league_detail_table_share_*` strings.
- 2026-11-29: Flag: `AppConfig.leagueTableShareEnabled` (on for `deb` and `dev`) is bound as `LeagueTableSharing(enabled)` in `:core:di` and read by `LeagueDetailViewModel`. `LeagueDetailUiState.Content.canShare` is sharing on and at least one Team in the table, so Loading, Error and an empty table never offer it. The Share button is in the hero card's trailing slot, shown only on the League table tab. The card shows the League, the day it was drawn, every row as the screen shows it, and the Team the screen marks (`highlightTeamId`, "My Team" or "This Team") highlighted, in a `ShareImageFrame` with no QR code (no League link yet, ticket 12). The text names the League and the day.
- 2026-11-29: Loco, as in ticket 05: nothing was pushed (its bulk import ignores existing entries). The four keys `league_detail_table_share_{button_cd,subject,text,as_of}` are in the repo in en, de and my machine drafts of hr, hu, ro, tr and uk, and need entering in Loco's editor; a `loco.sh pull` must not run before that. The club module now declares `kotlinx-datetime` itself.

- 2026-11-29: Review: both reviewers asked whether the Share button, inside the hero's merged-semantics Column, keeps its own TalkBack focus stop and label. `BatIconButton` is a clickable (its own semantics node), which Compose keeps out of the parent's merge, but this was not checked on a device. Left as is; check with TalkBack when the flag is turned on (ticket 15). Other review notes (a `TableHighlight` type for `highlightTeamId` + `highlightIsMyTeam`, reusing the `_cd` string as the chooser title as the other shares do) were judged not worth the churn now.
