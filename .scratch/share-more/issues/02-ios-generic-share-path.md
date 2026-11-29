---
status: resolved
blocked_by: []
---

# 02: iOS: one share path for every share type

**What to build:** the same as ticket 01 on iOS: one share content type presented through one share-sheet view, and one generic helper that renders any card view in the light style at a fixed width with the MobTT footer and an optional QR code into an image. The Fixture share moves onto both without changing what it shares.

- [x] The share content type and share-sheet presentation exist in one shared place (`Common/Share`); the Fixture screen uses them
- [x] The generic image helper takes any card view and returns an image with the footer; the QR code is drawn only when the content has a link
- [x] The existing Fixture share image uses the helper and its previews are unchanged
- [x] No Fixture share behaviour changes: `FixtureShareTests`, `FixtureShareImageTests` and `FixtureDetailViewModelTests` pass unmodified apart from the moved types
- [x] iOS build and tests pass (`docs/DEVELOPMENT.md`)

## Comments

- 2026-11-29: iOS already had `ShareContent` and `ShareSheetView` in `Common/Share`, so the share content type and presentation needed no new type; `ShareContent.choosing(textOnly:caption:image:)` now holds the "caption with the picture, else full text" rule the Fixture screen had inline. New: `ShareImageFrame` (fixed width, light appearance, footer with logo, "Get MobTT" and an optional QR code) and `ShareImage.render(link:scale:card:)` / `ShareImage.qrCode(for:)`. The Fixture's own part is `FixtureShareCardView`; `FixtureShareImageView` and its `render` are gone, and `FixtureShareImageTests` call `ShareImage.render` (a moved type). As on Android, the link is an argument of `render`, not a field of `ShareContent`. The footer still uses `fixture_detail_share_image_get_app` (see ticket 01).
- 2026-11-29: `ios-test.sh`: 246 tests passed.
