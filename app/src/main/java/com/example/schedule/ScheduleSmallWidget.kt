package com.example.schedule

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.remember
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import java.time.LocalDateTime

class ScheduleSmallWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val (l1, l2) = Schedule.brief(LocalDateTime.now())
        val st = StyleStore.load(context)
        val d = context.resources.displayMetrics.density

        provideContent {
            val size = LocalSize.current
            val wPx = (size.width.value * d).toInt().coerceIn(120, 1600)
            val hPx = (size.height.value * d).toInt().coerceIn(60, 800)
            val bmp = remember(wPx, hPx) { Renderer.small(wPx, hPx, d, l1, l2, st) }
            Image(
                provider = ImageProvider(bmp),
                contentDescription = "Сейчас и дальше",
                modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(Intent(context, MainActivity::class.java))),
                contentScale = ContentScale.FillBounds
            )
        }
    }
}

class ScheduleSmallReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ScheduleSmallWidget()

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        ScheduleWidgetReceiver.scheduleNext(context)
    }
}
