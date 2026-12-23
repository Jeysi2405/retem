package com.retem.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val RetemBlack = Color(0xFF000000)
val RetemSurface = Color(0xFF0E1117)
val RetemCard = Color(0xFF141922)
val RetemCardBorder = Color(0xFF232B3A)
val RetemBlue = Color(0xFF2F80ED)
val RetemBlueLight = Color(0xFF60A5FA)
val RetemBlueSubtle = Color(0xFF13233C)
val RetemWhite = Color(0xFFFFFFFF)
val RetemTextSecondary = Color(0xFF94A3B8)
val RetemSuccess = Color(0xFF22C55E)
val RetemWarning = Color(0xFFF59E0B)
val RetemDanger = Color(0xFFEF4444)

private val RetemColorScheme = darkColorScheme(
    primary = RetemBlue,
    onPrimary = RetemWhite,
    primaryContainer = RetemBlueSubtle,
    onPrimaryContainer = RetemBlueLight,
    secondary = RetemBlueLight,
    onSecondary = RetemBlack,
    background = RetemBlack,
    onBackground = RetemWhite,
    surface = RetemSurface,
    onSurface = RetemWhite,
    surfaceVariant = RetemCard,
    onSurfaceVariant = RetemTextSecondary,
    outline = RetemCardBorder,
    error = RetemDanger,
    onError = RetemWhite
)

private val RetemTypography = Typography(
    displaySmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        letterSpacing = (-0.5).sp,
        color = RetemWhite
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        letterSpacing = (-0.3).sp,
        color = RetemWhite
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        color = RetemWhite
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        color = RetemWhite
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        color = RetemWhite
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        color = RetemTextSecondary
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.4.sp,
        color = RetemTextSecondary
    )
)

@Composable
fun RetemTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RetemColorScheme,
        typography = RetemTypography,
        content = content
    )
}
