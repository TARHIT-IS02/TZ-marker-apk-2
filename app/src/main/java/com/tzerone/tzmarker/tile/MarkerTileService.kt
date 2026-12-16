package com.tzerone.tzmarker.tile

import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.tzerone.tzmarker.MainActivity
import com.tzerone.tzmarker.R
import com.tzerone.tzmarker.data.LocaleHelper
import com.tzerone.tzmarker.data.SettingsRepository
import com.tzerone.tzmarker.domain.OverlayMode
import com.tzerone.tzmarker.domain.OverlayStateHolder
import com.tzerone.tzmarker.service.OverlayForegroundService
import com.tzerone.tzmarker.util.PermissionHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MarkerTileService : TileService() {

    @Inject
    lateinit var stateHolder: OverlayStateHolder

    @Inject
    lateinit var settingsRepository: SettingsRepository

    private val tileScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        if (!PermissionHelper.hasOverlayPermission(this)) {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pending = android.app.PendingIntent.getActivity(
                    this,
                    202,
                    intent,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
                )
                startActivityAndCollapse(pending)
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
            return
        }

        val current = stateHolder.uiState.value
        when {
            !current.serviceRunning -> {
                OverlayForegroundService.start(this)
            }
            current.mode == OverlayMode.DRAW -> {
                OverlayForegroundService.sendAction(this, OverlayForegroundService.ACTION_SET_PASSTHROUGH)
            }
            else -> {
                OverlayForegroundService.stop(this)
            }
        }
        refreshTile()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        tileScope.launch {
            val lang = runCatching { settingsRepository.settings.first().language }
                .getOrDefault(LocaleHelper.getSavedLanguageSync(this@MarkerTileService))
            val locCtx = LocaleHelper.wrapContext(this@MarkerTileService, lang)
            val state = stateHolder.uiState.value
            tile.label = locCtx.getString(R.string.tile_label)

            when {
                !state.serviceRunning -> {
                    tile.state = Tile.STATE_INACTIVE
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        tile.subtitle = locCtx.getString(R.string.tile_subtitle_off)
                    }
                }
                state.mode == OverlayMode.DRAW -> {
                    tile.state = Tile.STATE_ACTIVE
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        tile.subtitle = locCtx.getString(R.string.tile_subtitle_drawing)
                    }
                }
                else -> {
                    tile.state = Tile.STATE_ACTIVE
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        tile.subtitle = locCtx.getString(R.string.tile_subtitle_passthrough)
                    }
                }
            }
            tile.updateTile()
        }
    }

    override fun onDestroy() {
        tileScope.cancel()
        super.onDestroy()
    }
}
