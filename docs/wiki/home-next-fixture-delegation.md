# Home next Fixture delegation

Back to [index](index.md). Follows [pull to refresh delegation](pull-to-refresh-delegation.md).

## 2026-12-05

- The user asked for the Home tab to show the next Fixture on every card, and ran `/grill-with-docs`. As of `MobTT@4926a82f` (`develop`), the pull-to-refresh work was already merged, which changed two answers mid-grilling (Refresh is the refresh path, and a Refresh fails all-or-nothing).
- The user decided, in the grilling session:
  - Team card: its own Next Fixture, or a free-week line. Club card: the earliest across its Teams, labelled with the Team name. Player card: the Player's Club's Next Fixture until lineups exist.
  - The line is a separate tap target opening the Fixture. It reuses `NextFixtureView`, with a light-on-dark variant for the hero.
  - "Upcoming" follows `GLOSSARY.md`: earliest Fixture without a result, even if its start has passed. `nextFixtureOf` changes for the Team and Club screens too.
  - Passive load: cards at once, a skeleton per line, a failed line hidden quietly. Refresh: forced reads (ADR-0016), all-or-nothing, existing snackbar.
  - One shared use case in `:domain:user` replaces `ObserveUpcomingFixturesUseCase` and `UpcomingFixtures` (unused by Home as of `4926a82f`). Android and iOS ship together.
  - No ADR. `GLOSSARY.md` gained **Next Fixture** (uncommitted at the time of writing).
- The user approved test seams: domain use case with fakes, plus the Android and Swift Home view-model tests. No screenshot tests.
- The user chose the full path: spec, tickets, then implementation with `implement-spec`, in worktrees on `feature/home-next-fixture` cut from `develop`. No push, PR or merge.
- Briefed one background subagent. Friction from the earlier delegation went into the brief: fresh worktrees lack gitignored files, and `check-conventions.sh` rejects unbraced `if`/`else`.

Sources: `GLOSSARY.md`, `docs/adr/0016-forced-refresh-bypasses-the-xttv-cache-and-fails-loudly.md`, `docs/wiki/pull-to-refresh-delegation.md`.

## Outcome

### 2026-12-05, subagent report

- The first run stopped when the session ended, with tickets 01-02 resolved and 03-04 only claimed. I resumed the same subagent.
- As of `MobTT@24791810` (local branch `feature/home-next-fixture`, cut from `4926a82f`, not pushed), tickets 01-04 had `status: resolved` and 05 (manual screen reader, font scale, contrast) was `ready-for-human`. I checked the tip, ticket statuses and a clean worktree myself.
- The subagent reported, on the merged tip: `./gradlew ktlintFormat check :androidApp:assembleDebDebug` plus both domain iOS tests passed, `ios-build.sh` succeeded, and `ios-test.sh` passed (401 tests). I did not re-run these.
- Not run: any emulator or simulator session, or a visual check at 200% font. No independent `code-review` was run; the subagent read only the Android diff.
- Deviations: Club cards read Teams and Fixtures directly, not through `GetClubOverviewUseCase`; `forceRefresh` forces only Fixture reads, and the `RefreshHomeTest` "no unforced reads" assertion was removed; commit `bf0e4a43` leaves `:domain:user` tests not compiling until `93d4ac9e`; touch target is 48pt on iOS; new overline text and strings in hr, hu, ro, tr, uk are machine-written and unreviewed; the Android hero's tap area is now its text block; a free-week line on a Club or Player card has no Team or Club prefix.
- Risks: iOS Favorite lines drop if the Favorites stream briefly emits empty; iOS hero skeleton is low contrast; iOS refresh tests may be timing-sensitive; a Club Refresh issues one forced read per Team.
- Friction: `check-conventions.sh` rejected unbraced `if`/`else` three times; the whole-tree ktlint pre-commit hook needed a stash; fresh worktrees lacked gitignored files.

### 2026-12-05, UI correction

