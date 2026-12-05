---
status: ready-for-agent
blocked_by: []
---

# 01: The Next Fixture is the earliest Fixture without a result

## What to build

The Team screen and the Club screen compute their Next Fixture in one shared place. It currently requires the Fixture to start now or later; the glossary says a Fixture is upcoming until its result is posted. Change that one place so the Next Fixture is the earliest Fixture without a result, even when its start has passed, and update the screens' tests. The time it no longer needs goes away from the use cases that carried it. No UI change: a match whose start has passed but has no result now shows as the next one instead of a free week.

## Acceptance criteria

- [ ] The shared function returns the earliest Fixture of the Team without a result, whatever its start time; a Finished Fixture never counts; a Team with none is a free week
- [ ] The Team detail and Club overview use cases no longer take or use a clock for this, and their Koin registrations still resolve
- [ ] Team detail and Club overview tests cover a past-start Fixture without a result being the next one, and a Finished one being ignored
- [ ] The function is public so the user domain can reuse it
- [ ] `./gradlew ktlintFormat check` and the shared tests for `:domain:club` pass on Android host and iOS simulator targets
