package at.stefanirndorfer.mobtt.core.network

import kotlin.test.Test
import kotlin.test.assertEquals

class AppConfigTest {
    @Test
    fun asksForAReviewOnlyInBetaAndProd() {
        val enabled = Environment.entries.filter { AppConfig(it, appVersion = "1.0").reviewPromptEnabled }

        assertEquals(listOf(Environment.Beta, Environment.Prod), enabled)
    }
}
