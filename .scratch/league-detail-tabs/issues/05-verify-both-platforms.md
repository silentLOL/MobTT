---
status: resolved
blocked_by: [2, 4]
---

# 05: Check both platforms by hand

## What to build

A person runs both apps and checks what no automated test covers: the swipe between pages, the collapsing hero, and per-page scroll position, at normal and 200% text, in light and dark mode.

## Acceptance criteria

- [x] Android: swiping and tapping change page; the hero collapses and returns; each page keeps its scroll position
- [x] iOS: the same, and the hero does not jump badly when switching between pages scrolled to different depths
- [x] At 200% text no tab label is cut off on either platform
- [x] The new `league_detail_tab_selected` event appears in Firebase DebugView with the right `tab`
- [x] `./gradlew check` passes once the unrelated `domain/review-prompt` failures are fixed
