---
---

# Sharing More: Venue Map Link and Image Shares for Ratings, Tables and Teams

## Problem Statement

Sharing a Fixture is built (see `.scratch/fixture-sharing`), but two things are missing and one gap is wide open.

1. A fan who shares an upcoming Fixture mostly wants to say *where* it is. The shared text has the Venue's name and address, but whether the receiving app turns that into something tappable is up to the messenger, and a Venue name plus a partial address is exactly what messengers fail to linkify.
2. A Player's Rating history is the thing Players are proudest of and most likely to show their club, and today they can only screenshot the screen. The same goes for a League's table and for a Team's details. Each screenshot carries no MobTT branding and nothing to tap.
3. The Fixture share was built for one screen. Each further share type, built the same way, would copy its own sheet, image rendering, QR code and analytics.

## Solution

1. **Venue map link.** The text shared for a Scheduled Fixture ends its location lines with a maps link, so one tap in the chat shows the hall in a maps app. A Finished Fixture does not get one, since nobody travels to a played Fixture.
2. **Share a Player's Rating history.** The Player screen gets a Share button on its Rating history section. It shares an image of the Rating history chart, drawn in MobTT's light style with the Player's name, current Rating with its Deviation and the date range, and a footer with the MobTT logo and "Get MobTT". The text is a short caption.
3. **Share a League's table.** The League screen gets a Share button. It shares an image of the table (Teams ordered by rank with their results) in the same style and footer, with a short caption.
4. **Share a Team's details.** The Team screen gets a Share button. It shares an image of the Team card (Club, League, the Team's place and its next Fixture) with a short caption.
5. **One share path.** All share types, the Fixture included, use the same small contract: a subject, a text, an optional Fixture link or other link, and an optional image. A new share type is a card view plus a text builder; the share sheet, image rendering, QR code, footer and analytics are not rebuilt.

Until a link exists for a share type, its image carries "Get MobTT" and no QR code, and its text ends after its last detail, as the Fixture share does while `AppConfig.linksHost` is null. Links for Player, League and Team (`/p/`, `/l/` and `/t/`, reserved in ADR-0011) are a second step of this feature; the image shares do not wait for them.

Each share type is switched on by its own flag in `AppConfig`, on for `deb` and `dev` and off for `beta` and `prod` until the store listings are public, like `fixtureSharingEnabled`.

## User Stories

### The Venue map link

1. As a fan, I want a map link in the shared text of an upcoming Fixture, so that my team can tap straight to the hall
2. As a fan, I want the map link to open the Venue in whichever maps app the recipient uses, so that it works on any phone
3. As a fan, I want the map link to use the Venue's name and every address part XTTV gives, so that it finds the same place the Fixture screen's directions find
4. As a fan, I want no map link when XTTV gives neither a Venue name nor any address part, so that the link never points at nothing
5. As a fan sharing a Finished Fixture, I want no map link, so that the text stays about the result
6. As a fan, I want the map link on its own line below the address, so that it is easy to tap in a chat
7. As a fan, I want the map link to appear in the text when the image is attached too, so that the location stays tappable when only the image's QR code would otherwise be there

### Sharing a Player's Rating history

8. As a Player, I want a Share button on my Rating history, so that I can show my club how my Rating has moved
9. As a Player, I want the shared image to show the same chart I see on screen, so that nothing is left out or invented
10. As a Player, I want the image to name the Player, the current Rating with its Deviation and the date range, so that the chart makes sense to someone who never saw the app
11. As a Player, I want the image always in MobTT's light style, so that every recipient sees it the same way
12. As a Player, I want the share to be one image whatever the chart's range, so that it does not get cut off
13. As a Player with no Rating history, I want no Share button, so that I cannot share an empty chart
14. As a Player whose Rating history is still loading or failed to load, I want no Share button, so that nothing half-drawn leaves the app
15. As a fan, I want to share another Player's Rating history, so that I can post a teammate's progress
16. As a fan, I want the text to be a short caption naming the Player and their Rating, so that the message reads on its own in a chat that drops images
17. As a Player, I want the image to carry the MobTT logo and "Get MobTT", so that the people I show it to know where it came from
18. As a Player who declined Usage Consent, I want the share to still work and nothing about it collected, so that my choice holds

### Sharing a League's table

19. As a fan, I want a Share button on a League's table, so that I can show my club where its Teams stand
20. As a fan, I want the image to show every Team in the League's table with its rank and results, so that the whole table is in the picture
21. As a fan, I want my own Team's row marked in the image when I follow it, so that it stands out
22. As a fan, I want the League's name and the date the table was drawn on the image, so that nobody mistakes an old table for today's
23. As a fan, I want a League of any size to stay one tall image, so that nothing is cut off
24. As a fan, I want the text to be a short caption naming the League, so that the message reads on its own
25. As a fan, I want no Share button while the table is loading, empty or failed, so that I cannot share nothing

