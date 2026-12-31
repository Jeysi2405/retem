package com.retem.app.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.retem.app.R
import kotlin.math.max

val RetemBlack = Color(0xFF000000)
val RetemSurface = Color(0xFF0B0E13)
val RetemCard = Color(0xD910151E)
val RetemCardSolid = Color(0xFF10151E)
val RetemCardElevated = Color(0xFF161D29)
val RetemCardBorder = Color(0xFF1E2634)
val RetemDivider = Color(0xFF1A2230)
val RetemBlue = Color(0xFF2F80ED)
val RetemBlueLight = Color(0xFF60A5FA)
val RetemBlueSubtle = Color(0xFF13233C)
val RetemWhite = Color(0xFFFFFFFF)
val RetemTextSecondary = Color(0xFF8E9BB0)
val RetemTextMuted = Color(0xFF647187)
val RetemSuccess = Color(0xFF22C55E)
val RetemDanger = Color(0xFFEF4444)

val RetemScreenPadding = 20.dp
val RetemCardRadius = 22.dp
val RetemInputRadius = 16.dp
val RetemFloatingNavClearance = 104.dp

val GoogleSans = FontFamily(
    Font(R.font.google_sans_regular, FontWeight.Normal),
    Font(R.font.google_sans_medium, FontWeight.Medium),
    Font(R.font.google_sans_semibold, FontWeight.SemiBold),
    Font(R.font.google_sans_bold, FontWeight.Bold)
)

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
    surfaceVariant = RetemCardSolid,
    onSurfaceVariant = RetemTextSecondary,
    outline = RetemCardBorder,
    error = RetemDanger,
    onError = RetemWhite
)

private val RetemTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Bold,
        fontSize = 38.sp,
        lineHeight = 44.sp,
        letterSpacing = (-1.0).sp,
        fontFeatureSettings = "tnum",
        color = RetemWhite
    ),
    displaySmall = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.6).sp,
        fontFeatureSettings = "tnum",
        color = RetemWhite
    ),
    headlineMedium = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum",
        color = RetemWhite
    ),
    titleLarge = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum",
        color = RetemWhite
    ),
    titleMedium = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum",
        color = RetemWhite
    ),
    bodyLarge = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = RetemWhite
    ),
    bodyMedium = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = RetemTextSecondary
    ),
    labelLarge = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        color = RetemWhite
    ),
    labelMedium = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum",
        color = RetemTextSecondary
    ),
    labelSmall = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.3.sp,
        fontFeatureSettings = "tnum",
        color = RetemTextSecondary
    )
)

@Composable
fun RetemDotVignetteBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(RetemBlack)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val spacingPx = 20.dp.toPx()
            val dotRadius = 1.0.dp.toPx()
            val dotColor = Color(0xFF242E40)

            var y = spacingPx / 2f
            while (y < size.height) {
                var x = spacingPx / 2f
                while (x < size.width) {
                    drawCircle(
                        color = dotColor,
                        radius = dotRadius,
                        center = Offset(x, y)
                    )
                    x += spacingPx
                }
                y += spacingPx
            }

            // Vignette radial gradient fading dots smoothly into deep black edges
            val center = Offset(size.width * 0.5f, size.height * 0.36f)
            val radius = max(size.width, size.height) * 0.76f
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.45f to Color(0x30000000),
                        0.76f to Color(0xC4000000),
                        1.0f to Color(0xF7000000)
                    ),
                    center = center,
                    radius = radius
                )
            )
        }
        content()
    }
}

@Composable
fun RetemTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RetemColorScheme,
        typography = RetemTypography,
        content = content
    )
}
