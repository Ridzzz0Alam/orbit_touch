package com.orbittouch.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DarkColors = darkColorScheme(
    primary = Color(0xFF6EB6FF),
    onPrimary = Color(0xFF002B52),
    primaryContainer = Color(0xFF143A66),
    onPrimaryContainer = Color(0xFFD6EAFF),
    secondary = Color(0xFF7BE3CF),
    onSecondary = Color(0xFF00382F),
    secondaryContainer = Color(0xFF133B35),
    onSecondaryContainer = Color(0xFFC4F7EC),
    tertiary = Color(0xFFB7A6FF),
    onTertiary = Color(0xFF241063),
    background = Color(0xFF0B0D12),
    onBackground = Color(0xFFF1F4FA),
    surface = Color(0xFF0B0D12),
    onSurface = Color(0xFFF1F4FA),
    surfaceVariant = Color(0xFF212636),
    onSurfaceVariant = Color(0xFF99A3B8),
    surfaceContainerLowest = Color(0xFF07090D),
    surfaceContainerLow = Color(0xFF12151D),
    surfaceContainer = Color(0xFF171B25),
    surfaceContainerHigh = Color(0xFF1E2330),
    surfaceContainerHighest = Color(0xFF262C3C),
    outline = Color(0xFF3E465C),
    outlineVariant = Color(0xFF262D3F),
    error = Color(0xFFFF7B7B),
    onError = Color(0xFF540A0D),
    errorContainer = Color(0xFF4C1B1E),
    onErrorContainer = Color(0xFFFFDAD8),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF2260E5),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE7FF),
    onPrimaryContainer = Color(0xFF001C52),
    secondary = Color(0xFF0C7B6E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFC8F2EA),
    onSecondaryContainer = Color(0xFF002621),
    tertiary = Color(0xFF6348DC),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF2F5FA),
    onBackground = Color(0xFF111520),
    surface = Color(0xFFF2F5FA),
    onSurface = Color(0xFF111520),
    surfaceVariant = Color(0xFFE4EAF5),
    onSurfaceVariant = Color(0xFF556075),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFBFD),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEAEEF7),
    surfaceContainerHighest = Color(0xFFE0E6F2),
    outline = Color(0xFFB4C0D4),
    outlineVariant = Color(0xFFDCE3F0),
    error = Color(0xFFC93232),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE0E0),
    onErrorContainer = Color(0xFF4A0A0A),
)

private val OrbitTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp,
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 21.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.3.sp,
    ),
)

private val OrbitShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Accent colors for live status indicators (high contrast in both light & dark themes). */
object OrbitStatusColors {
    @Composable
    fun active(): Color = if (isSystemInDarkTheme()) Color(0xFF4ADE80) else Color(0xFF0A6644)

    @Composable
    fun warning(): Color = if (isSystemInDarkTheme()) Color(0xFFFBBF24) else Color(0xFF9A5200)
}

@Composable
fun OrbitTouchTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = OrbitTypography,
        shapes = OrbitShapes,
        content = content,
    )
}
