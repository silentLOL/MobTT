---
status: ready-for-agent
blocked_by: [1]
---

# 03: iOS: ask for a review after the Rating history is viewed

**What to build:** on iOS, a Player who opens Rating histories often enough is asked for a review through `requestReview` when they leave Player detail. See the spec's Implementation Decisions.

**Blocked by:** 01 (Review prompt policy and flag)

- [ ] The app counts a launch on cold start
- [ ] The Player detail Swift ViewModel starts a visit, reports the Rating history reaching Loaded and any Unavailable state, and reports leaving; it logs `review_prompt_requested` when the policy requests
- [ ] The root view collects the request flow through SKIE, waits about 1 second, and calls `requestReview`; going to the background in that second cancels it
- [ ] Swift test: a counted view and a clean leave request; an Unavailable visit does not
- [ ] Checked in a debug build with the flag on
- [ ] The iOS build passes (`xcodebuild`, per `docs/DEVELOPMENT.md`)

## Comments
