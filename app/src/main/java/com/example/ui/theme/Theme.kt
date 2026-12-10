package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val SscmDarkColorScheme = darkColorScheme(
    primary = OneUiCobaltLight,
    onPrimary = Color(0xFF002D6F),
    primaryContainer = Color(0xFF0A397A),
    onPrimaryContainer = Color(0xFFDCE8FF),
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF003731),
    secondaryContainer = Color(0xFF0F4C45),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = Color(0xFFFBBF24),
    background = OneUiSurfaceDark,
    onBackground = Color(0xFFE6EDF3),
    surface = OneUiCardDark,
    onSurface = Color(0xFFE6EDF3),
    surfaceVariant = Color(0xFF212B3A),
    onSurfaceVariant = Color(0xFFA6B4C8),
    error = Color(0xFFF87171),
    errorContainer = Color(0xFF5C1818),
    onErrorContainer = Color(0xFFFEE2E2)
)

private val SscmLightColorScheme = lightColorScheme(
    primary = OneUiCobalt,
    onPrimary = Color.White,
    primaryContainer = OneUiSkyContainer,
    onPrimaryContainer = Color(0xFF001C4D),
    secondary = SafeTeal,
    onSecondary = Color.White,
    secondaryContainer = SafeTealContainer,
    onSecondaryContainer = Color(0xFF00201C),
    tertiary = WarnAmber,
    background = OneUiSurfaceLight,
    onBackground = Color(0xFF111827),
    surface = OneUiCardLight,
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFE5ECF6),
    onSurfaceVariant = Color(0xFF475569),
    error = DangerCrimson,
    errorContainer = DangerCrimsonContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

// One UI signature generous rounded cards (22dp-26dp)
val OneUiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun SscmTheme(
    themeMode: String = "SYSTEM",
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        "DARK" -> true
        "LIGHT" -> false
        else -> systemDark
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        useDark -> SscmDarkColorScheme
        else -> SscmLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = OneUiShapes,
        content = content
    )
}
