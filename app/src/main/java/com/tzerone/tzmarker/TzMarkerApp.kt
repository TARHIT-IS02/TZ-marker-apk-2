package com.tzerone.tzmarker

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class TzMarkerApp : Application() {

    override fun onCreate() {
        super.onCreate()
        createOverlayNotificationChannel()
    }

    private fun createOverlayNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.deleteNotificationChannel(LEGACY_CHANNEL_ID)
        val channel = NotificationChannel(
            CHANNEL_ID_OVERLAY,
            getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = getString(R.string.notif_channel_desc)
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val LEGACY_CHANNEL_ID = "tz_marker_overlay_channel"
        const val CHANNEL_ID_OVERLAY = "tz_marker_overlay_active_v2"
    }
}
