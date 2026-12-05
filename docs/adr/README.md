# Architecture Decision Records

This directory holds the MobTT architecture decision log. See
[ADR-0001](0001-record-architecture-decisions.md) for why we keep ADRs and how
the process works. New records start from [template.md](template.md).

`CLAUDE.md` / `README.md` describe **how the system works today**; ADRs record
**why we chose it**. When an ADR supersedes prose in those files, the prose
should link here instead of duplicating the rationale.

## Index

| ADR | Title | Status |
|-----|-------|--------|
| [0001](0001-record-architecture-decisions.md) | Record architecture decisions | Accepted |
| [0002](0002-shared-domain-library-with-native-presentation.md) | Shared Domain Library with native presentation | Accepted |
| [0003](0003-android-design-system-module.md) | Android design system as a pure, domain-free module with semantic tokens | Accepted |
| [0006](0006-app-config-from-platform-build-environment.md) | `AppConfig` supplied by each platform's build environment | Accepted |
| [0005](0005-android-shell-navigation-and-fake-directory.md) | Android shell navigation contracts and a debug-only fake directory | Accepted |
| [0007](0007-xttv-backed-repositories-in-core-xttv.md) | XTTV-backed repositories live in `:core:xttv`; the fake directory stays for `deb` | Accepted |
| [0008](0008-xttv-hosts-per-association-and-id-strategy.md) | One XTTV host per Association, and plain string IDs | Accepted |
| [0009](0009-native-firebase-behind-interfaces-with-opt-in-consent.md) | Native Firebase behind interfaces, opt-in consent, no advertising IDs | Proposed |
| [0010](0010-ratings-central-history-behind-a-release-flag.md) | Ratings Central history export as a second data source, off in release builds until permitted | Accepted |
| [0011](0011-fixture-links-on-our-own-self-hosted-domain.md) | Fixture links on our own domain, self-hosted | Proposed |
| [0012](0012-settings-as-a-pushed-destination.md) | Settings as a pushed destination on Android | Accepted |
| [0013](0013-review-prompt-after-rating-history-views.md) | Ask for an app review after a Player has viewed the Rating history often enough | Accepted |
| [0014](0014-settings-reuses-the-choose-flows.md) | Settings reuses the choose flows for My Player and My Club | Accepted |
| [0015](0015-app-scoped-snackbar-controller.md) | One app-scoped controller shows every snackbar | Accepted |
| [0016](0016-forced-refresh-bypasses-the-xttv-cache-and-fails-loudly.md) | A forced refresh bypasses the XTTV cache and fails loudly | Accepted |
