package com.mtgmanager.core.sync

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.mtgmanager.core.model.CatalogSyncStage
import com.mtgmanager.core.model.tr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit

class CatalogSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params), KoinComponent {

    private val orchestrator: CatalogAndPriceSyncOrchestrator by inject()

    override suspend fun getForegroundInfo(): ForegroundInfo {
        ensureNotificationChannels(applicationContext)
        val pricesOnly = inputData.getBoolean(KEY_PRICES_ONLY, false)
        val legalitiesOnly = inputData.getBoolean(KEY_LEGALITIES_ONLY, false)
        val title = notificationTitle(pricesOnly, legalitiesOnly)
        val notification = buildProgressNotification(
            title = title,
            message = tr("Preparazione aggiornamento in background…", "Preparing background update…"),
            progressFraction = null,
        )
        return createForegroundInfo(notification)
    }

    override suspend fun doWork(): Result {
        val pricesOnly = inputData.getBoolean(KEY_PRICES_ONLY, false)
        val legalitiesOnly = inputData.getBoolean(KEY_LEGALITIES_ONLY, false)
        val forceRefresh = inputData.getBoolean(KEY_FORCE_REFRESH, false)
        val runAsForeground = inputData.getBoolean(KEY_RUN_AS_FOREGROUND, false)
        val title = notificationTitle(pricesOnly, legalitiesOnly)

        var promotedToForeground = false
        if (runAsForeground) {
            ensureNotificationChannels(applicationContext)
            val initialNotification = buildProgressNotification(
                title = title,
                message = when {
                    legalitiesOnly -> tr("Aggiornamento legalità da Scryfall…", "Updating legalities from Scryfall…")
                    pricesOnly -> tr("Aggiornamento prezzi e tassi di cambio…", "Updating prices and exchange rates…")
                    else -> tr("Avvio download catalogo e prezzi…", "Starting catalog and price download…")
                },
                progressFraction = null,
            )
            promotedToForeground = tryPromoteToForeground(initialNotification)
        }

        return try {
            val syncResult = coroutineScope {
                val progressJob: Job? = if (runAsForeground && promotedToForeground) {
                    launch(Dispatchers.Default) {
                        var lastNotifyMs = 0L
                        var lastStage: CatalogSyncStage? = null
                        var lastMessage = ""
                        orchestrator.progress.collect { progress ->
                            if (!progress.isRunning) return@collect
                            val now = System.currentTimeMillis()
                            val stageChanged = progress.stage != lastStage
                            val messageChanged = progress.message != lastMessage
                            if (stageChanged || (messageChanged && now - lastNotifyMs >= PROGRESS_NOTIFY_THROTTLE_MS)) {
                                lastNotifyMs = now
                                lastStage = progress.stage
                                lastMessage = progress.message
                                notifyProgressIfPermitted(
                                    buildProgressNotification(
                                        title = title,
                                        message = progress.message.ifBlank { progress.stage.localizedLabel() },
                                        progressFraction = progress.progressFraction,
                                    ),
                                )
                            }
                        }
                    }
                } else {
                    null
                }

                try {
                    withContext(Dispatchers.IO) {
                        when {
                            legalitiesOnly -> orchestrator.syncLegalitiesOnly(forceRefresh = forceRefresh)
                            pricesOnly -> orchestrator.syncPricesAndFxOnly(forceRefresh = forceRefresh)
                            else -> orchestrator.syncAll(forceRefresh = forceRefresh)
                        }
                    }
                } finally {
                    progressJob?.cancel()
                }
            }

            if (syncResult.isSuccess) {
                if (runAsForeground) {
                    val summary = orchestrator.progress.value.message
                        .ifBlank { tr("Aggiornamento completato", "Update complete") }
                    notifyResultIfPermitted(
                        title = when {
                            legalitiesOnly -> tr("Legalità MTG aggiornate", "MTG legalities updated")
                            pricesOnly -> tr("Prezzi MTG aggiornati", "MTG prices updated")
                            else -> tr("Catalogo MTG aggiornato", "MTG catalog updated")
                        },
                        message = summary,
                    )
                }
                Result.success()
            } else {
                if (runAsForeground) {
                    val errText = orchestrator.progress.value.errorMessage
                        ?: syncResult.exceptionOrNull()?.message
                        ?: tr("Errore durante l'aggiornamento", "Error while updating")
                    notifyResultIfPermitted(
                        title = tr("Aggiornamento non riuscito", "Update failed"),
                        message = errText,
                    )
                    // Manual sync: report failure once instead of silently retrying in a loop.
                    Result.failure()
                } else {
                    Result.retry()
                }
            }
        } catch (ce: CancellationException) {
            orchestrator.markCancelledIfIdle()
            throw ce
        }
    }

