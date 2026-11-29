---
status: resolved
blocked_by: []
---

# 01: Android: one share path for every share type

**What to build:** on Android, a share is one small content type (subject, text, optional link, optional image) opened through one shared chooser helper, and image shares are drawn by one generic helper that takes a card view, renders it in the light theme at a fixed width, adds the MobTT footer (logo, "Get MobTT", QR code only when a link exists) and returns a PNG. The Fixture share moves onto both without changing what it shares. See the spec's "One share path" decisions.

- [x] The share content type and the chooser helper exist in one shared place; the Fixture screen starts its chooser through them, still from a private `Context` extension in the Screen (§11), the ViewModel holding no `Context`
- [x] The generic image helper takes any card composable and returns a PNG with the footer; the QR code is drawn only when the content has a link
- [x] The existing Fixture share image uses the helper and its Roborazzi previews are unchanged (light, dark, large text, 16 Matches, without link)
- [x] No Fixture share behaviour changes: `FixtureShareTest` and `FixtureDetailViewModelTest` pass unmodified apart from the moved types
- [x] ADR note or short ADR if the content type changes an established pattern (`docs/adr/`)
- [x] `./gradlew check` passes

## Comments

- 2026-11-29: The share path lives in `:android:core:ui` (`core.ui.share`): `ShareContent(subject, text)`, `Context.share(textOnly, withImage, image, chooserTitle)`, `ShareImageFrame` (fixed width, background, footer with logo, "Get MobTT" and an optional QR code), and `ShareImageCapture` (draws the card out of sight in the light theme and records it). The link is an argument of `ShareImageCapture` (for the QR code), not a field of `ShareContent`: a link already ends the text its builder produces, and a field would break the equality `FixtureShareTest` asserts. The FileProvider moved to core:ui (authority `<applicationId>.share`, cache folder `share/`), and zxing moved with `qrCode`.
- 2026-11-29: No ADR: the content type is a two-field data class and does not change an established pattern. The footer still uses the string key `fixture_detail_share_image_get_app`; renaming it to a generic key needs a Loco push, so ticket 05 or later can do it when a second type needs the footer text in its own words.
