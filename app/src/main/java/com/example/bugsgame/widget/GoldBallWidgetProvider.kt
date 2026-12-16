package com.example.bugsgame.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.bugsgame.MainActivity
import com.example.bugsgame.R
import com.example.bugsgame.data.repository.GoldRateRepository
import com.example.bugsgame.model.GoldRate
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class GoldBallWidgetProvider : AppWidgetProvider(), KoinComponent {

    private val repository: GoldRateRepository by inject()

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        // Сначала мгновенно показываем кэш (работает офлайн), затем обновляем из сети.
        updateAll(context, repository.goldRate.value)

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                repository.refresh().getOrNull()?.let { rate ->
                    updateAll(context, rate)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {

        private const val REQUEST_CODE = 0

        fun updateAll(context: Context, rate: GoldRate?) {
            val appContext = context.applicationContext
            val appWidgetManager = AppWidgetManager.getInstance(appContext) ?: return
            val widgetIds = appWidgetManager.getAppWidgetIds(
                ComponentName(appContext, GoldBallWidgetProvider::class.java)
            )

            if (widgetIds.isEmpty()) return

            val views = buildRemoteViews(appContext, rate)
            widgetIds.forEach { widgetId ->
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }

        private fun buildRemoteViews(context: Context, rate: GoldRate?): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_gold_ball)

            if (rate != null) {
                views.setTextViewText(R.id.widget_rate, formatRate(rate.ratePerGram))
                views.setTextViewText(
                    R.id.widget_date,
                    context.getString(R.string.widget_gold_date, rate.date),
                )
            } else {
                views.setTextViewText(R.id.widget_rate, context.getString(R.string.widget_gold_no_data))
                views.setTextViewText(R.id.widget_date, context.getString(R.string.widget_gold_loading))
            }

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                REQUEST_CODE,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            return views
        }

        fun formatRate(ratePerGram: Double): String {
            val numberFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("ru-RU")).apply {
                minimumFractionDigits = 2
                maximumFractionDigits = 2
            }
            return "${numberFormat.format(ratePerGram)} \u20BD/г"
        }
    }
}
