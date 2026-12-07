package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

data class SaraswatiExtendedColors(
    val isDark: Boolean,
    val deepIndigo: Color,
    val saffron: Color,
    val saffronContainer: Color,
    val emerald: Color,
    val emeraldContainer: Color,
    val cardBorder: Color,
    val mutedText: Color,
    val subtleSurface: Color,
)

val LocalCrestLogoUrl = staticCompositionLocalOf<String?> { null }

val LocalSaraswatiColors = staticCompositionLocalOf {
    SaraswatiExtendedColors(
        isDark = false,
        deepIndigo = IndigoDeep,
        saffron = SaffronAmber,
        saffronContainer = Color(0xFFFEF3C7),
        emerald = EmeraldAccent,
        emeraldContainer = Color(0xFFD1FAE5),
        cardBorder = LightBorder,
        mutedText = LightOnSurfaceMuted,
        subtleSurface = LightSurfaceVariant,
    )
}

private val LightColors = lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = IndigoMidnight,
    secondary = SaffronAmber,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF78350F),
    tertiary = EmeraldAccent,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightBorder,
    outlineVariant = Color(0xFFF1F5F9),
    error = RoseError,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337),
)

private val DarkColors = darkColorScheme(
    primary = IndigoSoft,
    onPrimary = IndigoMidnight,
    primaryContainer = IndigoDeep,
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = SaffronGold,
    onSecondary = Color(0xFF451A03),
    secondaryContainer = Color(0xFF78350F),
    onSecondaryContainer = Color(0xFFFEF3C7),
    tertiary = EmeraldAccent,
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkBorder,
    outlineVariant = Color(0xFF1E293B),
    error = RoseDark,
    onError = Color(0xFF4C0519),
    errorContainer = Color(0xFF881337),
    onErrorContainer = Color(0xFFFFE4E6),
)

val SaraswatiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SaraswatiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val targetScheme = if (darkTheme) DarkColors else LightColors
    val animSpec = tween<Color>(durationMillis = 260)

    val animatedScheme = targetScheme.copy(
        background = animateColorAsState(targetScheme.background, animSpec, label = "bg").value,
        surface = animateColorAsState(targetScheme.surface, animSpec, label = "surface").value,
        surfaceVariant = animateColorAsState(targetScheme.surfaceVariant, animSpec, label = "surfaceVar").value,
        onBackground = animateColorAsState(targetScheme.onBackground, animSpec, label = "onBg").value,
        onSurface = animateColorAsState(targetScheme.onSurface, animSpec, label = "onSurface").value,
    )

    val extended = if (darkTheme) {
        SaraswatiExtendedColors(
            isDark = true,
            deepIndigo = IndigoSoft,
            saffron = SaffronGold,
            saffronContainer = Color(0xFF451A03),
            emerald = EmeraldAccent,
            emeraldContainer = Color(0xFF064E3B),
            cardBorder = DarkBorder,
            mutedText = DarkOnSurfaceMuted,
            subtleSurface = DarkSurfaceVariant,
        )
    } else {
        SaraswatiExtendedColors(
            isDark = false,
            deepIndigo = IndigoDeep,
            saffron = SaffronAmber,
            saffronContainer = Color(0xFFFEF3C7),
            emerald = EmeraldAccent,
            emeraldContainer = Color(0xFFD1FAE5),
            cardBorder = LightBorder,
            mutedText = LightOnSurfaceMuted,
            subtleSurface = LightSurfaceVariant,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalSaraswatiColors provides extended) {
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = Typography,
            shapes = SaraswatiShapes,
            content = content,
        )
    }
}
