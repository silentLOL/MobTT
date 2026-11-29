---
status: ready-for-agent
blocked_by: []
---

# 02: iOS: one share path for every share type

**What to build:** the same as ticket 01 on iOS: one share content type presented through one share-sheet view, and one generic helper that renders any card view in the light style at a fixed width with the MobTT footer and an optional QR code into an image. The Fixture share moves onto both without changing what it shares.

- [ ] The share content type and share-sheet presentation exist in one shared place (`Common/Share`); the Fixture screen uses them
- [ ] The generic image helper takes any card view and returns an image with the footer; the QR code is drawn only when the content has a link
- [ ] The existing Fixture share image uses the helper and its previews are unchanged
- [ ] No Fixture share behaviour changes: `FixtureShareTests`, `FixtureShareImageTests` and `FixtureDetailViewModelTests` pass unmodified apart from the moved types
- [ ] iOS build and tests pass (`docs/DEVELOPMENT.md`)