### Sharing a Team's details

26. As a fan, I want a Share button on a Team's screen, so that I can tell others about a Team I follow
27. As a fan, I want the image to show the Team's name, its Club, its League and its place, so that it identifies the Team
28. As a fan, I want the image to show the Team's next Fixture when there is one, so that people know when it plays next
29. As a fan, I want the image to leave out any part XTTV doesn't give, so that no blank placeholder appears
30. As a fan, I want the text to be a short caption naming the Team and League, so that the message reads on its own

### The one share path

31. As a fan, I want every Share button to look and behave the same, so that I only learn it once
32. As a fan, I want every share to open the system share sheet, so that I can send it to whichever app I use
33. As a fan, I want every image shared as PNG, so that chats show it sharply
34. As a fan, I want every image to keep MobTT's footer in the same place, so that the brand is recognisable
35. As a fan, I want every share text in the app's language, so that it reads naturally to my club
36. As a fan with the larger text setting, I want every Share button to stay usable, so that I can share like everyone else
37. As a screen reader user, I want each Share button announced with what it shares, e.g. "Share Rating history", so that I know what it does
38. As a fan, I want every Share button at least 48dp on Android and 44pt on iOS, so that I don't hit a neighbouring control
39. As a fan, I want the Share buttons visible in light and dark mode, so that I can see them

### Links for Player, League and Team (second step)

40. As a recipient with MobTT installed, I want a Player, League or Team link to open that screen in the app, so that I see the live data
41. As a recipient without MobTT, I want the same links to open the MobTT page with the store badges, so that I can decide to install
42. As a recipient without MobTT, I want that page to offer the matching page on XTTV where one exists, so that I can still see the data
43. As a fan, I want the QR code on each image to open the matching screen once its link exists, so that a picture alone is enough
44. As a recipient, I want Back from a screen opened by link to go to Home, so that I land somewhere familiar
45. As a recipient who has not finished onboarding, I want the screen to open anyway, so that the link does what it promised

### Release and measurement

46. As the app owner, I want each share type behind its own flag, so that I can turn them on one at a time
47. As the app owner, I want to know how often each type is shared, so that I can see which ones are used
48. As the app owner, I want to know how often the app is opened from each kind of link, closed or already running, so that I can see whether shares bring people in
49. As a user who declined Usage Consent, I want none of these events collected, so that my choice holds for sharing too
50. As the app owner, I want the static site still free of analytics and cookies, so that recipients aren't tracked for opening a friend's link

## Implementation Decisions

### Venue map link

