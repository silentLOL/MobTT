# Links site

The static site for the links domain (ADR-0011). It is deployed by hand (ticket 07 of Fixture sharing); this folder is what goes on the host.

- `link.html`: the one page every link serves when the app does not take it: logo, pitch, both store buttons, and a "View on XTTV" link for the kinds that have an XTTV page (only Fixtures so far, see `xttvPages` in the page). It never redirects, and has no analytics and no cookies.
- `.well-known/assetlinks.json` and `.well-known/apple-app-site-association`: the association files for `prod`, `beta` and `dev`. `deb` builds are not verified. Serve both as `application/json`, with no redirect and no file extension on the Apple one.

## Host setup

`.htaccess` does this on Apache (most FTP hosts; on nginx, add the same rewrite and a `default_type application/json` for the Apple file). `_redirects` and `_headers` do it on Netlify and Cloudflare Pages (both read them); on another host, set the equivalent. Rewrite `/f/*`, `/p/*`, `/l/*` and `/t/*` to `/link.html` with status 200 (a rewrite, not a redirect, so the path stays in the address bar for the page to read). `/c/*` stays reserved for Club links and is not served yet.

## Before it goes live

Replace the placeholders: the three release SHA-256 fingerprints in `assetlinks.json`, the Apple Team ID in the association file (`TEAM_ID` in `iosApp/Configuration/Config.xcconfig`), and the two store links in `link.html` once the listings are public. Add a kind's XTTV page to `xttvPages` once its URL is checked.

`og:image` should become an absolute URL (`https://<links-domain>/logo.png`) when the domain is named, as link previews need one.

The planned host is `mobttlinks.stefanirndorfer.at`. Set it in `AppConfig.linksHost`, `manifestPlaceholders["linksHost"]` and `LINKS_HOST` only after the site is live and `assetlinks.json` is filled in, or shares will link to a dead page.

Check before deploying: `grep -rn "REPLACE_WITH\|id0000000000" links-site` must print nothing.
