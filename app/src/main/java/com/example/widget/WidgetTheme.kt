package com.example.widget

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

enum class WidgetTheme(
    val id: String,
    val label: String,
    @DrawableRes val bgRes: Int,
    @DrawableRes val pillRes: Int,
    val accentHex: Int,
    val titleHex: Int,
    val gradientStart: Color,
    val gradientEnd: Color,
    val borderCompose: Color,
    val accentCompose: Color,
    val titleCompose: Color
) {
    ROSE(
        id = "ROSE",
        label = "Rosa Berry",
        bgRes = R.drawable.widget_bg_rose,
        pillRes = R.drawable.widget_pill_rose,
        accentHex = 0xFFB83E57.toInt(),
        titleHex = 0xFF420818.toInt(),
        gradientStart = Color(0xFFFFEEF2),
        gradientEnd = Color(0xFFF8CDD9),
        borderCompose = Color(0xFFF0B4C5),
        accentCompose = Color(0xFFB83E57),
        titleCompose = Color(0xFF420818)
    ),
    MATCHA(
        id = "MATCHA",
        label = "Matcha Pastel",
        bgRes = R.drawable.widget_bg_matcha,
        pillRes = R.drawable.widget_pill_matcha,
        accentHex = 0xFF2F6F5E.toInt(),
        titleHex = 0xFF0A2E25.toInt(),
        gradientStart = Color(0xFFF0FAF5),
        gradientEnd = Color(0xFFC5E8D9),
        borderCompose = Color(0xFFA6D8C2),
        accentCompose = Color(0xFF2F6F5E),
        titleCompose = Color(0xFF0A2E25)
    ),
    LAVENDER(
        id = "LAVENDER",
        label = "Lavanda Cute",
        bgRes = R.drawable.widget_bg_lavender,
        pillRes = R.drawable.widget_pill_lavender,
        accentHex = 0xFF6F4FA8.toInt(),
        titleHex = 0xFF281748.toInt(),
        gradientStart = Color(0xFFF5F1FF),
        gradientEnd = Color(0xFFD9CBF8),
        borderCompose = Color(0xFFC3B0EE),
        accentCompose = Color(0xFF6F4FA8),
        titleCompose = Color(0xFF281748)
    ),
    PEACH(
        id = "PEACH",
        label = "Durazno Glow",
        bgRes = R.drawable.widget_bg_peach,
        pillRes = R.drawable.widget_pill_peach,
        accentHex = 0xFFBC5E34.toInt(),
        titleHex = 0xFF3F1D0C.toInt(),
        gradientStart = Color(0xFFFFF5EE),
        gradientEnd = Color(0xFFFAD4BA),
        borderCompose = Color(0xFFF0BC98),
        accentCompose = Color(0xFFBC5E34),
        titleCompose = Color(0xFF3F1D0C)
    );

    companion object {
        fun fromId(id: String?): WidgetTheme =
            entries.firstOrNull { it.id == id } ?: ROSE
    }
}
