package at.stefanirndorfer.mobtt.domain.club

class GetFixtureDetailUseCase(private val fixtureRepository: FixtureRepository) {
    /** Null when the Fixture cannot be resolved. [forceRefresh] bypasses the cache and throws instead of serving stale data. */
    suspend operator fun invoke(fixtureId: String, forceRefresh: Boolean = false): FixtureDetail? = fixtureRepository.getFixtureDetail(fixtureId, forceRefresh)
}
