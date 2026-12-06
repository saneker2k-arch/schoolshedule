package com.example.schedule

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply {
            text = "Расписание установлено.\n\nДолго нажми на пустое место рабочего стола → Виджеты → Расписание."
            textSize = 18f
            setPadding(48, 120, 48, 48)
        })
    }
}
