package com.sukoon.appfreezer.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.RemoteViews
import android.widget.Toast
import com.sukoon.appfreezer.MainActivity
import com.sukoon.appfreezer.R
import com.sukoon.appfreezer.data.AppPrefs
import com.sukoon.appfreezer.engine.ProtectionController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SukoonWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            updateWidget(context, appWidgetManager, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val result = ProtectionController(context.applicationContext).toggleMasterShield()
                    Handler(Looper.getMainLooper()).post {
                        Toast.makeText(context.applicationContext, result.message, Toast.LENGTH_SHORT).show()
                    }
                    updateAll(context.applicationContext)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE = "com.sukoon.appfreezer.ACTION_WIDGET_TOGGLE"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, SukoonWidgetProvider::class.java)
            )
            for (id in ids) {
                updateWidget(context, manager, id)
            }
        }

        private fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = AppPrefs(context)
            val locked = prefs.isShieldLocked
            val selectedCount = prefs.selectedPackages.size
            val views = RemoteViews(context.packageName, R.layout.widget_sukoon)

            views.setInt(
                R.id.widget_root,
                "setBackgroundResource",
                if (locked) R.drawable.widget_bg_locked else R.drawable.widget_bg_open
            )
            views.setInt(
                R.id.widget_toggle_btn,
                "setBackgroundResource",
                if (locked) R.drawable.widget_btn_locked else R.drawable.widget_btn_open
            )
            views.setTextViewText(R.id.widget_title, if (locked) "سكون · مقفول" else "سكون · مفتوح")
            views.setTextViewText(
                R.id.widget_subtitle,
                if (selectedCount == 0) "اختار تطبيقات" else "$selectedCount تطبيق محدد"
            )
            views.setTextViewText(R.id.widget_toggle_btn, if (locked) "فتح" else "قفل")

            // Tapping the button toggles lock/unlock
            val toggleIntent = Intent(context, SukoonWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE
            }
            val togglePending = PendingIntent.getBroadcast(
                context,
                0,
                toggleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_toggle_btn, togglePending)

            // Tapping the card opens the app
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                1,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppPending)

            manager.updateAppWidget(appWidgetId, views)
        }
    }
}
