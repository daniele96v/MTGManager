package com.mtgmanager

import android.app.Application
import com.mtgmanager.di.platformDiModule
import com.mtgmanager.di.sharedAppModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

class MtgManagerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (GlobalContext.getOrNull() == null) {
            startKoin {
                androidContext(this@MtgManagerApplication)
                modules(platformDiModule(), sharedAppModule)
            }
        }
    }
}
