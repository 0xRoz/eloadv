package br.com.eloadv.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF101E35)
private val LightScheme = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE9F0FF),
    onPrimaryContainer = Navy,
    secondaryContainer = Color(0xFFE9F0FF),
    onSecondaryContainer = Color(0xFF2563EB),
    background = Color(0xFFF5F7FB),
    onBackground = Navy,
    surface = Color.White,
    surfaceContainer = Color.White,
    onSurface = Navy,
    onSurfaceVariant = Color(0xFF52627A),
    outline = Color(0xFFDFE6EF),
    outlineVariant = Color(0xFFDFE6EF),
    error = Color(0xFFB91C1C),
)
private val DarkScheme = darkColorScheme(
    primary = Color(0xFF8AB4FF),
    onPrimary = Color(0xFF102243),
    primaryContainer = Color(0xFF233B65),
    onPrimaryContainer = Color(0xFFECF2FC),
    secondaryContainer = Color(0xFF233B65),
    onSecondaryContainer = Color(0xFF8AB4FF),
    background = Color(0xFF101827),
    onBackground = Color(0xFFECF2FC),
    surface = Color(0xFF1A273A),
    surfaceContainer = Color(0xFF1A273A),
    onSurface = Color(0xFFECF2FC),
    onSurfaceVariant = Color(0xFFB2C1D6),
    outline = Color(0xFF35445B),
    outlineVariant = Color(0xFF35445B),
    error = Color(0xFFFCA5A5),
)

internal data class StatusColors(val success: Color, val warning: Color)

internal val LocalStatusColors = staticCompositionLocalOf {
    StatusColors(Color(0xFF15803D), Color(0xFF92500D))
}

internal val HeroBackground = Navy
internal val HeroSecondary = Color(0xFFC5D5ED)

private fun text(size: Int, height: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = FontFamily.Default,
    fontSize = size.sp,
    lineHeight = height.sp,
    fontWeight = weight,
)

private val Type = Typography(
    headlineMedium = text(28, 34, FontWeight.Bold).copy(letterSpacing = (-0.55).sp),
    titleLarge = text(21, 27, FontWeight.Bold),
    titleMedium = text(16, 22, FontWeight.Bold),
    bodyLarge = text(16, 23),
    bodyMedium = text(14, 20),
    bodySmall = text(12, 17),
    labelLarge = text(14, 20, FontWeight.Bold),
    labelMedium = text(12, 16, FontWeight.Medium),
    labelSmall = text(11, 15, FontWeight.Bold),
)

@Composable
fun EloAdvTheme(dark: Boolean, content: @Composable () -> Unit) {
    val indicators = if (dark) StatusColors(Color(0xFF86EFAC), Color(0xFFFCD34D))
    else StatusColors(Color(0xFF15803D), Color(0xFF92500D))
    CompositionLocalProvider(LocalStatusColors provides indicators) {
        MaterialTheme(colorScheme = if (dark) DarkScheme else LightScheme, typography = Type, content = content)
    }
}
