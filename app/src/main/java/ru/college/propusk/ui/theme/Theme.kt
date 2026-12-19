package ru.college.propusk.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Navy = Color(0xFF1F4E79)
val StatusGreen = Color(0xFF2E7D32)
val StatusBlue = Color(0xFF1565C0)
val StatusGray = Color(0xFF616161)
val StatusRed = Color(0xFFC62828)
val StatusOrange = Color(0xFFEF6C00)

private val LightColors = lightColorScheme(
    primary = Navy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3E4F5),
    onPrimaryContainer = Color(0xFF0B2540),
    secondary = Color(0xFF4A6378),
    error = StatusRed,
    background = Color(0xFFF7F9FC),
    surface = Color.White
)

@Composable
fun PropuskTheme(content: @Composable () -> Unit) {
    // Цвета фиксированы: у пропуска должен быть один вид на всех телефонах поста.
    MaterialTheme(colorScheme = LightColors, content = content)
}
