package com.yugentech.kasetto.di.modules

import com.yugentech.kasetto.library.GameLibrary
import com.yugentech.kasetto.library.viewmodel.LibraryViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val libraryModule = module {
    // The one library the game screen also reaches through GameLibrary.get()
    single { GameLibrary.get(androidContext()) }
    viewModel { LibraryViewModel(library = get()) }
}
