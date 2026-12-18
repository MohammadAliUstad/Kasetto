package com.yugentech.kasetto.di.modules

import com.yugentech.kasetto.backup.Backup
import com.yugentech.kasetto.backup.BackupViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

val backupModule = module {
    single {
        Backup(
            context = androidContext(),
            library = get(),
            // The look (colours, dark mode) and app settings; names are the backup's file names
            dataStores = mapOf("theme" to get(named("theme")), "settings" to get(named("settings"))),
        )
    }
    viewModel { BackupViewModel(backup = get()) }
}