    private suspend fun tryPromoteToForeground(notification: Notification): Boolean {
        return try {
            setForeground(createForegroundInfo(notification))
            true
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            // On Android 12+ starting a dataSync FGS while the app is not in foreground can throw
            // ForegroundServiceStartNotAllowedException; keep running as regular WorkManager job.
            Log.w(TAG, "Unable to promote CatalogSyncWorker to foreground service: ${t.message}")
            false
        }
    }

    private fun createForegroundInfo(notification: Notification): ForegroundInfo {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                NOTIFICATION_ID_PROGRESS,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            ForegroundInfo(NOTIFICATION_ID_PROGRESS, notification)
        }
    }

    private fun buildProgressNotification(
        title: String,
        message: String,
        progressFraction: Float?,
    ): Notification {
        val cancelIntent = WorkManager.getInstance(applicationContext).createCancelPendingIntent(id)
        val builder = NotificationCompat.Builder(applicationContext, CHANNEL_PROGRESS_ID)
            .setSmallIcon(R.drawable.ic_sync_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, tr("Annulla", "Cancel"), cancelIntent)

        launchAppPendingIntent()?.let { builder.setContentIntent(it) }

        if (progressFraction != null) {
            val pct = (progressFraction * 100f).toInt().coerceIn(0, 100)
            builder.setProgress(100, pct, false)
            builder.setSubText("$pct%")
        } else {
            builder.setProgress(0, 0, true)
        }

        return builder.build()
    }

    private fun notifyProgressIfPermitted(notification: Notification) {
        if (!canPostNotifications()) return
        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID_PROGRESS, notification)
        }
    }

    private fun notifyResultIfPermitted(title: String, message: String) {
        if (!canPostNotifications()) return
        val builder = NotificationCompat.Builder(applicationContext, CHANNEL_RESULT_ID)
            .setSmallIcon(R.drawable.ic_sync_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        launchAppPendingIntent()?.let { builder.setContentIntent(it) }

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID_RESULT, builder.build())
        }
    }

    private fun canPostNotifications(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
    }

    private fun launchAppPendingIntent(): PendingIntent? {
        val launchIntent = applicationContext.packageManager
            .getLaunchIntentForPackage(applicationContext.packageName)
            ?.apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            } ?: return null

        return PendingIntent.getActivity(
            applicationContext,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun notificationTitle(pricesOnly: Boolean, legalitiesOnly: Boolean = false): String = when {
        legalitiesOnly -> tr("Aggiornamento legalità MTG", "MTG legality update")
        pricesOnly -> tr("Aggiornamento prezzi MTG", "MTG price update")
        else -> tr("Aggiornamento catalogo MTG", "MTG catalog update")
    }

    companion object {
        private const val TAG = "CatalogSyncWorker"
        private const val PROGRESS_NOTIFY_THROTTLE_MS = 450L

        internal const val KEY_PRICES_ONLY = "prices_only"
        internal const val KEY_LEGALITIES_ONLY = "legalities_only"
        internal const val KEY_FORCE_REFRESH = "force_refresh"
        internal const val KEY_RUN_AS_FOREGROUND = "run_as_foreground"

        private const val CHANNEL_PROGRESS_ID = "mtgmanager_catalog_sync_progress"
        private const val CHANNEL_RESULT_ID = "mtgmanager_catalog_sync_result"
        private const val NOTIFICATION_ID_PROGRESS = 4101
        private const val NOTIFICATION_ID_RESULT = 4102

        internal fun ensureNotificationChannels(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

            val progressChannel = NotificationChannel(
                CHANNEL_PROGRESS_ID,
                tr("Download catalogo e prezzi", "Catalog & price downloads"),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = tr(
                    "Avanzamento del download in background del catalogo Scryfall e dei listini MTGJSON",
                    "Background download progress for Scryfall catalog and MTGJSON prices",
                )
                setShowBadge(false)
            }

            val resultChannel = NotificationChannel(
                CHANNEL_RESULT_ID,
                tr("Completamento aggiornamenti", "Update completion"),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = tr(
                    "Notifica al termine dell'aggiornamento in background del catalogo o dei prezzi",
                    "Notification when background catalog or price updates finish",
                )
            }

            manager.createNotificationChannel(progressChannel)
            manager.createNotificationChannel(resultChannel)
        }
    }
}

