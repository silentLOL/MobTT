---
status: resolved
blocked_by: []
---

# 03: Skeleton primitives and section slot

## What to build

Shared skeleton building blocks in the design system on both platforms: a shimmer, plus line, block and circle placeholder shapes. The shimmer stops under Reduce Motion (iOS) and a zero animator duration scale (Android), leaving a static placeholder. A skeleton is one accessibility element announcing "Loading", with its blocks hidden. The shared section views (`SectionStateView`, `LazySectionView` and their iOS twins) take a skeleton slot that replaces the centered spinner. Pull-to-refresh and retry keep their native spinners.

## Acceptance criteria

- [x] Shimmer and the three primitives exist on both platforms with identical naming (`Bat` prefix)
- [x] The shimmer is off under Reduce Motion / zero animator scale
- [x] A skeleton is announced once as "Loading" and its blocks are hidden from the accessibility tree
- [x] `SectionStateView` and `LazySectionView` accept a skeleton slot on both platforms; existing callers keep compiling
- [x] Previews cover the primitives and a sample section in its loading state
- [x] `./gradlew check` and the iOS build pass

## Comments

- 2026-11-29: Screens that bring their own skeleton (tickets 04 to 07) must wrap it in `BatSkeleton` / `BatSkeletonView` with the section's `loadingLabel`; the slot ignores the label when a custom skeleton is passed. The Android animator-scale check and the iOS Reduce Motion check are read once when a skeleton appears, so a setting changed while one is on screen takes effect on the next. The remaining screen-level spinners stay until their own tickets.
