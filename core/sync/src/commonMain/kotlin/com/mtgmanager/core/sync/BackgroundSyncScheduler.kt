package com.mtgmanager.core.sync

interface BackgroundSyncScheduler {
    fun schedulePeriodicSync(wifiOnly: Boolean)
    fun triggerStartupCheckIfStale(wifiOnly: Boolean)
    fun cancelPeriodicSync()
}
