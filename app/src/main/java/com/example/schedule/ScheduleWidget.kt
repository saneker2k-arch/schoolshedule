package com.example.schedule

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import java.time.LocalDateTime

class ScheduleWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val v = Schedule.view(LocalDateTime.now())
        provideContent { WidgetContent(v) }
    }
}

@Composable
private fun WidgetContent(v: ScheduleView) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.glass_bg))
            .padding(16.dp)
    ) {
        Text(
            text = v.title,
            style = TextStyle(color = ColorProvider(Color.White), fontSize = 22.sp, fontWeight = FontWeight.Bold)
        )
        Text(
            text = v.subtitle,
            style = TextStyle(color = ColorProvider(Color(0xCCFFFFFF)), fontSize = 13.sp)
        )
        Spacer(GlanceModifier.height(8.dp))

        v.lessons.forEachIndexed { i, l ->
            val isCur = i == v.current
            val color = when {
                isCur -> Color.White
                i < v.doneBefore -> Color(0x73FFFFFF)
                else -> Color(0xE6FFFFFF)
            }
            val style = TextStyle(
                color = ColorProvider(color),
                fontSize = 12.sp,
                fontWeight = if (isCur) FontWeight.Bold else FontWeight.Normal
            )
            var rowMod = GlanceModifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp)
            if (isCur) rowMod = rowMod.background(Color(0x40FFFFFF)).cornerRadius(10.dp)

            Row(modifier = rowMod, verticalAlignment = Alignment.CenterVertically) {
                Text("${i + 1}", modifier = GlanceModifier.width(18.dp), style = style)
                Text(
                    "${Schedule.time(l.start)}–${Schedule.time(l.end)}",
                    modifier = GlanceModifier.width(88.dp),
                    style = style
                )
                Text(l.name, style = style)
            }
        }
    }
}
