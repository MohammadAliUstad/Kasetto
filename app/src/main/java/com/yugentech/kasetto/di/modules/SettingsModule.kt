package com.yugentech.kasetto.di.modules

import com.yugentech.kasetto.library.BiosFiles
import com.yugentech.kasetto.settings.BiosViewModel
import com.yugentech.kasetto.settings.SettingsDataStore
import org.koin.android.ext.koin.androidContext
import com.yugentech.kasetto.settings.SettingsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

val settingsModule = module {
    single { SettingsDataStore(dataStore = get(named("settings"))) }
    viewModel { SettingsViewModel(settings = get()) }
    single { BiosFiles(context = androidContext()) }
    viewModel { BiosViewModel(files = get()) }
}