- The Scheduled Fixture's share text gets one extra line after the address: a maps web link built from the same search text the Fixture screen's directions use (the Venue's name first, then every address part XTTV gives, joined with ", "). It is a plain `https://` link that works on Android and iOS, so the same builder text serves both platforms.
- Finished Fixtures never get the line. With neither a Venue name nor an address part there is no line.
- The shortened caption used with the image keeps the line for a Scheduled Fixture, since a recipient who only sees the caption still needs the location. The existing rule that the caption is the pairing, the score or kickoff, and the Fixture link gains this one line.
- This reverses one point in the venue-directions spec, which put a maps link in the share out of scope on the assumption that messengers linkify addresses themselves. Record the reason in ADR form only if that assumption turns out to hold for some messengers; a short note in the existing ADR for Fixture sharing is enough otherwise.

### One share path

- A share is described by a small content type with four parts: subject, text, optional link and optional image. The Fixture share is the first user. It moves onto it without changing what it shares.
- Android: one shared place starts the `ACTION_SEND` chooser from a share content (text, subject, image through the existing `FileProvider`). iOS: one shared view presents the system share sheet from a share content. Screens keep doing this through their one-off event, as today (the ViewModel holds no `Context`).
- Image rendering becomes one generic helper per platform: it takes a card view, draws it in the light theme at a fixed width, adds the footer (logo, "Get MobTT", and a QR code only when a link exists) and returns a PNG. Each share type supplies only its card view. The existing Fixture image is moved onto it.
- Analytics: one catalog row per type, `<type>_share_tapped`, with `status` where it applies, written to `docs/ANALYTICS.md` first. The existing `fixture_share_tapped` keeps its name.
- Strings: each Share button's label and each caption are added in English and German and pushed to Loco, as for the Fixture.
- Flags: `ratingHistoryShareEnabled`, `leagueTableShareEnabled` and `teamShareEnabled` in `AppConfig`, all on for `deb` and `dev`, off for `beta` and `prod`. `ratingHistoryEnabled` must also be on for the Rating history share to show.

### Rating history share

- The Share button sits in the header of the Rating history section on the Player screen on both platforms. It shows only when the section is in its Content state, so Loading, Error and Empty never show it.
- The card contains the Player's name, the current Rating with its Deviation, the date range and the same chart that is drawn on screen, redrawn for the card in the light theme at a fixed width. The caption is the Player's name and Rating.
- Ratings Central data is public; no extra privacy decision is needed, and no Rating is shown that the screen does not show.

### League table share

- The Share button sits on the League screen's table section, shown only when the table is in its Content state with at least one Team.
- The card contains the League's name, the table (rank, Team, results as the screen shows them) in rank order, the date it was drawn and, when the viewer follows a Team in this League, that Team's row marked. A table of any size is one tall image.
- The card does not carry the Player ranking. That is a separate section with its own lazy loading and can follow as its own share.

### Team share

- The Share button sits on the Team hero card using the existing trailing-action slot added for the Fixture.
- The card contains the Team's name, Club, League, its place when known, and its next Fixture when there is one. Any part XTTV doesn't give is left out.

### Links for Player, League and Team (second step)

- The shared Fixture link piece in the club domain grows to build and read `/p/`, `/l/` and `/t/` links, with the same rules: another host, a reserved prefix it doesn't handle, a missing or empty id, extra path segments and a non-https URL read as "not a link of this kind". The domain stays unnamed, `AppConfig.linksHost` stays null until it is, and nothing here depends on it.
- The links site's one page gets matching "View on XTTV" targets for each kind where XTTV has a page. Association files list the new paths.
- Each platform opens a link of each kind the way it opens a Fixture link: Home with the screen on top, before onboarding is done, and a URL that isn't a link of that kind is ignored. The shell logs one opening event per kind with cold start or already running, catalogued first.
- This step is shipped as its own tickets after the image shares. Image shares work without it.

## Testing Decisions

A good test drives a module through its public interface with fake data and checks what a caller sees: the state, the one-off events, the analytics, or the text produced. It doesn't check internal calls, private state or call order. No test calls XTTV, Ratings Central or the links domain.

The seams, following the Fixture share's:

1. **ViewModels on both platforms (fake use cases, recording analytics).** For the Fixture, Player (Rating history), League and Team screens: tapping Share sends the one-off event carrying the share content and logs the matching analytics event; with the flag off, or with the section not in Content, the state says it can't be shared. Prior art: `FixtureDetailViewModelTest` (Android), `FixtureDetailViewModelTests` (iOS), `RecordingAnalyticsTracker` on each platform.
2. **Share text builders, native, one per platform.** For each type, the subject, text and caption in English and German; with and without each optional part; for the Fixture, the map link for a Scheduled Fixture (full address, name only, city only, none) and its absence for a Finished one. The Android tests read real string resources through Robolectric. Prior art: `FixtureShareTest` and `FixtureShareTests`.
3. **Shared Kotlin link piece (`commonTest`)**, only in the second step: ids to URLs and back for `/p/`, `/l/`, `/t/`, and every "not a link" case. Prior art: the Fixture link tests in the club domain.
4. **Screenshots (Roborazzi preview scanning on Android; previews on iOS).** Each card in light, dark and large text; the Rating history card with a short and a long history; the League table card with a small and a large table and with a marked Team row; the Team card with and without a next Fixture; each footer with and without a QR code. Prior art: the Fixture share image previews.
5. **Manual only.** The share sheet in WhatsApp, Signal, mail and SMS on both platforms, scanning a QR code from a shared image, and tapping the map link in each messenger on both platforms.

## Out of Scope

- Adding a Fixture to the calendar (`.ics` or the calendar app's insert action). It deserves its own feature: it needs calendar handling on each platform and a decision on reminders.
- Sharing the Player ranking, a Club, a Match, or a Player's profile. Their URL prefixes are reserved only where ADR-0011 reserves them.
- Deferred deep links and install attribution (ADR-0011).
- Analytics, cookies or any tracking on the static site.
- Tracking whether a share was actually sent.
- An inline map in the app.
- Choosing or registering the links domain (ticket 01 of the Fixture sharing feature).
- Turning the flags on at store launch (the same human step as ticket 10 of the Fixture sharing feature, now for each flag).

## Further Notes

- **Vocabulary:** the glossary has no term for a League's table, only for the Player ranking. Settle one name (the screen's own label) and add it to `GLOSSARY.md` under Competition before the League table ticket is written, so the code, strings and analytics agree. "Fixture link" in the Sharing section is joined by a short definition of the Player, League and Team links when the second step starts.
- **Order of work:** the shared share path first (it changes the Fixture share, so it needs the Fixture's tests green), then the Venue map link, then Rating history, League table and Team in that order, then the links second step. The Rating history share is the most likely to be used and the best test of the generic path.
- **Existing blockers:** the Fixture sharing feature's tickets 01, 07 and 10 (domain, links site, store launch flag) stay with the human. This feature adds no new human step except turning its own flags on at launch.
