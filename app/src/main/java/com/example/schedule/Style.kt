package com.example.schedule

import android.content.Context
import android.graphics.Typeface

data class Style(
    val bg1: Int, val bg2: Int, val bg3: Int,
    val blob1: Int, val blob2: Int,
    val text: Int, val accent: Int,
    val font: Int,
    val corner: Int,      // dp
    val opacity: Int,     // % непрозрачности карточки
    val textScale: Int    // %
)

object Fonts {
    val names = listOf("Обычный", "Средний", "Тонкий", "Узкий", "С засечками", "Моно", "Рукописный")

    fun typeface(i: Int, bold: Boolean): Typeface {
        val family = when (i) {
            0 -> "sans-serif"
            1 -> "sans-serif-medium"
            2 -> "sans-serif-light"
            3 -> "sans-serif-condensed"
            4 -> "serif"
            5 -> "monospace"
            else -> "cursive"
        }
        return Typeface.create(family, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }
}

object Presets {
    private fun c(rgb: Int): Int = (0xFF shl 24) or rgb

    val names = listOf("Закат", "Океан", "Мята", "Ночь", "Мел", "Лёд")

    val list = listOf(
        Style(c(0x5B7CFA), c(0xC36BD9), c(0xFF9A6B), c(0x6FE7FF), c(0xFFC857), c(0xFFFFFF), c(0xFFFFFF), 0, 26, 100, 100),
        Style(c(0x0F4C81), c(0x1B8DB0), c(0x5ED3C9), c(0x7DF3FF), c(0x2F6BFF), c(0xFFFFFF), c(0xFFE27A), 0, 26, 100, 100),
        Style(c(0x134E4A), c(0x2DB88A), c(0xB8F2C9), c(0x8CF5D6), c(0xFFF3A3), c(0xFFFFFF), c(0xFFF3A3), 0, 26, 100, 100),
        Style(c(0x0B0F1A), c(0x1B2340), c(0x3A2A5C), c(0x5B7CFA), c(0x9B5BFF), c(0xE8ECF5), c(0x5BE3B1), 0, 26, 100, 100),
        Style(c(0x17382F), c(0x21493D), c(0x2E6B57), c(0x3FAE8A), c(0xFFD45E), c(0xF2F6EE), c(0xFFD45E), 0, 26, 100, 100),
        Style(c(0xA8D8FF), c(0xDDEBFF), c(0xFFFFFF), c(0x7CC4FF), c(0xFFFFFF), c(0x1D2A5B), c(0x2F5BFF), 0, 26, 100, 100),
    )
}

object StyleStore {
    private const val P = "style"

    fun load(ctx: Context): Style {
        val sp = ctx.getSharedPreferences(P, Context.MODE_PRIVATE)
        val d = Presets.list[0]
        return Style(
            sp.getInt("bg1", d.bg1), sp.getInt("bg2", d.bg2), sp.getInt("bg3", d.bg3),
            sp.getInt("blob1", d.blob1), sp.getInt("blob2", d.blob2),
            sp.getInt("text", d.text), sp.getInt("accent", d.accent),
            sp.getInt("font", d.font), sp.getInt("corner", d.corner),
            sp.getInt("opacity", d.opacity), sp.getInt("scale", d.textScale)
        )
    }

    fun save(ctx: Context, s: Style) {
        ctx.getSharedPreferences(P, Context.MODE_PRIVATE).edit()
            .putInt("bg1", s.bg1).putInt("bg2", s.bg2).putInt("bg3", s.bg3)
            .putInt("blob1", s.blob1).putInt("blob2", s.blob2)
            .putInt("text", s.text).putInt("accent", s.accent)
            .putInt("font", s.font).putInt("corner", s.corner)
            .putInt("opacity", s.opacity).putInt("scale", s.textScale)
            .apply()
    }
}
