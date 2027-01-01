@file:Suppress("MatchingDeclarationName")

package com.wit.jasonfagerberg.nightsout.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wit.jasonfagerberg.nightsout.home.BacState

/** Semantic BAC status colors, independent of the M3 scheme so they stay stable in both themes. */
data class NightsOutColors(
    val sober: Color,
    val low: Color,
    val moderate: Color,
    val overLimit: Color
)

val LocalNightsOutColors = staticCompositionLocalOf<NightsOutColors> {
    error("No NightsOutColors provided; wrap content in NightsOutTheme")
}

@Suppress("MagicNumber")
val LightNightsOutColors = NightsOutColors(
    sober = Color(0xFF1F8A4D),
    low = Color(0xFF9A6B00),
    moderate = Color(0xFFB85C0D),
    overLimit = Color(0xFFC23A43)
)

@Suppress("MagicNumber")
val DarkNightsOutColors = NightsOutColors(
    sober = Color(0xFF5ECB8D),
    low = Color(0xFFE8C15A),
    moderate = Color(0xFFE9984F),
    overLimit = Color(0xFFEF7D85)
)

/** Maps the existing BAC thresholds onto the four semantic status tokens. */
fun BacState.semanticColor(colors: NightsOutColors): Color = when (this) {
    BacState.Sober -> colors.sober
    BacState.Tipsy -> colors.low
    BacState.Drunk -> colors.moderate
    BacState.ShitFaced, BacState.InDanger, BacState.Dead -> colors.overLimit
}

@Composable
fun NightsOutTheme(
    darkMode: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dynamicColor ->
            if (darkMode) dynamicDarkColorScheme(LocalContext.current)
            else dynamicLightColorScheme(LocalContext.current)
        darkMode -> DarkColors
        else -> LightColors
    }
    val nightsOutColors = if (darkMode) DarkNightsOutColors else LightNightsOutColors

    CompositionLocalProvider(LocalNightsOutColors provides nightsOutColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = composeTypography(),
            shapes = composeShapes(),
            content = content
        )
    }
}

@Suppress("MagicNumber")
private val LightColors = lightColorScheme(
    primary = Color(0xFF2F5BE0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE6FF),
    onPrimaryContainer = Color(0xFF1D3A8F),
    inversePrimary = Color(0xFFB9C9FF),
    secondary = Color(0xFF4A6472),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDFF0EA),
    onSecondaryContainer = Color(0xFF1D4A3E),
    tertiary = Color(0xFF1D7A5F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD2EEE2),
    onTertiaryContainer = Color(0xFF0F3D2E),
    background = Color(0xFFF7F8F9),
    onBackground = Color(0xFF1A1C1E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1C1E),
    onSurfaceVariant = Color(0xFF5C646D),
    surfaceVariant = Color(0xFFEEF0F3),
    surfaceDim = Color(0xFFDDE1E6),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F5F7),
    surfaceContainer = Color(0xFFEEF0F3),
    surfaceContainerHigh = Color(0xFFE6E9EE),
    surfaceContainerHighest = Color(0xFFDCE0E6),
    error = Color(0xFFC23A43),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDF),
    onErrorContainer = Color(0xFF5F1013),
    outline = Color(0xFFCDD3D9),
    outlineVariant = Color(0xFFE1E5E9)
)

@Suppress("MagicNumber")
private val DarkColors = darkColorScheme(
    primary = Color(0xFFB9C9FF),
    onPrimary = Color(0xFF12204D),
    primaryContainer = Color(0xFF2D3C63),
    onPrimaryContainer = Color(0xFFDBE6FF),
    inversePrimary = Color(0xFF2F5BE0),
    secondary = Color(0xFFA8C8D8),
    onSecondary = Color(0xFF12303E),
    secondaryContainer = Color(0xFF25343A),
    onSecondaryContainer = Color(0xFFCFE8E2),
    tertiary = Color(0xFF7FD1B8),
    onTertiary = Color(0xFF0B2E22),
    tertiaryContainer = Color(0xFF17473A),
    onTertiaryContainer = Color(0xFFBFE8D8),
    background = Color(0xFF121417),
    onBackground = Color(0xFFE7E9EC),
    surface = Color(0xFF1B1E23),
    onSurface = Color(0xFFE7E9EC),
    onSurfaceVariant = Color(0xFFA9AFB9),
    surfaceVariant = Color(0xFF22262D),
    surfaceDim = Color(0xFF121417),
    surfaceBright = Color(0xFF2A2F38),
    surfaceContainerLowest = Color(0xFF0E1013),
    surfaceContainerLow = Color(0xFF191C21),
    surfaceContainer = Color(0xFF22262D),
    surfaceContainerHigh = Color(0xFF2A2F38),
    surfaceContainerHighest = Color(0xFF333947),
    error = Color(0xFFEF7D85),
    onError = Color(0xFF4A0E14),
    errorContainer = Color(0xFF5C2026),
    onErrorContainer = Color(0xFFF9DEDF),
    outline = Color(0xFF3B424D),
    outlineVariant = Color(0xFF2C323B)
)

private fun TextStyle.tnum(): TextStyle = copy(fontFeatureSettings = "tnum")

private fun style(size: Float, weight: FontWeight, tabular: Boolean = true): TextStyle {
    val base = TextStyle(
        fontFamily = FontFamily.Default,
        fontSize = size.sp,
        fontWeight = weight
    )
    return if (tabular) base.tnum() else base
}

@Suppress("MagicNumber")
fun composeTypography() = Typography(
    displayLarge = style(57f, FontWeight.Bold),
    displayMedium = style(45f, FontWeight.Bold),
    displaySmall = style(36f, FontWeight.Bold),
    headlineLarge = style(32f, FontWeight.Bold),
    headlineMedium = style(28f, FontWeight.SemiBold),
    headlineSmall = style(24f, FontWeight.SemiBold),
    titleLarge = style(22f, FontWeight.Medium),
    titleMedium = style(16f, FontWeight.Medium),
    titleSmall = style(14f, FontWeight.Medium),
    bodyLarge = style(16f, FontWeight.Normal),
    bodyMedium = style(14f, FontWeight.Normal),
    bodySmall = style(12f, FontWeight.Normal),
    labelLarge = style(14f, FontWeight.Medium),
    labelMedium = style(12f, FontWeight.Medium),
    labelSmall = style(11f, FontWeight.Medium)
)

fun composeShapes() = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)
