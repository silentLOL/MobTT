package at.stefanirndorfer.mobtt

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import at.stefanirndorfer.mobtt.designsystem.theme.BatTheme
import at.stefanirndorfer.mobtt.domain.reviewprompt.ReviewPromptRequests
import at.stefanirndorfer.mobtt.feature.settings.api.Appearance
import at.stefanirndorfer.mobtt.feature.settings.api.AppearanceRepository
import co.touchlab.kermit.Logger
import com.google.android.play.core.ktx.launchReview
import com.google.android.play.core.ktx.requestReview
import com.google.android.play.core.review.ReviewManagerFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import kotlin.time.Duration.Companion.seconds

class MainActivity : ComponentActivity() {
    private val appearanceRepository: AppearanceRepository by inject()

    private val reviewPromptRequests: ReviewPromptRequests by inject()

    /** Links the app is opened with, buffered until the app's content collects them. */
    private val incomingLinks = Channel<IncomingLink>(Channel.BUFFERED)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // A recreated activity still holds the intent that started it; only a fresh start is a new link.
        if (savedInstanceState == null) {
            receiveLink(intent, coldStart = true)
        }

        launchReviewsWhenRequested()

        setContent {
            val appearance by appearanceRepository.observeAppearance()
                .collectAsStateWithLifecycle(initialValue = Appearance.SYSTEM)
            val darkTheme = when (appearance) {
                Appearance.SYSTEM -> isSystemInDarkTheme()
                Appearance.LIGHT -> false
                Appearance.DARK -> true
            }
            DisposableEffect(darkTheme) {
                val barStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
                onDispose {}
            }
            BatTheme(darkTheme = darkTheme) {
                MobTTApp(incomingLinks = incomingLinks.receiveAsFlow())
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        receiveLink(intent, coldStart = false)
    }

    /**
     * Waits a moment after a request so the review appears on the screen the user returned to, not during the transition.
     * Collected only while the app is started, so sending it to the background in that moment cancels the request.
     */
    private fun launchReviewsWhenRequested() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                reviewPromptRequests.requests.collect {
                    delay(reviewPromptDelay)
                    launchInAppReview()
                }
            }
        }
    }

    private fun receiveLink(intent: Intent, coldStart: Boolean) {
        val url = intent.takeIf { it.action == Intent.ACTION_VIEW }?.dataString ?: return
        incomingLinks.trySend(IncomingLink(url, coldStart))
    }
}

private val reviewPromptDelay = 1.seconds

/** The system decides whether the review is shown, so a failure to ask is only logged. */
private suspend fun Activity.launchInAppReview() {
    try {
        val manager = ReviewManagerFactory.create(this)
        manager.launchReview(this, manager.requestReview())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Logger.withTag("MainActivity").w(e) { "The in-app review could not be started" }
    }
}
