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
val RetemSurface = Color(0xFF0C0F14)
val RetemCard = Color(0xCC11161F)
val RetemCardSolid = Color(0xFF11161F)
val RetemCardBorder = Color(0xFF1F2735)
val RetemBlue = Color(0xFF2F80ED)
val RetemBlueLight = Color(0xFF60A5FA)
val RetemBlueSubtle = Color(0xFF112038)
val RetemWhite = Color(0xFFFFFFFF)
val RetemTextSecondary = Color(0xFF8B98AD)
val RetemSuccess = Color(0xFF22C55E)
val RetemDanger = Color(0xFFEF4444)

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
        fontSize = 40.sp,
        letterSpacing = (-1.0).sp,
        color = RetemWhite
    ),
    displaySmall = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        letterSpacing = (-0.6).sp,
        color = RetemWhite
    ),
    headlineMedium = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        letterSpacing = (-0.3).sp,
        color = RetemWhite
    ),
    titleLarge = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        color = RetemWhite
    ),
    titleMedium = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        color = RetemWhite
    ),
    bodyLarge = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        color = RetemWhite
    ),
    bodyMedium = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        color = RetemTextSecondary
    ),
    labelLarge = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        color = RetemWhite
    ),
    labelMedium = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.2.sp,
        color = RetemTextSecondary
    ),
    labelSmall = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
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
            val spacingPx = 18.dp.toPx()
            val dotRadius = 1.15.dp.toPx()
            val dotColor = Color(0xFF2B3548)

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
            val center = Offset(size.width * 0.5f, size.height * 0.38f)
            val radius = max(size.width, size.height) * 0.78f
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.45f to Color(0x28000000),
                        0.78f to Color(0xBB000000),
                        1.0f to Color(0xF5000000)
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
