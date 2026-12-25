package com.its7ire.flasher.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.its7ire.flasher.MainActivity
import com.its7ire.flasher.R
import com.its7ire.flasher.domain.FlasherContract

/**
 * Lightweight zero-dependency Home Screen Widget offering 1-tap access to Torch and SOS.
 */
class FlasherAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            val views = buildRemoteViews(context)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    private fun buildRemoteViews(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_flasher)

        val torchIntent = Intent(context, MainActivity::class.java).apply {
            action = FlasherContract.SHORTCUT_TORCH
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val torchPending = PendingIntent.getActivity(
            context,
            10,
            torchIntent,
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

        views.setOnClickPendingIntent(R.id.widget_btn_torch, torchPending)
        views.setOnClickPendingIntent(R.id.widget_btn_sos, sosPending)
        views.setOnClickPendingIntent(R.id.widget_btn_rgb, rgbPending)
        return views
    }
}
