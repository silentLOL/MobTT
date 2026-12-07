package at.stefanirndorfer.mobtt.domain.user

import at.stefanirndorfer.mobtt.domain.club.NextFixture

/**
 * The Next Fixture one Home card shows. [teamName] names the Team that plays it, on a Club or Player card (a Team card
 * is that Team, and a free week has none). [clubName] names the Club on a Player card, whose line is the Club's
 * until lineups name the Player's Teams.
 */
data class HomeNextFixture(val next: NextFixture, val teamName: String?, val clubName: String?)

/** [nextFixture] is null when the card's Player, Club or Team can no longer be resolved. */
data class HomeCardFixture(val card: Favorite, val nextFixture: HomeNextFixture?)
