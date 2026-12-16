package com.tzerone.tzmarker.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.service.quicksettings.TileService
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.tzerone.tzmarker.MainActivity
import com.tzerone.tzmarker.R
import com.tzerone.tzmarker.TzMarkerApp
import com.tzerone.tzmarker.data.LocaleHelper
import com.tzerone.tzmarker.data.SettingsRepository
import com.tzerone.tzmarker.data.UserSettings
import com.tzerone.tzmarker.domain.OverlayMode
import com.tzerone.tzmarker.domain.OverlayStateHolder
import com.tzerone.tzmarker.domain.OverlayUiState
import com.tzerone.tzmarker.overlay.OverlayManager
import com.tzerone.tzmarker.tile.MarkerTileService
import com.tzerone.tzmarker.util.PermissionHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class OverlayForegroundService : Service() {

    @Inject
    lateinit var stateHolder: OverlayStateHolder

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var overlayManager: OverlayManager

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var syncJob: Job? = null
    private var autoFadeJob: Job? = null
    private var latestSettings: UserSettings = UserSettings()
    private var receiverRegistered = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    if (!PermissionHelper.hasOverlayPermission(this@OverlayForegroundService)) {
                        stopWithRevokedPermission()
                    } else {
                        overlayManager.show(latestSettings, stateHolder.uiState.value)
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        overlayManager.setOnStopRequestedListener {
            stopCleanly()
        }
        registerScreenReceiver()
        observeState()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START

        if (action == ACTION_STOP) {
            stopCleanly()
            return START_NOT_STICKY
        }

        if (!PermissionHelper.hasOverlayPermission(this)) {
            val fallbackNotif = buildNotification(latestSettings, stateHolder.uiState.value)
            startForegroundSafely(fallbackNotif)
            stopWithRevokedPermission()
            return START_NOT_STICKY
        }

        serviceScope.launch {
            latestSettings = runCatching { settingsRepository.settings.first() }.getOrDefault(UserSettings())
            when (action) {
                ACTION_START -> {
                    stateHolder.onServiceStarted(OverlayMode.DRAW)
                    overlayManager.show(latestSettings, stateHolder.uiState.value)
                }

                ACTION_TOGGLE_MODE -> {
                    if (!stateHolder.uiState.value.serviceRunning) {
                        stateHolder.onServiceStarted(OverlayMode.DRAW)
                        overlayManager.show(latestSettings, stateHolder.uiState.value)
                    } else {
                        stateHolder.onBubbleTap()
                    }
                }

                ACTION_SET_PASSTHROUGH -> {
                    if (!stateHolder.uiState.value.serviceRunning) {
                        stateHolder.onServiceStarted(OverlayMode.PASS_THROUGH)
                        overlayManager.show(latestSettings, stateHolder.uiState.value)
                    } else {
                        stateHolder.setMode(OverlayMode.PASS_THROUGH)
                    }
                }

                else -> {
                    if (!stateHolder.uiState.value.serviceRunning) {
                        stateHolder.onServiceStarted(OverlayMode.DRAW)
                    }
                    overlayManager.show(latestSettings, stateHolder.uiState.value)
                }
            }

            val notification = buildNotification(latestSettings, stateHolder.uiState.value)
            startForegroundSafely(notification)
            requestTileRefresh()
        }

        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Automatically dismiss floating bubble & stop service when app is closed/swiped from Recents
        stopCleanly()
        super.onTaskRemoved(rootIntent)
    }

    private fun observeState() {
        syncJob?.cancel()
        syncJob = serviceScope.launch {
            combine(settingsRepository.settings, stateHolder.uiState) { settings, state ->
                settings to state
            }.collect { (settings, state) ->
                latestSettings = settings
                if (state.serviceRunning) {
                    if (!PermissionHelper.hasOverlayPermission(this@OverlayForegroundService)) {
                        stopWithRevokedPermission()
                        return@collect
                    }
                    overlayManager.sync(settings, state)
                    updateNotification(settings, state)
                    manageAutoFadeLoop(state)
                    requestTileRefresh()
                }
            }
        }
    }

    private fun manageAutoFadeLoop(state: OverlayUiState) {
        val shouldRun = state.serviceRunning && state.autoFadeEnabled && state.hasMarks
        if (shouldRun && autoFadeJob?.isActive != true) {
            autoFadeJob = serviceScope.launch {
                while (isActive) {
                    stateHolder.pruneExpiredMarks(SystemClock.uptimeMillis())
                    delay(250L)
                }
            }
        } else if (!shouldRun) {
            autoFadeJob?.cancel()
            autoFadeJob = null
        }
    }

    private fun startForegroundSafely(notification: Notification) {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
    }

    private fun updateNotification(settings: UserSettings, state: OverlayUiState) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(NOTIFICATION_ID, buildNotification(settings, state))
    }

    private fun buildNotification(settings: UserSettings, state: OverlayUiState): Notification {
        val locCtx = LocaleHelper.wrapContext(this, settings.language)
        val isDraw = state.mode == OverlayMode.DRAW

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            REQ_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val toggleLabel = locCtx.getString(
            if (isDraw) R.string.notif_action_passthrough else R.string.notif_action_draw,
        )
        val toggleIcon = if (isDraw) R.drawable.ic_mode_passthrough else R.drawable.ic_mode_draw

        val title = locCtx.getString(
            if (isDraw) R.string.notif_title_drawing else R.string.notif_title_passthrough,
        )
        val text = locCtx.getString(
            if (isDraw) R.string.notif_text_drawing else R.string.notif_text_passthrough,
        )

        return NotificationCompat.Builder(this, TzMarkerApp.CHANNEL_ID_OVERLAY)
            .setSmallIcon(R.drawable.ic_notif_marker)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(false)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentPendingIntent)
            .addAction(
                R.drawable.ic_stop,
                locCtx.getString(R.string.notif_action_stop),
                servicePendingIntent(ACTION_STOP, REQ_STOP),
            )
            .addAction(
                toggleIcon,
                toggleLabel,
                servicePendingIntent(ACTION_TOGGLE_MODE, REQ_TOGGLE_MODE),
            )
            .build()
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, OverlayForegroundService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun stopWithRevokedPermission() {
        overlayManager.hide()
        stateHolder.onServiceStopped(permissionRevoked = true)
        requestTileRefresh()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun stopCleanly() {
        overlayManager.hide()
        stateHolder.onServiceStopped(permissionRevoked = false)
        requestTileRefresh()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun requestTileRefresh() {
        runCatching {
            TileService.requestListeningState(
                this,
                ComponentName(this, MarkerTileService::class.java),
            )
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        overlayManager.onConfigurationChanged()
    }

    override fun onDestroy() {
        overlayManager.setOnStopRequestedListener(null)
        autoFadeJob?.cancel()
        syncJob?.cancel()
        if (receiverRegistered) {
            runCatching { unregisterReceiver(screenReceiver) }
            receiverRegistered = false
        }
        overlayManager.hide()
        if (stateHolder.uiState.value.serviceRunning) {
            stateHolder.onServiceStopped(permissionRevoked = false)
        }
        requestTileRefresh()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun registerScreenReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(
            this,
            screenReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        receiverRegistered = true
    }

    companion object {
        const val NOTIFICATION_ID = 1042

        const val ACTION_START = "com.tzerone.tzmarker.action.START_OVERLAY"
        const val ACTION_STOP = "com.tzerone.tzmarker.action.STOP_OVERLAY"
        const val ACTION_TOGGLE_MODE = "com.tzerone.tzmarker.action.TOGGLE_MODE"
        const val ACTION_SET_PASSTHROUGH = "com.tzerone.tzmarker.action.SET_PASSTHROUGH"

        private const val REQ_OPEN_APP = 100
        private const val REQ_TOGGLE_MODE = 101
        private const val REQ_STOP = 104

        fun start(context: Context) {
            sendAction(context, ACTION_START)
        }

        fun stop(context: Context) {
            val intent = Intent(context, OverlayForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }

        fun sendAction(context: Context, action: String) {
            val intent = Intent(context, OverlayForegroundService::class.java).apply {
                this.action = action
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