class AndroidBackgroundSyncScheduler(
    private val context: Context,
    private val orchestrator: CatalogAndPriceSyncOrchestrator,
) : BackgroundSyncScheduler {

    override fun schedulePeriodicSync(wifiOnly: Boolean) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()

        val request = PeriodicWorkRequestBuilder<CatalogSyncWorker>(
            repeatInterval = 24,
            repeatIntervalTimeUnit = TimeUnit.HOURS,
            flexTimeInterval = 4,
            flexTimeIntervalUnit = TimeUnit.HOURS,
        )
            .setInputData(
                workDataOf(
                    CatalogSyncWorker.KEY_PRICES_ONLY to false,
                    CatalogSyncWorker.KEY_FORCE_REFRESH to false,
                    CatalogSyncWorker.KEY_RUN_AS_FOREGROUND to false,
                ),
            )
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    override fun triggerStartupCheckIfStale(wifiOnly: Boolean) {
        // On Android, periodic WorkManager handles background cadence without draining battery at cold start.
        schedulePeriodicSync(wifiOnly)
    }

    override fun cancelPeriodicSync() {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_PERIODIC_WORK_NAME)
    }

    override fun triggerImmediateSync(pricesOnly: Boolean, forceRefresh: Boolean) {
        if (orchestrator.isRunning) return

        CatalogSyncWorker.ensureNotificationChannels(context)
        orchestrator.markQueued(
            if (pricesOnly) {
                tr("Avvio aggiornamento prezzi in background…", "Starting background price update…")
            } else {
                tr("Avvio download catalogo in background…", "Starting background catalog download…")
            },
        )

        val request = OneTimeWorkRequestBuilder<CatalogSyncWorker>()
            .setInputData(
                workDataOf(
                    CatalogSyncWorker.KEY_PRICES_ONLY to pricesOnly,
                    CatalogSyncWorker.KEY_FORCE_REFRESH to forceRefresh,
                    CatalogSyncWorker.KEY_RUN_AS_FOREGROUND to true,
                ),
            )
            .addTag(TAG_IMMEDIATE_SYNC)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request,
        )
    }

    override fun triggerImmediateLegalitySync(forceRefresh: Boolean) {
        if (orchestrator.isRunning) return

        CatalogSyncWorker.ensureNotificationChannels(context)
        orchestrator.markQueued(
            tr("Avvio aggiornamento legalità in background…", "Starting background legality update…"),
        )

        val request = OneTimeWorkRequestBuilder<CatalogSyncWorker>()
            .setInputData(
                workDataOf(
                    CatalogSyncWorker.KEY_PRICES_ONLY to false,
                    CatalogSyncWorker.KEY_LEGALITIES_ONLY to true,
                    CatalogSyncWorker.KEY_FORCE_REFRESH to forceRefresh,
                    CatalogSyncWorker.KEY_RUN_AS_FOREGROUND to true,
                ),
            )
            .addTag(TAG_IMMEDIATE_SYNC)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request,
        )
    }

    override fun cancelImmediateSync() {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_IMMEDIATE_WORK_NAME)
        orchestrator.markCancelledIfIdle()
    }

    companion object {
        private const val UNIQUE_PERIODIC_WORK_NAME = "mtgmanager_daily_catalog_price_sync"
        private const val UNIQUE_IMMEDIATE_WORK_NAME = "mtgmanager_manual_catalog_price_sync"
        private const val TAG_IMMEDIATE_SYNC = "mtgmanager_manual_sync"
    }
}
