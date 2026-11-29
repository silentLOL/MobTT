package at.stefanirndorfer.mobtt.domain.club

/**
 * Builds and reads the links the app shares (ADR-0011): `https://<host>/f/<Fixture id>`, and `/p/`, `/l/` and `/t/`
 * for a Player, a League and a Team. [host] is the links domain without a scheme, or null until one is registered:
 * then there are no links, and everything is shared without one. [sharingEnabled] says whether Fixtures may be shared
 * yet; reading a link works either way.
 */
class FixtureLinks(private val host: String?, val sharingEnabled: Boolean) {
    // Scheme and host ignore case, as URLs do; the path is case-sensitive, like the app's link filters.
    private val origin = host?.let { "https://$it/" }

    /** The Fixture link of [fixtureId], or null while there is no links domain. */
    fun linkTo(fixtureId: String): String? = build(FIXTURE, fixtureId)

    /** The Fixture id in [url], or null when it is not a Fixture link. A trailing slash, query or fragment is ignored. */
    fun fixtureIdOf(url: String): String? = read(FIXTURE, url)

    /** The Player link of [playerId], or null while there is no links domain. */
    fun playerLinkTo(playerId: String): String? = build(PLAYER, playerId)

    /** The Player id in [url], or null when it is not a Player link. */
    fun playerIdOf(url: String): String? = read(PLAYER, url)

    /** The League link of [leagueId], or null while there is no links domain. */
    fun leagueLinkTo(leagueId: String): String? = build(LEAGUE, leagueId)

    /** The League id in [url], or null when it is not a League link. */
    fun leagueIdOf(url: String): String? = read(LEAGUE, url)

    /** The Team link of [teamId], or null while there is no links domain. */
    fun teamLinkTo(teamId: String): String? = build(TEAM, teamId)

    /** The Team id in [url], or null when it is not a Team link. */
    fun teamIdOf(url: String): String? = read(TEAM, url)

    private val paths = listOf(FIXTURE, PLAYER, LEAGUE, TEAM).associateWith {
        Regex("""^$it/([A-Za-z0-9_-]+)/?(?:[?#].*)?$""")
    }

    private fun build(prefix: Char, id: String): String? = origin?.let { "$it$prefix/$id" }

    private fun read(prefix: Char, url: String): String? {
        if (origin == null || !url.startsWith(origin, ignoreCase = true)) {
            return null
        }
        return paths.getValue(prefix).matchEntire(url.substring(origin.length))?.groupValues?.get(1)
    }

    private companion object {
        const val FIXTURE = 'f'
        const val PLAYER = 'p'
        const val LEAGUE = 'l'
        const val TEAM = 't'
    }
}
