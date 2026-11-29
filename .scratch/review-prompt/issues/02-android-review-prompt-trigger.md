---
status: ready-for-agent
blocked_by: [1]
---

# 02: Android: ask for a review after the Rating history is viewed

**What to build:** on Android, a Player who opens Rating histories often enough is asked for a review through the Play In-App Review when they leave Player detail. See the spec's Implementation Decisions.

**Blocked by:** 01 (Review prompt policy and flag)

- [ ] The app counts a launch on cold start
- [ ] The Player detail ViewModel starts a visit, reports the Rating history reaching Loaded and any Unavailable state, and reports leaving; it logs `review_prompt_requested` when the policy requests
- [ ] The main Activity collects the request flow, waits about 1 second, and launches the Play In-App Review; going to the background in that second cancels it
- [ ] No `Context` reaches a ViewModel; the platform call is a private `Context` extension in the shell
- [ ] ViewModel test: a counted view and a clean leave request; an Unavailable visit does not
- [ ] Checked with `FakeReviewManager` on a build with the flag on
- [ ] `./gradlew check` passes

## Comments
