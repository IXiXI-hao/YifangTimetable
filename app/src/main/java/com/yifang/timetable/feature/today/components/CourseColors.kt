package com.yifang.timetable.feature.today.components

import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

fun parseCourseColor(colorHex: String): Color = try {
    Color(AndroidColor.parseColor(colorHex))
} catch (_: Exception) {
    Color(0xFF4F6BED)
}

fun contrastTextColor(background: Color): Color =
    if (background.luminance() > 0.5f) Color(0xFF1B1B1F) else Color.White