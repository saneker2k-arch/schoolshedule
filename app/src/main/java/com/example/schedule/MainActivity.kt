package com.example.schedule

import android.Manifest
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.time.LocalDateTime

class MainActivity : Activity() {

    private fun pin(cls: Class<*>) {
        val m = AppWidgetManager.getInstance(this)
        if (m.isRequestPinAppWidgetSupported) {
            m.requestPinAppWidget(ComponentName(this, cls), null, null)
        } else {
            Toast.makeText(
                this,
                "Лаунчер не умеет так. Долгий тап по рабочему столу → Виджеты → Расписание",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }
        val scroll = ScrollView(this).apply { addView(root) }
        scroll.setOnApplyWindowInsetsListener { v: View, insets ->
            v.setPadding(0, insets.systemWindowInsetTop, 0, insets.systemWindowInsetBottom)
            insets
        }
        setContentView(scroll)

        val v = Schedule.view(LocalDateTime.now())

        root.addView(TextView(this).apply {
            text = v.title
            textSize = 28f
        })
        root.addView(TextView(this).apply {
            text = v.subtitle
            textSize = 16f
            alpha = 0.7f
            setPadding(0, 8, 0, 32)
        })
        root.addView(TextView(this).apply {
            textSize = 17f
            setLineSpacing(0f, 1.3f)
            text = v.lessons.mapIndexed { i, l ->
                val mark = if (i == v.current) "▶ " else "    "
                "$mark${i + 1}. ${Schedule.time(l.start)}–${Schedule.time(l.end)}  ${l.name}"
            }.joinToString("\n")
        })

        root.addView(Button(this).apply {
            text = "Добавить большой виджет"
            setOnClickListener { pin(ScheduleWidgetReceiver::class.java) }
        })
        root.addView(Button(this).apply {
            text = "Добавить маленький виджет (сейчас / дальше)"
            setOnClickListener { pin(ScheduleSmallReceiver::class.java) }
        })

        root.addView(TextView(this).apply {
            text = "Экран блокировки"
            textSize = 20f
            setPadding(0, 48, 0, 8)
        })
        root.addView(Switch(this).apply {
            text = "Показывать «сейчас / дальше» уведомлением"
            textSize = 16f
            isChecked = LockNotification.enabled(this@MainActivity)
            setOnCheckedChangeListener { _, on ->
                LockNotification.setEnabled(this@MainActivity, on)
                val needPermission = Build.VERSION.SDK_INT >= 33 &&
                    this@MainActivity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED
                if (on && needPermission) {
                    this@MainActivity.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
                } else {
                    LockNotification.refresh(this@MainActivity)
                }
            }
        })

        ScheduleWidgetReceiver.scheduleNext(this)
        LockNotification.refresh(this)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        LockNotification.refresh(this)
    }
}
