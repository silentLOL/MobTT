package at.stefanirndorfer.mobtt.feature.players.impl.di

import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.PlayerDetailViewModel
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.players.PlayersViewModel
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.players.models.PlayersMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Outlives a Player detail screen, so its ViewModel can finish the visit after it has been cleared. */
private val visitScope = named("playerDetailVisitScope")

val playersModule = module {
    single(visitScope) { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
    viewModel { params -> PlayersViewModel(params.get<PlayersMode>(), params.get<String>(), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { params ->
        PlayerDetailViewModel(
            params.get<String>(),
            get(), get(), get(), get(), get(), get(), get(), get(),
            ratingHistoryVisits = get(),
            appScope = get(visitScope),
            snackbar = get(),
            analytics = get(),
            links = get(),
        )
    }
}
