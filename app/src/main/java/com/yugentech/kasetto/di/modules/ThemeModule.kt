package com.yugentech.kasetto.di.modules

import com.yugentech.kasetto.settings.SettingsDataStore
import com.yugentech.kasetto.theme.service.ThemeService
import com.yugentech.kasetto.theme.themeRepository.ThemeRepositoryImpl
import com.yugentech.kasetto.theme.viewmodel.ThemeViewModel
import com.yugentech.theme.ThemeRepository
import kotlinx.coroutines.flow.Flow
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

val themeModule = module {

    // The Haptics switch in Settings; KasettoTheme gates all UI haptics on it
    single<Flow<Boolean>>(named("hapticsEnabled")) { get<SettingsDataStore>().hapticsEnabled }

    single { ThemeService(dataStore = get(named("theme"))) }

    single<ThemeRepository> { ThemeRepositoryImpl(themeService = get()) }

    viewModel {
        ThemeViewModel(
            themeRepository = get(),
            hapticsEnabledFlow = get(named("hapticsEnabled"))
        )
    }
}
