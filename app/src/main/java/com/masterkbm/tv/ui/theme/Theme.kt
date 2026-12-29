package com.masterkbm.tv.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val TvBg = Color(0xFF070C17)
val TvSurface = Color(0xFF101828)
val TvSurfaceElevated = Color(0xFF182235)
val TvBorder = Color(0xFF24324A)
val TvCyan = Color(0xFF22D3EE)
val TvCyanDim = Color(0xFF0E7490)
val TvAmber = Color(0xFFF59E0B)
val TvGreen = Color(0xFF10B981)
val TvRed = Color(0xFFEF4444)
val TvTextPrimary = Color(0xFFF8FAFC)
val TvTextSecondary = Color(0xFF94A3B8)

private val MasterKbmColorScheme = darkColorScheme(
    primary = TvCyan,
    onPrimary = Color(0xFF042F2E),
    secondary = TvAmber,
    onSecondary = Color(0xFF1F1300),
    background = TvBg,
    onBackground = TvTextPrimary,
    surface = TvSurface,
    onSurface = TvTextPrimary,
    surfaceVariant = TvSurfaceElevated,
    onSurfaceVariant = TvTextSecondary,
    error = TvRed
)

private val MasterKbmTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold,
        color = TvTextPrimary,
        letterSpacing = (-0.5).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = TvTextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        color = TvTextSecondary,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = TvCyan
    )
)

@Composable
fun MasterKbmTvTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MasterKbmColorScheme,
        typography = MasterKbmTypography,
        content = content
    )
}
