---
status: ready-for-agent
blocked_by: [11]
---

# 14: Links site: pages and association files for the new link kinds

**What to build:** the static links site serves the same one-page fallback for `/p/`, `/l/` and `/t/`, with a "View on XTTV" link where XTTV has a page for that kind, and the association files list the new paths. Still no analytics and no cookies. See ticket 07 of Fixture sharing for the live check.

**Blocked by:** 11

- [ ] `/p/<id>`, `/l/<id>` and `/t/<id>` serve the fallback page with both store badges; no redirect on its own
- [ ] The XTTV link is built in the browser from the path for each kind that has an XTTV page; kinds without one omit it
- [ ] `assetlinks.json` and `apple-app-site-association` list the new paths
- [ ] No analytics, no cookies
