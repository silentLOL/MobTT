package at.stefanirndorfer.mobtt.domain.reviewprompt.di

import at.stefanirndorfer.mobtt.domain.reviewprompt.DataStoreReviewPromptStore
import at.stefanirndorfer.mobtt.domain.reviewprompt.RatingHistoryVisits
import at.stefanirndorfer.mobtt.domain.reviewprompt.RecordLaunchUseCase
import at.stefanirndorfer.mobtt.domain.reviewprompt.ReviewPromptRequests
import at.stefanirndorfer.mobtt.domain.reviewprompt.ReviewPromptStore
import org.koin.dsl.module

/** [at.stefanirndorfer.mobtt.domain.reviewprompt.ReviewPromptSettings] is bound by `:core:di` from the build's config. */
val reviewPromptDomainModule = module {
    single<ReviewPromptStore> { DataStoreReviewPromptStore(get()) }
    single { ReviewPromptRequests() }
    factory { RecordLaunchUseCase(store = get()) }
    factory { RatingHistoryVisits(store = get(), settings = get(), requests = get()) }
}
