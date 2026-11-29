package at.stefanirndorfer.mobtt.core.ui.di

import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarController
import org.koin.dsl.module

val coreUiModule = module {
    single { SnackbarController() }
}
