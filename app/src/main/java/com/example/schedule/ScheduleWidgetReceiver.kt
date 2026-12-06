package com.example.schedule

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId

class ScheduleWidgetReceiver : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = ScheduleWidget()

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        scheduleNext(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TICK) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.Default).launch {
                try {
                    glanceAppWidget.updateAll(context)
                    ScheduleSmallWidget().updateAll(context)
                    LockNotification.refresh(context)
                } finally {
                    pending.finish()
                }
            }
            scheduleNext(context)
        }
    }

    companion object {
        const val ACTION_TICK = "com.example.schedule.TICK"

        fun scheduleNext(context: Context) {
            val am = context.getSystemService(AlarmManager::class.java)
            val at = Schedule.nextBoundary(LocalDateTime.now())
                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val intent = Intent(context, ScheduleWidgetReceiver::class.java).setAction(ACTION_TICK)
            val pi = PendingIntent.getBroadcast(
                context, 0, intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            am.setAndAllowWhileIdle(AlarmManager.RTC, at, pi)
        }
    }
}