- The user disliked the Next Fixture line inside the coloured hero card and asked to reuse the Team detail's Next Fixture component, placed right at the bottom of the hero card. I stopped an in-flight iOS simulator check of the old layout (it had reported nothing) and delegated the change.
- As of `MobTT@a184e955` (local `feature/home-next-fixture`, parent `24791810`, not pushed), the hero's Next Fixture is the shared `NextFixtureView` in a panel attached below the hero, on Android and iOS. Favorite rows were left as they were; that scope was my assumption, not the user's word.
- The subagent reported: `check`, `assembleDebDebug`, `ios-build.sh` and `ios-test.sh` (401 tests) passed. It saw the Player hero and the panel tap on the iOS simulator (iPhone 17) and on an Android emulator, the Club hero on iOS, and large Dynamic Type and 200% font scale. I did not re-run these or view the screenshots.
- Not checked on a device: iOS free week, Android Club hero, dark mode, TalkBack and VoiceOver. At the largest iOS Dynamic Type, text breaks mid-word, as it already did in the app header and hero pill.
- It noted the Debug build showed live XTTV data, not the fake directory the `run-mobtt` skill describes, and a raw `core_drilldown_association_title` key in the iOS Choose-Association sheet; neither was investigated.

### 2026-12-05, code review

- As of `MobTT@a184e955`, a review subagent (it did the Standards and Spec reviews itself and ran no builds) reported no blockers, two should-fix items, one spec risk and nits. I spot-checked the log leak and the hero tap area myself; the rest is the reviewer's reading of the code.
- Should-fix: the Android passive-load warning logs the throwable, whose message carries the XTTV URL; the hero's tap area moved from the whole card to its inner column on both platforms.
- Spec risk: with `startsAt >= now` removed and no cancelled or postponed status, an old Fixture whose result XTTV never records stays that Team's Next Fixture indefinitely. This follows the decided glossary rule.
- Other: Favorite lines are dropped and reloaded on a transient empty Favorites emission on both platforms; a Club card forced-reads each Team's Fixtures, duplicated when a Player hero's Club is also a Club Favorite; iOS hardcodes the 24 corner radius; Android and iOS differ in where the Team and Club label sits and in skeleton line count; `uppercase()` is locale-insensitive (Turkish).

### 2026-12-05, review decisions

- The user decided to fix the two should-fix review findings (the Android log leak and the shrunken hero tap area) and to accept the stale-Fixture consequence of the glossary rule: an old Fixture without a recorded result stays a Team's Next Fixture, with no staleness cutoff. The remaining review points (empty Favorites emission, duplicate forced reads, nits) were left as they are. A subagent was briefed to fix the two items on `feature/home-next-fixture`, tip `a184e955` at the time.
- As of `MobTT@fc981e44` (local `feature/home-next-fixture`, parent `a184e955`, not pushed), the subagent reported both fixes done: the Android passive-load warning no longer logs the throwable, and the hero's tap target is the whole card again on both platforms, with the Fixture panel a sibling. It reported no other leak sites, and that `check`, `ios-build.sh` and `ios-test.sh` (401 tests) passed, plus taps on the iOS simulator and an Android emulator (hero padding opens the Club or Player, panel opens the Fixture). It added no tests for either fix. I confirmed only the tip commit and a clean worktree.

### 2026-12-05, merge

- On the user's instruction I merged `feature/home-next-fixture` (tip `fc981e44`) into local `develop` with a merge commit, `MobTT@de38f107`. Nothing was pushed. I discarded my own uncommitted `GLOSSARY.md` edit first, because it was byte-identical to the branch's committed copy. The unrelated uncommitted `MobTTApp.kt` cross-fade edit in the main checkout was left alone. I did not re-run the build or tests on the merge commit.
- The feature branch and its worktree `../MobTT-wt/integration` still exist, as do `feature/home-next-fixture-03-android` and `-04-ios`.

### 2026-12-05, ticket 05

- The user said in chat that the manual check was ok and asked me to close ticket 05. I read that as Resolve, not Close (`wont-do`): I ticked its boxes, set `status: resolved` and added a dated comment that the hero-line criterion was superseded by `a184e955`. Committed as `MobTT@3f2a60bb` on local `develop`, only that file, not pushed. I did not perform the check myself.
- At that time the main checkout also held about 30 uncommitted modified files (analytics events, tab models, many view-model tests) that I did not make and did not commit.
