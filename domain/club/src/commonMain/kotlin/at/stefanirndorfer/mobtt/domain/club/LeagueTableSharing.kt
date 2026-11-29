package at.stefanirndorfer.mobtt.domain.club

/** Whether a League's table may be shared yet; off for `beta` and `prod` until MobTT is in both stores. */
data class LeagueTableSharing(val enabled: Boolean)
