package at.stefanirndorfer.mobtt.domain.club

/**
 * The Next Fixture of [team] (GLOSSARY.md): its earliest Fixture without a result, even when its start has passed,
 * because a Fixture is upcoming until its result is posted. [fixtures] may be any Fixtures; only the ones [team]
 * plays in count.
 */
fun nextFixtureOf(team: Team, fixtures: List<Fixture>): NextFixture {
    val next = fixtures
        .filter { it.status == FixtureStatus.Scheduled }
        .filter { it.homeTeamId == team.id || it.awayTeamId == team.id }
        .minByOrNull { it.startsAt }
        ?: return NextFixture.FreeWeek
    val isHome = next.homeTeamId == team.id
    return NextFixture.Scheduled(
        fixture = next,
        opponentName = if (isHome) next.awayTeamName else next.homeTeamName,
        isHome = isHome,
    )
}
