package com.example.guard

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.VaultPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AppGuardService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null
    private lateinit var prefsRepo: VaultPreferencesRepository

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                AppGuardSessionManager.clearAllUnlocked()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefsRepo = VaultPreferencesRepository(applicationContext)
        createNotificationChannel()
        startForegroundCompat()

        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(screenOffReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(screenOffReceiver, filter)
        }

        serviceScope.launch {
            var sawEnabledOnce = AppGuardSessionManager.isGuardActive
            prefsRepo.preferencesFlow.collect { prefs ->
                AppGuardSessionManager.updatePolicySnapshot(
                    guardActive = prefs.isAppGuardEnabled,
                    hasPin = prefs.hasPin,
                    hiddenPackages = prefs.hiddenPackages
                )
                if (prefs.isAppGuardEnabled) {
                    sawEnabledOnce = true
                } else if (sawEnabledOnce) {
                    stopSelf()
                }
            }
        }

        startUsagePolling()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        monitorJob?.cancel()
        runCatching { unregisterReceiver(screenOffReceiver) }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startUsagePolling() {
        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            val usageStatsManager =
                getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            var lastChecked = System.currentTimeMillis() - 2000L

            while (isActive) {
                if (usageStatsManager != null && AppGuardSessionManager.isGuardActive) {
                    val now = System.currentTimeMillis()
                    val events = runCatching {
                        usageStatsManager.queryEvents(lastChecked, now)
                    }.getOrNull()

                    if (events != null) {
                        val event = UsageEvents.Event()
                        var latestPkg: String? = null
                        var latestTimestamp = lastChecked
                        while (events.hasNextEvent()) {
                            events.getNextEvent(event)
                            if (event.timeStamp >= latestTimestamp) {
                                latestTimestamp = event.timeStamp + 1L
                            }
                            val isForegroundEvent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
                            } else {
                                @Suppress("DEPRECATION")
                                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                            }
                            if (isForegroundEvent) {
                                latestPkg = event.packageName
                            }
                        }
                        lastChecked = maxOf(latestTimestamp, now - 100L)
                        if (!latestPkg.isNullOrBlank()) {
                            AppGuardSessionManager.maybeTriggerLockGate(
                                applicationContext,
                                latestPkg
                            )
                        }
                    } else {
                        lastChecked = now
                    }
                }
                delay(400L)
            }
        }
    }

    private fun startForegroundCompat() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile_cloak)
            .setContentTitle(getString(R.string.guard_notif_title))
            .setContentText(getString(R.string.guard_notif_text))
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.guard_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "cloak_vault_guard_channel"
        private const val NOTIFICATION_ID = 4102

        fun start(context: Context) {
            val intent = Intent(context, AppGuardService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                runCatching { context.startForegroundService(intent) }
            } else {
                runCatching { context.startService(intent) }
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, AppGuardService::class.java)
            runCatching { context.stopService(intent) }
        }
    }
}
