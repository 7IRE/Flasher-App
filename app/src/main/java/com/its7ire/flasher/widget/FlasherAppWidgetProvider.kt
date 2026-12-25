package com.its7ire.flasher.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.its7ire.flasher.FlasherApp
import com.its7ire.flasher.MainActivity
import com.its7ire.flasher.R
import com.its7ire.flasher.domain.FlashMode
import com.its7ire.flasher.domain.FlasherContract

/**
 * Lightweight zero-dependency Home Screen Widget offering:
 * - True 1-tap Torch ON/OFF toggle (via broadcast, no app launch required)
 * - Direct SOS and Screen RGB shortcuts
 */
class FlasherAppWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE_TORCH) {
            val app = context.applicationContext as? FlasherApp ?: return
            val state = app.stateRepository.state.value
            if (!state.hasFlashUnit) return
            if (state.isOn) {
                app.flasherController.stop()
            } else {
                val strength = state.steadyStrengthLevel.takeIf { state.supportsTorchStrength }
                app.flasherController.start(
                    mode = FlashMode.Steady(strengthLevel = strength),
                    autoOffMs = state.autoOffDurationMs
                )
            }
            return
        }
        super.onReceive(context, intent)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            appWidgetManager.updateAppWidget(appWidgetId, buildRemoteViews(context))
        }
    }

    private fun buildRemoteViews(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_flasher)

        val toggleIntent = Intent(context, FlasherAppWidgetProvider::class.java).apply {
            action = ACTION_TOGGLE_TORCH
        }
        val togglePending = PendingIntent.getBroadcast(
            context,
            10,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val sosIntent = Intent(context, MainActivity::class.java).apply {
            action = FlasherContract.SHORTCUT_SOS
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sosPending = PendingIntent.getActivity(
            context,
            11,
            sosIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val rgbIntent = Intent(context, MainActivity::class.java).apply {
            action = FlasherContract.SHORTCUT_RGB
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val rgbPending = PendingIntent.getActivity(
            context,
            12,
            rgbIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        views.setOnClickPendingIntent(R.id.widget_btn_torch, togglePending)
        views.setOnClickPendingIntent(R.id.widget_btn_sos, sosPending)
        views.setOnClickPendingIntent(R.id.widget_btn_rgb, rgbPending)
        return views
    }

    companion object {
        const val ACTION_TOGGLE_TORCH = "com.its7ire.flasher.widget.ACTION_TOGGLE_TORCH"
    }
}
