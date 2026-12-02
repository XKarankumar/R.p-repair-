package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = BrandRoyalBlue,
    onPrimary = Color.White,
    primaryContainer = BrandSkyLight,
    onPrimaryContainer = BrandRoyalBlueDark,
    secondary = BrandSkyBlue,
    onSecondary = Color.White,
    secondaryContainer = BrandSurfaceTonal,
    onSecondaryContainer = BrandRoyalBlue,
    tertiary = StatusPaidGreen,
    onTertiary = Color.White,
    tertiaryContainer = StatusPaidBg,
    onTertiaryContainer = StatusPaidGreen,
    background = BrandIceBackground,
    onBackground = TextPrimary,
    surface = BrandSurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = BrandSurfaceTonal,
    onSurfaceVariant = TextSecondary,
    outline = OutlineSoft,
    error = StatusUnpaidRed,
    onError = Color.White,
    errorContainer = StatusUnpaidBg,
    onErrorContainer = StatusUnpaidRed
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = BrandRoyalBlueDark,
    onPrimaryContainer = BrandSkyLight,
    secondary = BrandSkyBlue,
    onSecondary = Color.White,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = BrandSkyLight,
    tertiary = Color(0xFF4DB6AC),
    onTertiary = Color(0xFF00251F),
    background = DarkBackground,
    onBackground = Color(0xFFE2E8F0),
    surface = DarkSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = DarkOutline,
    error = Color(0xFFEF5350),
    onError = Color.White
)

val RPShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun RPPhoneRepairTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = RPShapes,
        content = content
    )
}
