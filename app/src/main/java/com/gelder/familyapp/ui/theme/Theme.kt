package com.gelder.familyapp.ui.theme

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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Soft pastel palette
val Lavender = Color(0xFFB8A9F0)
val LavenderDeep = Color(0xFF6C5BC4)
val Mint = Color(0xFFB5EAD7)
val Peach = Color(0xFFFFD6BA)
val Blush = Color(0xFFFFC8DD)
val Sky = Color(0xFFBDE0FE)
val Butter = Color(0xFFFFF1B5)
val Lilac = Color(0xFFE2D4F7)
val Sage = Color(0xFFCDE6C2)
val Coral = Color(0xFFFFB4A2)
val Cream = Color(0xFFFFFBF7)
val Ink = Color(0xFF2E2A3B)

private val LightColors = lightColorScheme(
    primary = LavenderDeep,
    onPrimary = Color.White,
    primaryContainer = Lavender,
    onPrimaryContainer = Ink,
    secondary = Color(0xFF4F9C84),
    secondaryContainer = Mint,
    onSecondaryContainer = Ink,
    tertiary = Color(0xFFD1708F),
    tertiaryContainer = Blush,
    onTertiaryContainer = Ink,
    background = Cream,
    onBackground = Ink,
    surface = Cream,
    onSurface = Ink,
    surfaceVariant = Lilac,
    onSurfaceVariant = Color(0xFF5A5468),
    surfaceContainer = Color(0xFFF6F0FB),
)

private val DarkColors = darkColorScheme(
    primary = Lavender,
    onPrimary = Ink,
    primaryContainer = Color(0xFF4A3F86),
    secondary = Mint,
    secondaryContainer = Color(0xFF2F5E50),
    tertiary = Blush,
    tertiaryContainer = Color(0xFF7A3D55),
    background = Color(0xFF1C1A24),
    surface = Color(0xFF1C1A24),
    surfaceVariant = Color(0xFF332E40),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 16.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
)

@Composable
fun FamilyTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        shapes = AppShapes,
        typography = AppTypography,
        content = content,
    )
}
