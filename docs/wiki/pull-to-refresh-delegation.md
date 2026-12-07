# Pull to refresh delegation

Back to [index](index.md).

## 2026-12-05

- The user typed `/chief-of-staff` with "swipe to reload". I read that as the pull-to-refresh spec in `.scratch/pull-to-refresh/spec.md`.
- As of `MobTT@3184acd` (`develop`), ticket 01 (forced reads in the data layer) was resolved. Tickets 02-10 were `ready-for-agent`; see `.scratch/pull-to-refresh/issues/`.
- The user decided the wiki lives in `docs/wiki/` in the repo.
- The user decided scope is tickets 02-09 (all screens, Android and iOS). Ticket 10 (manual TalkBack and VoiceOver check) was left to the user.
- The main checkout had uncommitted, unrelated edits at `3184acd` (default League tab changed to Fixtures, Settings screen redesign, `.agents/skills` churn). The subagent was told to leave them alone and work in worktrees on `feature/pull-to-refresh`, cut from `3184acd`.
- Delegated to one background subagent following `implement-spec`. It was told not to push, open a PR or merge into `develop`.

Sources: `.scratch/pull-to-refresh/spec.md`, `docs/adr/` ADR-0016, `.claude/skills/chief-of-staff/SKILL.md`.

## Outcome

### 2026-12-05, subagent report

- As of `MobTT@a996a0d4` (local branch `feature/pull-to-refresh`, cut from `3184acd`, not pushed), tickets 02-09 had `status: resolved`; ticket 10 was `ready-for-human`. I checked the log and ticket statuses myself. The verification results below are the subagent's own report, which I did not re-run.
- Subagent reported, at the merged tip before the review-fix commit: `./gradlew ktlintFormat check` passed, `ios-build.sh` succeeded, `ios-test.sh` passed (392 tests). After `a996a0d4` it re-ran `check` and `ios-build.sh`, not `ios-test.sh`.
- Not run on an emulator or simulator. Gesture, spinner placement, TalkBack and VoiceOver were unchecked.
- Code review (Standards and Spec) found no hard violations. `a996a0d4` fixed one URL leak (Android runner logged a throwable whose message carried the XTTV URL) and two naming/guard tidy-ups.
- Deviations from the tickets, awaiting the user's confirmation: League tab has no Leagues list, so spec story 18 is not literally met; Home forces Club and Team reads via a new `RefreshHomeUseCase`; the offline snackbar from a pull offers a pull-again action; Club and Player pulls force more data than the ticket named.
- Known races, accepted: League tab refresh applied after My Player changed; Rating history forced read joining a stale in-flight passive read.
- Friction: fresh worktrees lacked gitignored files (`local.properties`, `google-services.json`, `Secrets.xcconfig`, a plist, the `xcuserdata` scheme), so builds failed until copied. Four of six implementers failed `check-conventions.sh` on unbraced `if`/`else`. Merges conflicted on test fakes. The ticket-02 claim happened after work began.
- Integration worktree left at `../MobTT-ptr`. `develop` in the main checkout had moved to `c81e1de4` meanwhile.
