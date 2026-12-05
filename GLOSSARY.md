# MobTT Domain

MobTT lets Austrian table tennis players and fans follow clubs, teams, players and league fixtures, using data published by XTTV. Terms below are named in English in code; the German name used by the sport is given in each definition.

## Language

### Organisation

**Association**:
A regional or national governing body that runs leagues (German: Verband), e.g. WTTV or the ÖTTV Bundesligen. It has a full name and a short code (OÖTTV), which XTTV supplies; compact labels use the code. A Club belongs to exactly one Association.
_Avoid_: Federation, region, Landesverband

**Club**:
A table tennis organisation that fields Teams and has Players (German: Verein).
_Avoid_: Verein, organisation

**Team**:
A squad a Club enters into a League (German: Mannschaft), e.g. "TTC Olympic 1".
_Avoid_: Mannschaft, side, squad

**League**:
A competition in which Teams play Fixtures against each other (German: Liga), e.g. "1. Landesliga Herren".
_Avoid_: Liga, division, championship

**Player**:
A registered person who plays for exactly one Club (German: Spieler). A Player can be listed in several of that Club's Teams.
_Avoid_: Spieler, athlete, member

### Competition

**Fixture**:
The scheduled encounter between two Teams in a League (German: Begegnung), made up of Matches. Its score counts Matches won, e.g. 4:2.
_Avoid_: Begegnung, game, encounter, event

**Upcoming Fixture** / **Played Fixture**:
A Fixture is played once its result is posted, and upcoming until then, so one whose start has passed without a result is still upcoming. The League screen lists them apart: upcoming soonest first, played latest first.

**Next Fixture**:
The earliest Upcoming Fixture of a Team, shown on Home beside that Team. A Team with none has a free week. For a Club it is the earliest across the Club's Teams, and for a Player it is that of the lowest Team (the one the Club lists last) whose lineup names the Player, or the Club's when none does.
_Avoid_: Upcoming game, next game, next encounter

**Match**:
A single game inside a Fixture, between individual Players or doubles pairs (German: Einzelspiel or Doppel). Its score counts Sets won, e.g. 3:1.
_Avoid_: Spiel, game

**Venue**:
The place where a Fixture is played (German: Spiellokal), given by a name such as "Sporthalle Hagenberg" and a postal address. Either can be missing or partial, e.g. only a city.
_Avoid_: Location, hall, place, Spielort

**League table**:
A League's Teams ordered by position, with the Fixtures each has played and its points (German: Ligatabelle). One row of it is a Standing in code. The Player ranking is a different list.
_Avoid_: Standings, table position, Tabelle, ranking

**Player ranking**:
A League's Players ordered by rank, with their Team and matches won and lost (German: Einzelrangliste). Players below the League's minimum number of games are listed without a rank.
_Avoid_: Einzelrangliste, single standings, player table

**Set**:
One played segment of a Match, won by reaching the points target with a margin (German: Satz), e.g. 11:8.
_Avoid_: Satz, game, round

### Sharing

**Fixture link**:
A web address for one Fixture that anyone can open: it shows the Fixture in MobTT when the app is installed, and leads to the app stores otherwise.
_Avoid_: Deep link, share link, dynamic link, universal link

**Player link**, **League link**, **Team link**:
The same kind of web address as a Fixture link, for one Player, League or Team. Each shows that screen in MobTT when the app is installed, and leads to the app stores otherwise.
_Avoid_: Deep link, share link, dynamic link, universal link

### Rating

**Ratings Central**:
The external rating system that estimates every Player's playing strength from their results. XTTV links each Player to their entry there.
_Avoid_: RC, rating site

**Rating**:
A Player's estimated playing strength according to Ratings Central, given as points with a Deviation, e.g. 519 ±87.
_Avoid_: RC points, TTR, QTTR, PTR, Elo

**Deviation**:
How uncertain a Rating is, shown as ±. The true playing strength lies within one Deviation of the Rating about two times in three.
_Avoid_: StDev, standard deviation, error, tolerance

**Rating update**:
One processing of a Player's results by Ratings Central, which moves their Rating; usually one per week of play.
_Avoid_: Event, rating period

**Rating history**:
A Player's Rating and Deviation after each Rating update, over time.
_Avoid_: Rating graph, RC graph, history graph

### The user

**My Player**:
The one Player the user chooses to follow as themselves. Their Club and Association are derived from it.
_Avoid_: Active player, profile, account

**My Teams**:
The Teams whose lineup names My Player. Their Leagues fill the League tab.
_Avoid_: My League, home team

**My Club**:
The Club the user follows when they have no Player to choose. Their Association is derived from it.
_Avoid_: Home club, Stammverein

**Favorite**:
A Player, Team or Club the user has bookmarked for quick access. Independent of My Player and My Club. A Player is added by finding them the same way My Player is chosen.
_Avoid_: Bookmark, pin, Quick Link

**Usage Consent**:
The user's answer to whether anonymous usage statistics and crash reports may be collected. It is unanswered until the user chooses, then allowed or declined; nothing is collected unless it is allowed. Independent of My Player and My Club.
_Avoid_: Tracking permission, analytics opt-in, privacy setting

### Data

**Refresh**:
The user asking a screen for newer data, by pulling it down. It reads the data the screen shows from XTTV again, skipping the cache, keeps the old content on screen meanwhile, and says so when it fails. A Refresh is the user's own request. A Retry is the button after a first load failed, and a load that runs by itself is neither.
_Avoid_: Reload, sync, update, Retry

### Feedback

**Review prompt**:
The operating system's own request to rate the app on the App Store or Google Play. MobTT asks for it, rarely, after a Player has found the Rating history useful; the system decides whether to show it, and the app is never told whether the user rated. Not the same as a Rating, which is a Player's playing strength.
_Avoid_: Rate us popup, rating dialog, store rating

## XTTV terms

XTTV, the source of our data, names some things differently. Our terms above stay canonical; XTTV's words appear only where we read its data.

| XTTV term | Our term |
|-----------|----------|
| Federation (`getFederations`) | Association |
| Game (`getClubGames`, `getLeagueGames`, `getGameDetails`) | Fixture |
| Game result (`game_result` in `getGameDetails`) | Match |
| Single standings (`getSingleStandings`) | Player ranking |
| Location (`location` on a Game) and address (`address`, `getGameDetails` only) | Venue |
