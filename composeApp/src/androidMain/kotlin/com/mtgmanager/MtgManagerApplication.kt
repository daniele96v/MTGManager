package com.mtgmanager

import android.app.Application
import android.util.Log
import com.mtgmanager.di.platformDiModule
import com.mtgmanager.di.sharedAppModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import java.io.File

class MtgManagerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                Log.e("MTGManager", "Uncaught crash on ${thread.name}", throwable)
                File(cacheDir, "last_crash.txt").writeText(
                    "Thread: ${thread.name}\n${throwable.stackTraceToString()}",
                )
            }
            previousHandler?.uncaughtException(thread, throwable)
        }

        if (GlobalContext.getOrNull() == null) {
            startKoin {
                androidContext(this@MtgManagerApplication)
                modules(platformDiModule(), sharedAppModule)
            }
        }
    }
}
