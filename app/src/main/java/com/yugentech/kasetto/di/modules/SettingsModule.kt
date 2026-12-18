package com.yugentech.kasetto.di.modules

import com.yugentech.kasetto.settings.SettingsDataStore
import com.yugentech.kasetto.settings.SettingsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

val settingsModule = module {
    single { SettingsDataStore(dataStore = get(named("settings"))) }
    viewModel { SettingsViewModel(settings = get()) }
}
