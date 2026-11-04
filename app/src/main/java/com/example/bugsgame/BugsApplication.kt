package com.example.bugsgame

import android.app.Application
import com.example.bugsgame.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class BugsApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        startKoin {
            androidLogger()
            androidContext(this@BugsApplication)
            modules(appModule)
        }
    }
}
