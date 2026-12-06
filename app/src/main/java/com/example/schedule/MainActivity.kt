package com.example.schedule

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.TemporalAdjusters

class MainActivity : Activity() {

    private var st: Style = Presets.list[0]
    private lateinit var preview: ImageView
    private val syncs = mutableListOf<() -> Unit>()

    private val colorFields = listOf<Triple<String, (Style) -> Int, (Style, Int) -> Style>>(
        Triple("Фон: цвет 1", { s -> s.bg1 }, { s, c -> s.copy(bg1 = c) }),
        Triple("Фон: цвет 2", { s -> s.bg2 }, { s, c -> s.copy(bg2 = c) }),
        Triple("Фон: цвет 3", { s -> s.bg3 }, { s, c -> s.copy(bg3 = c) }),
        Triple("Пятно 1", { s -> s.blob1 }, { s, c -> s.copy(blob1 = c) }),
        Triple("Пятно 2", { s -> s.blob2 }, { s, c -> s.copy(blob2 = c) }),
        Triple("Цвет букв", { s -> s.text }, { s, c -> s.copy(text = c) }),
        Triple("Акцент (урок и полоска)", { s -> s.accent }, { s, c -> s.copy(accent = c) }),
    )

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun demoNow(): LocalDateTime =
        LocalDate.now().with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY)).atTime(10, 12)

    private fun refresh() {
        StyleStore.save(this, st)
        val d = resources.displayMetrics.density
        val now = demoNow()
        val bmp = Renderer.big((320 * d).toInt(), (340 * d).toInt(), d, Schedule.view(now), now, st)
        preview.setImageBitmap(bmp)
    }

    private fun syncAll() {
        syncs.forEach { it() }
        refresh()
    }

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

    private fun pickColor(title: String, current: Int, onPick: (Int) -> Unit) {
        val hsv = FloatArray(3)
        Color.colorToHSV(current, hsv)
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(24), dp(16), dp(24), 0)
        val box = View(this)
        box.setBackgroundColor(current)
        col.addView(box, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)))

        fun now(): Int = Color.HSVToColor(floatArrayOf(hsv[0], hsv[1], hsv[2]))

        fun bar(label: String, hi: Int, init: Int, set: (Int) -> Unit) {
            val t = TextView(this)
            t.text = label
            t.setPadding(0, dp(12), 0, 0)
            col.addView(t)
            val sb = SeekBar(this)
            sb.max = hi
            sb.progress = init
            sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                    set(p)
                    box.setBackgroundColor(now())
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
            col.addView(sb)
        }
        bar("Оттенок", 360, hsv[0].toInt()) { hsv[0] = it.toFloat() }
        bar("Насыщенность", 100, (hsv[1] * 100).toInt()) { hsv[1] = it / 100f }
        bar("Яркость", 100, (hsv[2] * 100).toInt()) { hsv[2] = it / 100f }

        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(col)
            .setPositiveButton("Готово") { _, _ -> onPick(now()) }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun addSlider(root: LinearLayout, label: String, lo: Int, hi: Int, unit: String, get: () -> Int, set: (Int) -> Unit) {
        val title = TextView(this)
        title.textSize = 16f
        title.setPadding(0, dp(14), 0, 0)
        val bar = SeekBar(this)
        bar.max = hi - lo
        fun sync() {
            bar.progress = get() - lo
            title.text = "$label: ${get()}$unit"
        }
        bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                if (!fromUser) return
                set(p + lo)
                title.text = "$label: ${get()}$unit"
                refresh()
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
        root.addView(title)
        root.addView(bar)
        syncs.add { sync() }
        sync()
    }

    private fun header(root: LinearLayout, text: String) {
        val t = TextView(this)
        t.text = text
        t.textSize = 20f
        t.setPadding(0, dp(24), 0, dp(6))
        root.addView(t)
    }

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        st = StyleStore.load(this)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(16), dp(16), dp(16), dp(32))
        val scroll = ScrollView(this)
        scroll.addView(root)
        scroll.setOnApplyWindowInsetsListener { v: View, insets ->
            v.setPadding(0, insets.systemWindowInsetTop, 0, insets.systemWindowInsetBottom)
            insets
        }
        setContentView(scroll)

        val title = TextView(this)
        title.text = "Виджет расписания"
        title.textSize = 26f
        root.addView(title)

        preview = ImageView(this)
        preview.adjustViewBounds = true
        preview.scaleType = ImageView.ScaleType.FIT_CENTER
        preview.setPadding(0, dp(12), 0, 0)
        root.addView(preview, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val hint = TextView(this)
        hint.text = "Так виджет выглядит на уроке. Всё, что меняешь ниже, сразу применяется."
        hint.alpha = 0.6f
        hint.textSize = 13f
        root.addView(hint)

        header(root, "Готовые темы")
        val hs = HorizontalScrollView(this)
        val presetRow = LinearLayout(this)
        presetRow.orientation = LinearLayout.HORIZONTAL
        Presets.names.forEachIndexed { i, n ->
            val b = Button(this)
            b.text = n
            b.setOnClickListener {
                st = Presets.list[i]
                syncAll()
            }
            presetRow.addView(b)
        }
        hs.addView(presetRow)
        root.addView(hs)

        header(root, "Цвета")
        colorFields.forEach { (name, get, set) ->
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(0, dp(6), 0, dp(6))
            val label = TextView(this)
            label.text = name
            label.textSize = 16f
            row.addView(label, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            val sw = View(this)
            row.addView(sw, LinearLayout.LayoutParams(dp(64), dp(32)))
            sw.setOnClickListener {
                pickColor(name, get(st)) { c ->
                    st = set(st, c)
                    sw.setBackgroundColor(c)
                    refresh()
                }
            }
            syncs.add { sw.setBackgroundColor(get(st)) }
            sw.setBackgroundColor(get(st))
            root.addView(row)
        }

        header(root, "Шрифт и размеры")
        val fontBtn = Button(this)
        fontBtn.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Шрифт")
                .setItems(Fonts.names.toTypedArray()) { _, i ->
                    st = st.copy(font = i)
                    syncAll()
                }
                .show()
        }
        syncs.add { fontBtn.text = "Шрифт: ${Fonts.names[st.font]}" }
        fontBtn.text = "Шрифт: ${Fonts.names[st.font]}"
        root.addView(fontBtn)

        addSlider(root, "Размер текста", 70, 130, "%", { st.textScale }, { st = st.copy(textScale = it) })
        addSlider(root, "Скругление углов", 0, 40, " dp", { st.corner }, { st = st.copy(corner = it) })
        addSlider(root, "Прозрачность: чем меньше, тем прозрачнее", 30, 100, "%", { st.opacity }, { st = st.copy(opacity = it) })

        header(root, "Добавить на рабочий стол")
        val b1 = Button(this)
        b1.text = "Большой виджет (весь день)"
        b1.setOnClickListener { pin(ScheduleWidgetReceiver::class.java) }
        root.addView(b1)
        val b2 = Button(this)
        b2.text = "Маленький виджет (сейчас / дальше)"
        b2.setOnClickListener { pin(ScheduleSmallReceiver::class.java) }
        root.addView(b2)

        ScheduleWidgetReceiver.scheduleNext(this)
        refresh()
    }

    // Когда уходишь из приложения, виджеты перерисовываются с новым стилем
    override fun onPause() {
        super.onPause()
        StyleStore.save(this, st)
        sendBroadcast(Intent(this, ScheduleWidgetReceiver::class.java).setAction(ScheduleWidgetReceiver.ACTION_TICK))
    }
}
