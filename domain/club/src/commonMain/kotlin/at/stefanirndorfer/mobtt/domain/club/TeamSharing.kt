package at.stefanirndorfer.mobtt.domain.club

/** Whether a Team's details may be shared yet; off for `beta` and `prod` until MobTT is in both stores. */
data class TeamSharing(val enabled: Boolean)
