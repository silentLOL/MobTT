---
status: resolved
blocked_by: [3, 4]
---

# 06: Hero Next Fixture below the card, as the Team detail element

## What to build

The hero card no longer carries the Next Fixture line inside the coloured area. The Team detail's Next Fixture view sits directly beneath it on a surface panel (hero's bottom corners square, panel carrying the bottom rounded corners), on Android and iOS. The panel is its own tap target that opens the Fixture; the hero part still opens the Player or Club. A Club or Player hero names the Team (and Club) in a caption above the shared view. The light-on-dark variant of the compact line is removed. Favorite rows keep their compact line.

## Acceptance criteria

- [x] The hero shows no Next Fixture line inside the coloured card; the shared Next Fixture view follows directly below it with no gap
- [x] The panel is one control (48dp / 48pt minimum) announced as a button that opens the Fixture; a free week is plain text; wraps at 200% font
- [x] Skeleton while loading, nothing while hidden (the hero keeps all four rounded corners)
- [x] Previews for the panel on both platforms; `./gradlew check`, `./scripts/ios-build.sh` and `./scripts/ios-test.sh` pass
