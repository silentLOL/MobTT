---
status: ready-for-agent
blocked_by: []
---

# 03: Skeleton primitives and section slot

## What to build

Shared skeleton building blocks in the design system on both platforms: a shimmer, plus line, block and circle placeholder shapes. The shimmer stops under Reduce Motion (iOS) and a zero animator duration scale (Android), leaving a static placeholder. A skeleton is one accessibility element announcing "Loading", with its blocks hidden. The shared section views (`SectionStateView`, `LazySectionView` and their iOS twins) take a skeleton slot that replaces the centered spinner. Pull-to-refresh and retry keep their native spinners.

## Acceptance criteria

- [ ] Shimmer and the three primitives exist on both platforms with identical naming (`Bat` prefix)
- [ ] The shimmer is off under Reduce Motion / zero animator scale
- [ ] A skeleton is announced once as "Loading" and its blocks are hidden from the accessibility tree
- [ ] `SectionStateView` and `LazySectionView` accept a skeleton slot on both platforms; existing callers keep compiling
- [ ] Previews cover the primitives and a sample section in its loading state
- [ ] `./gradlew check` and the iOS build pass
