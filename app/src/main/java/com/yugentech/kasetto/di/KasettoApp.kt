package com.yugentech.kasetto.di

import android.app.Application
import com.yugentech.kasetto.BuildConfig
import com.yugentech.kasetto.di.modules.dataStoreModule
import com.yugentech.kasetto.di.modules.backupModule
import com.yugentech.kasetto.di.modules.libraryModule
import com.yugentech.kasetto.di.modules.settingsModule
import com.yugentech.kasetto.di.modules.themeModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level
import timber.log.Timber

/** Kasetto's Application, as QuillApp: logging, then Koin with every module. */
class KasettoApp : Application() {

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())

        startKoin {
            androidLogger(if (BuildConfig.DEBUG) Level.INFO else Level.NONE)
            androidContext(this@KasettoApp)
            modules(
                dataStoreModule,
                themeModule,
                settingsModule,
                libraryModule,
                backupModule
            )
        }
    }
}
