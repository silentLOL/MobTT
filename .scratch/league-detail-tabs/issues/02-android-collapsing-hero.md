---
status: resolved
blocked_by: [1]
---

# 02: Android hero collapses, tab strip pins

## What to build

On Android the hero card scrolls out of the way as the shown page scrolls up and returns when the page is at its top, while the tab strip stays pinned. Each page scrolls on its own and keeps its position.

## Acceptance criteria

- [x] The hero shrinks before the page content scrolls, and returns when the page is at its top
- [x] The tab strip stays pinned beneath the hero
- [x] Each page keeps its own scroll state
- [x] `./gradlew check` renders the previews without a crash and passes ktlint
