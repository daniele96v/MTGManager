package com.mtgmanager.core.sync

interface BackgroundSyncScheduler {
    fun schedulePeriodicSync(wifiOnly: Boolean)
    fun triggerStartupCheckIfStale(wifiOnly: Boolean)
    fun cancelPeriodicSync()
    fun triggerImmediateSync(pricesOnly: Boolean, forceRefresh: Boolean = false)
    fun triggerImmediateLegalitySync(forceRefresh: Boolean = false) {}
    fun cancelImmediateSync()
}
