package at.stefanirndorfer.mobtt.core.ui.section

import at.stefanirndorfer.mobtt.core.ui.RetryTrigger
import at.stefanirndorfer.mobtt.domain.club.NoConnection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.take

/**
 * Loads a section with [load] straight away, and again after every retry. Any failure makes it unavailable; one caused
 * by the device having no internet connection also calls [onNoConnection], so the screen can say so.
 */
fun <T> RetryTrigger.section(onNoConnection: () -> Unit = {}, load: suspend () -> T): Flow<SectionUi<T>> = restarting {
    flow {
        emit(SectionUi.Loading)
        emit(loadSection(onNoConnection, load))
    }
}

/**
 * Waits until [expanded] first turns true, then loads with [load] and keeps the result when the section is closed
 * again. A retry reloads it only once it has been opened.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun <T> RetryTrigger.lazySection(expanded: Flow<Boolean>, onNoConnection: () -> Unit = {}, load: suspend () -> T): Flow<SectionUi<T>> = expanded
    .filter { it }
    .take(1)
    .flatMapLatest { section(onNoConnection, load) }
    .onStart { emit(SectionUi.Loading) }

private suspend fun <T> loadSection(onNoConnection: () -> Unit, load: suspend () -> T): SectionUi<T> = try {
    SectionUi.Loaded(load())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    if (e is NoConnection) {
        onNoConnection()
    }
    SectionUi.Unavailable
}
