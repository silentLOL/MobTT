package at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models

/** The two lists the League's Fixtures are split into. A Fixture is played once its result is posted, so one whose start has passed without a result is still upcoming. */
enum class LeagueFixtureList {
    Upcoming,
    Played,
}
