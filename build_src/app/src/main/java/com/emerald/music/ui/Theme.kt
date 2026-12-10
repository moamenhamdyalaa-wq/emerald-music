package com.emerald.music.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Emerald = Color(0xFF10B981)
val EmeraldBright = Color(0xFF34D399)
val EmeraldDeep = Color(0xFF047857)
val Ink = Color(0xFF05070A)
val Charcoal = Color(0xFF0D1117)
val CharcoalSoft = Color(0xFF161C24)
val Mist = Color(0xFFF4F7F5)
val Slate = Color(0xFF8FA0A8)

private val DarkScheme = darkColorScheme(
    primary = Emerald,
    onPrimary = Color(0xFF00251A),
    primaryContainer = EmeraldDeep,
    onPrimaryContainer = Color(0xFFD7FFF0),
    secondary = EmeraldBright,
    onSecondary = Color(0xFF00251A),
    background = Ink,
    onBackground = Mist,
    surface = Charcoal,
    onSurface = Mist,
    surfaceVariant = CharcoalSoft,
    onSurfaceVariant = Slate,
    outline = Color(0xFF2A3440)
)

private val LightScheme = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB8F5DE),
    onPrimaryContainer = Color(0xFF00251A),
    secondary = Emerald,
    onSecondary = Color.White,
    background = Color(0xFFF7FAF8),
    onBackground = Color(0xFF0B1210),
    surface = Color.White,
    onSurface = Color(0xFF0B1210),
    surfaceVariant = Color(0xFFE6EFEA),
    onSurfaceVariant = Color(0xFF44524C),
    outline = Color(0xFFC9D8D1)
)

private val EmeraldTypography = Typography(
    displaySmall = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 15.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    bodySmall = TextStyle(fontSize = 12.sp),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp)
)

@Composable
fun EmeraldTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = EmeraldTypography,
        content = content
    )
}

fun formatTime(ms: Long): String {
    if (ms <= 0) return "0:00"
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return if (minutes >= 60) {
        val hours = minutes / 60
        val rest = minutes % 60
        "%d:%02d:%02d".format(hours, rest, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}
