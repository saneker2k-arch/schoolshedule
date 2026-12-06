package com.example.schedule

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.text.TextPaint
import android.text.TextUtils
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.min

// Рисует виджет картинкой, поэтому стекло, шрифты и цвета выглядят одинаково на любом телефоне
object Renderer {

    private val hm = DateTimeFormatter.ofPattern("HH:mm")

    private fun paint(st: Style, sizeDp: Float, bold: Boolean, color: Int, alpha: Float, s: Float, d: Float): TextPaint {
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG)
        p.typeface = Fonts.typeface(st.font, bold)
        p.textSize = sizeDp * s * d
        p.color = Color.argb((Color.alpha(color) * alpha).toInt(), Color.red(color), Color.green(color), Color.blue(color))
        p.setShadowLayer(3f * d, 0f, 1f * d, Color.argb(60, 0, 0, 0))
        return p
    }

    // Рисует строку (если canvas не null) и возвращает её высоту
    private fun put(c: Canvas?, t: String, p: TextPaint, x: Float, top: Float, maxW: Float, right: Boolean = false): Float {
        val fm = p.fontMetrics
        if (c != null) {
            val txt = TextUtils.ellipsize(t, p, maxW, TextUtils.TruncateAt.END).toString()
            p.textAlign = if (right) Paint.Align.RIGHT else Paint.Align.LEFT
            c.drawText(txt, x, top - fm.ascent, p)
        }
        return fm.descent - fm.ascent
    }

    private fun blob(c: Canvas, cx: Float, cy: Float, rad: Float, color: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(cx, cy, rad, color, color and 0x00FFFFFF, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, rad, p)
    }

    // Стеклянная карточка: градиент, цветные пятна, белая плёнка, блик и рамка
    private fun drawCard(c: Canvas, w: Float, h: Float, r: Float, st: Style, d: Float) {
        val rect = RectF(0f, 0f, w, h)
        val layer = c.saveLayerAlpha(0f, 0f, w, h, st.opacity * 255 / 100)

        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(
            0f, 0f, w, h,
            intArrayOf(st.bg1, st.bg2, st.bg3), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
        )
        c.drawRect(rect, p)

        val m = min(w, h)
        blob(c, 0f, h * 0.62f, m * 0.6f, st.blob1)
        blob(c, w, h * 0.9f, m * 0.55f, st.blob2)

        p.shader = LinearGradient(
            0f, 0f, w, h,
            Color.argb(100, 255, 255, 255), Color.argb(25, 255, 255, 255), Shader.TileMode.CLAMP
        )
        c.drawRect(rect, p)

        p.shader = RadialGradient(
            w * 0.3f, 0f, w * 0.8f,
            Color.argb(90, 255, 255, 255), Color.argb(0, 255, 255, 255), Shader.TileMode.CLAMP
        )
        c.drawRect(rect, p)

        // сглаженные скруглённые углы
        val outside = Path()
        outside.addRoundRect(rect, r, r, Path.Direction.CW)
        outside.fillType = Path.FillType.INVERSE_WINDING
        val mask = Paint(Paint.ANTI_ALIAS_FLAG)
        mask.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        c.drawPath(outside, mask)

        val b = Paint(Paint.ANTI_ALIAS_FLAG)
        b.style = Paint.Style.STROKE
        b.strokeWidth = 1.5f * d
        b.color = Color.argb(150, 255, 255, 255)
        val i = b.strokeWidth / 2
        c.drawRoundRect(RectF(i, i, w - i, h - i), r - i, r - i, b)

        c.restoreToCount(layer)
    }

    private fun layoutBig(c: Canvas?, w: Float, st: Style, v: ScheduleView, now: LocalDateTime, s: Float, d: Float): Float {
        val pad = 18f * s * d
        val inner = w - 2 * pad
        var y = pad
        val muted = 0.78f

        val pTop = paint(st, 13f, false, st.text, muted, s, d)
        val hTop = put(c, now.format(hm), pTop, pad, y, inner / 2)
        if (v.topRight.isNotEmpty()) put(c, v.topRight, pTop, w - pad, y, inner / 2, true)
        y += hTop + 4f * s * d

        val pTitle = paint(st, 28f, true, st.text, 1f, s, d)
        y += put(c, v.title, pTitle, pad, y, inner) + 2f * s * d

        val pSub = paint(st, 15f, false, st.text, muted, s, d)
        y += put(c, v.subtitle, pSub, pad, y, inner) + 10f * s * d

        if (v.progress >= 0f) {
            val bh = 6f * s * d
            if (c != null) {
                val tr = Paint(Paint.ANTI_ALIAS_FLAG)
                tr.color = Color.argb(70, Color.red(st.text), Color.green(st.text), Color.blue(st.text))
                c.drawRoundRect(RectF(pad, y, pad + inner, y + bh), bh / 2, bh / 2, tr)
                val fl = Paint(Paint.ANTI_ALIAS_FLAG)
                fl.color = st.accent
                val fw = inner * v.progress.coerceIn(0.03f, 1f)
                c.drawRoundRect(RectF(pad, y, pad + fw, y + bh), bh / 2, bh / 2, fl)
            }
            y += bh + 14f * s * d
        }

        val colW = paint(st, 16f, false, st.text, 1f, s, d).measureText("00:00") + 16f * s * d
        v.lessons.forEachIndexed { i, l ->
            val cur = i == v.current
            val done = i < v.doneBefore
            val pName = paint(st, 16f, cur, if (cur) st.accent else st.text, if (done) 0.4f else 1f, s, d)
            val pTime = paint(st, 16f, cur, if (cur) st.accent else st.text, if (done) 0.4f else 0.85f, s, d)
            if (done) {
                pName.isStrikeThruText = true
                pTime.isStrikeThruText = true
            }
            val hRow = put(c, l.start.format(hm), pTime, pad, y, colW)
            put(c, l.name, pName, pad + colW, y, inner - colW)
            y += hRow + 5f * s * d

            if (i < v.lessons.size - 1) {
                val gap = Duration.between(l.end, v.lessons[i + 1].start).toMinutes()
                val pb = paint(st, 12.5f, false, st.text, 0.6f, s, d)
                y += put(c, "перемена $gap мин", pb, pad + colW, y, inner - colW) + 3f * s * d
            }
        }
        return y + pad
    }

    fun big(w: Int, h: Int, d: Float, v: ScheduleView, now: LocalDateTime, st: Style): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val base = layoutBig(null, w.toFloat(), st, v, now, 1f, d)
        val s = min(st.textScale / 100f, h / base)
        drawCard(c, w.toFloat(), h.toFloat(), st.corner * d, st, d)
        layoutBig(c, w.toFloat(), st, v, now, s, d)
        return bmp
    }

    fun small(w: Int, h: Int, d: Float, line1: String, line2: String, st: Style): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        drawCard(c, w.toFloat(), h.toFloat(), min(st.corner * d, h / 2f), st, d)

        val p1b = paint(st, 15f, true, st.text, 1f, 1f, d)
        val p2b = paint(st, 13f, false, st.text, 0.8f, 1f, d)
        val fh1 = p1b.fontMetrics.descent - p1b.fontMetrics.ascent
        val fh2 = p2b.fontMetrics.descent - p2b.fontMetrics.ascent
        val total1 = fh1 + fh2 + 2f * d
        val s = min(st.textScale / 100f, (h - 12f * d) / total1)

        val p1 = paint(st, 15f, true, st.text, 1f, s, d)
        val p2 = paint(st, 13f, false, st.text, 0.8f, s, d)
        val top = (h - total1 * s) / 2f
        val x = 16f * d
        val maxW = w - 2 * x
        val used = put(c, line1, p1, x, top, maxW)
        put(c, line2, p2, x, top + used + 2f * s * d, maxW)
        return bmp
    }
}
