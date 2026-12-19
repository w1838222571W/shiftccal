package com.yuanbao.shiftcal.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Dark = darkColorScheme(
    primary = Color(0xFF6C7BFF), secondary = Color(0xFFA86BFF),
    background = Color(0xFF0F1220), surface = Color(0xFF1A1F38),
    onBackground = Color(0xFFEEF1FF), onSurface = Color(0xFFEEF1FF)
)
private val Light = lightColorScheme(
    primary = Color(0xFF4C6FFF), secondary = Color(0xFF7C4DFF),
    background = Color(0xFFF4F6FB), surface = Color(0xFFFFFFFF),
    onBackground = Color(0xFF1C2233), onSurface = Color(0xFF1C2233)
)
private val Pink = lightColorScheme(
    primary = Color(0xFFFF6FA5), secondary = Color(0xFFFF9EC5),
    background = Color(0xFFFFE3EC), surface = Color(0xFFFFF0F5),
    onBackground = Color(0xFF5A2740), onSurface = Color(0xFF5A2740)
)
private val Purple = darkColorScheme(
    primary = Color(0xFFB06BFF), secondary = Color(0xFF7B8CFF),
    background = Color(0xFF2A1B4A), surface = Color(0xFF3A2670),
    onBackground = Color(0xFFF0E9FF), onSurface = Color(0xFFF0E9FF)
)
private val Ocean = darkColorScheme(
    primary = Color(0xFF22C1C3), secondary = Color(0xFF3A8DDE),
    background = Color(0xFF0B2B3A), surface = Color(0xFF123545),
    onBackground = Color(0xFFE4F4FB), onSurface = Color(0xFFE4F4FB)
)
private val Warm = darkColorScheme(
    primary = Color(0xFFFFA94D), secondary = Color(0xFFFF7B54),
    background = Color(0xFF2B1A12), surface = Color(0xFF3D2618),
    onBackground = Color(0xFFFDEEE0), onSurface = Color(0xFFFDEEE0)
)

@Composable
fun AppTheme(theme: String, content: @Composable () -> Unit) {
    val scheme = when (theme) {
        "light" -> Light; "pink" -> Pink; "purple" -> Purple
        "ocean" -> Ocean; "warm" -> Warm
        "dark" -> Dark
        else -> if (isSystemInDarkTheme()) Dark else Light
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

fun shiftColor(hex: String?): Color = try {
    Color(android.graphics.Color.parseColor(hex ?: "#6C7BFF"))
} catch (e: Exception) { Color(0xFF6C7BFF) }
