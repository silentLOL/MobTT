---
status: resolved
blocked_by: [11]
---

# 14: Links site: pages and association files for the new link kinds

**What to build:** the static links site serves the same one-page fallback for `/p/`, `/l/` and `/t/`, with a "View on XTTV" link where XTTV has a page for that kind, and the association files list the new paths. Still no analytics and no cookies. See ticket 07 of Fixture sharing for the live check.

**Blocked by:** 11

- [x] `/p/<id>`, `/l/<id>` and `/t/<id>` serve the fallback page with both store badges; no redirect on its own
- [x] The XTTV link is built in the browser from the path for each kind that has an XTTV page; kinds without one omit it
- [x] `assetlinks.json` and `apple-app-site-association` list the new paths
- [x] No analytics, no cookies

## Comments

- 2026-11-29: The links site did not exist in the repo (ticket 07 of Fixture sharing, a human step, builds and deploys it), so this ticket adds its files in `links-site/` for all four kinds: `link.html` (one page for `/f/`, `/p/`, `/l/` and `/t/`, with both store buttons, no redirect, no analytics, no cookies, a generic `og:` preview), `.well-known/assetlinks.json` (prod, beta, dev) and `.well-known/apple-app-site-association` (the four path prefixes). The host must rewrite the four prefixes to `link.html` (README). Checked locally in the browser with a rewriting test server: all four prefixes serve the page, the XTTV link is built from the path, and no cookie is set.
- 2026-11-29: The XTTV link is built in the browser from a per-kind table (`xttvPages`). Only Fixtures have an entry: no XTTV page URL for a Player, League or Team has been verified, so those kinds show no XTTV link, as the ticket allows. Adding one is a one-line entry once its URL is checked.
- 2026-11-29: Left for ticket 07 (human): the release SHA-256 fingerprints, the Apple Team ID, the real store links (the "badges" are plain text buttons until the listings and badge artwork exist), an absolute `og:image` URL, the host's rewrite rule, and the live checks (Digital Asset Links tester, Apple's validator, `pm get-app-links`, a link tapped in WhatsApp). Ticket 07's checklist is unchanged; it now deploys the `links-site/` folder.
- 2026-11-29: Review: no hard violations. Judgement calls left as is: the app id and kind letters repeat across the page, the association files and the README; an unnamed regex group; a `xttvPages` table with one entry; the XTTV link is below a 44px target as inline text; no CSP or security headers (a host setting).
