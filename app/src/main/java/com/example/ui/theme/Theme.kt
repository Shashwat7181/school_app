package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.model.FestivalDetectionResult

data class SaraswatiExtendedColors(
    val isDark: Boolean,
    val deepIndigo: Color,
    val heroStart: Color = IndigoMidnight,
    val heroEnd: Color = IndigoDeep,
    val saffron: Color,
    val saffronGold: Color = SaffronGold,
    val saffronContainer: Color,
    val emerald: Color,
    val emeraldContainer: Color,
    val cardBorder: Color,
    val mutedText: Color,
    val subtleSurface: Color,
    val festivalActive: Boolean = false,
)

val LocalCrestLogoUrl = staticCompositionLocalOf<String?> { null }
val LocalActiveFestival = staticCompositionLocalOf<FestivalDetectionResult?> { null }

val LocalSaraswatiColors = staticCompositionLocalOf {
    SaraswatiExtendedColors(
        isDark = false,
        deepIndigo = IndigoDeep,
        heroStart = IndigoMidnight,
        heroEnd = IndigoDeep,
        saffron = SaffronAmber,
        saffronGold = SaffronGold,
        saffronContainer = Color(0xFFFEF3C7),
        emerald = EmeraldAccent,
        emeraldContainer = Color(0xFFD1FAE5),
        cardBorder = LightBorder,
        mutedText = LightOnSurfaceMuted,
        subtleSurface = LightSurfaceVariant,
        festivalActive = false,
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

private fun buildFestivalColorScheme(
    darkTheme: Boolean,
    festival: FestivalDetectionResult?,
): ColorScheme {
    val f = festival?.festival ?: return if (darkTheme) DarkColors else LightColors
    return if (darkTheme) {
        val primary = Color(f.darkPrimaryHex)
        val deep = Color(f.darkDeepHex)
        val secondary = Color(f.darkSecondaryHex)
        val bg = Color(f.darkBgHex)
        val surf = Color(f.darkSurfaceHex)
        val surfVar = Color(f.darkSurfaceVariantHex)
        val border = Color(f.darkBorderHex)
        DarkColors.copy(
            primary = primary,
            onPrimary = Color(f.lightMidnightHex),
            primaryContainer = deep,
            onPrimaryContainer = Color.White,
            secondary = secondary,
            secondaryContainer = lerp(deep, secondary, 0.32f),
            onSecondaryContainer = Color.White,
            tertiary = Color(f.lightTertiaryHex),
            background = bg,
            surface = surf,
            surfaceVariant = surfVar,
            outline = border,
            outlineVariant = surfVar,
        )
    } else {
        val primary = Color(f.lightPrimaryHex)
        val deep = Color(f.lightDeepHex)
        val midnight = Color(f.lightMidnightHex)
        val secondary = Color(f.lightSecondaryHex)
        val bg = Color(f.lightBgHex)
        val surf = Color(f.lightSurfaceHex)
        val surfVar = Color(f.lightSurfaceVariantHex)
        val border = Color(f.lightBorderHex)
        LightColors.copy(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = lerp(Color.White, primary, 0.16f),
            onPrimaryContainer = midnight,
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = lerp(Color.White, Color(f.lightSecondaryBrightHex), 0.22f),
            onSecondaryContainer = midnight,
            tertiary = Color(f.lightTertiaryHex),
            background = bg,
            surface = surf,
            surfaceVariant = surfVar,
            outline = border,
            outlineVariant = surfVar,
        )
    }
}

private fun buildFestivalExtendedColors(
    darkTheme: Boolean,
    festival: FestivalDetectionResult?,
): SaraswatiExtendedColors {
    val f = festival?.festival
    if (f == null) {
        return if (darkTheme) {
            SaraswatiExtendedColors(
                isDark = true,
                deepIndigo = IndigoSoft,
                heroStart = IndigoMidnight,
                heroEnd = IndigoDeep,
                saffron = SaffronGold,
                saffronGold = SaffronGold,
                saffronContainer = Color(0xFF451A03),
                emerald = EmeraldAccent,
                emeraldContainer = Color(0xFF064E3B),
                cardBorder = DarkBorder,
                mutedText = DarkOnSurfaceMuted,
                subtleSurface = DarkSurfaceVariant,
                festivalActive = false,
            )
        } else {
            SaraswatiExtendedColors(
                isDark = false,
                deepIndigo = IndigoDeep,
                heroStart = IndigoMidnight,
                heroEnd = IndigoDeep,
                saffron = SaffronAmber,
                saffronGold = SaffronGold,
                saffronContainer = Color(0xFFFEF3C7),
                emerald = EmeraldAccent,
                emeraldContainer = Color(0xFFD1FAE5),
                cardBorder = LightBorder,
                mutedText = LightOnSurfaceMuted,
                subtleSurface = LightSurfaceVariant,
                festivalActive = false,
            )
        }
    }

    return if (darkTheme) {
        val accentStart = Color(f.accentStartHex)
        val accentEnd = Color(f.accentEndHex)
        SaraswatiExtendedColors(
            isDark = true,
            deepIndigo = Color(f.darkPrimaryHex),
            heroStart = lerp(Color(f.darkBgHex), accentStart, 0.45f),
            heroEnd = Color(f.darkDeepHex),
            saffron = Color(f.darkSecondaryHex),
            saffronGold = Color(f.lightSecondaryGoldHex),
            saffronContainer = lerp(Color(f.darkBgHex), accentEnd, 0.28f),
            emerald = EmeraldAccent,
            emeraldContainer = Color(0xFF064E3B),
            cardBorder = Color(f.darkBorderHex),
            mutedText = DarkOnSurfaceMuted,
            subtleSurface = Color(f.darkSurfaceVariantHex),
            festivalActive = true,
        )
    } else {
        val secBright = Color(f.lightSecondaryBrightHex)
        SaraswatiExtendedColors(
            isDark = false,
            deepIndigo = Color(f.lightDeepHex),
            heroStart = Color(f.lightMidnightHex),
            heroEnd = Color(f.lightDeepHex),
            saffron = secBright,
            saffronGold = Color(f.lightSecondaryGoldHex),
            saffronContainer = lerp(Color.White, secBright, 0.20f),
            emerald = Color(f.lightTertiaryHex),
            emeraldContainer = Color(0xFFD1FAE5),
            cardBorder = Color(f.lightBorderHex),
            mutedText = LightOnSurfaceMuted,
            subtleSurface = Color(f.lightSurfaceVariantHex),
            festivalActive = true,
        )
    }
}

@Composable
fun SaraswatiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    activeFestival: FestivalDetectionResult? = null,
    content: @Composable () -> Unit,
) {
    val targetScheme = remember(darkTheme, activeFestival?.festival?.id) {
        buildFestivalColorScheme(darkTheme, activeFestival)
    }
    val targetExtended = remember(darkTheme, activeFestival?.festival?.id) {
        buildFestivalExtendedColors(darkTheme, activeFestival)
    }

    val animSpec = tween<Color>(durationMillis = 200)

    val animatedScheme = targetScheme.copy(
        primary = animateColorAsState(targetScheme.primary, animSpec, label = "primary").value,
        primaryContainer = animateColorAsState(targetScheme.primaryContainer, animSpec, label = "primaryCont").value,
        secondary = animateColorAsState(targetScheme.secondary, animSpec, label = "secondary").value,
        secondaryContainer = animateColorAsState(targetScheme.secondaryContainer, animSpec, label = "secondaryCont").value,
        tertiary = animateColorAsState(targetScheme.tertiary, animSpec, label = "tertiary").value,
        background = animateColorAsState(targetScheme.background, animSpec, label = "bg").value,
        surface = animateColorAsState(targetScheme.surface, animSpec, label = "surface").value,
        surfaceVariant = animateColorAsState(targetScheme.surfaceVariant, animSpec, label = "surfaceVar").value,
        outline = animateColorAsState(targetScheme.outline, animSpec, label = "outline").value,
        onBackground = animateColorAsState(targetScheme.onBackground, animSpec, label = "onBg").value,
        onSurface = animateColorAsState(targetScheme.onSurface, animSpec, label = "onSurface").value,
    )

    val extended = targetExtended.copy(
        deepIndigo = animateColorAsState(targetExtended.deepIndigo, animSpec, label = "deepIndigo").value,
        heroStart = animateColorAsState(targetExtended.heroStart, animSpec, label = "heroStart").value,
        heroEnd = animateColorAsState(targetExtended.heroEnd, animSpec, label = "heroEnd").value,
        saffron = animateColorAsState(targetExtended.saffron, animSpec, label = "saffron").value,
        saffronGold = animateColorAsState(targetExtended.saffronGold, animSpec, label = "saffronGold").value,
        saffronContainer = animateColorAsState(targetExtended.saffronContainer, animSpec, label = "saffronCont").value,
        cardBorder = animateColorAsState(targetExtended.cardBorder, animSpec, label = "cardBorder").value,
        subtleSurface = animateColorAsState(targetExtended.subtleSurface, animSpec, label = "subtleSurf").value,
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalSaraswatiColors provides extended,
        LocalActiveFestival provides activeFestival,
    ) {
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = Typography,
            shapes = SaraswatiShapes,
            content = content,
        )
    }
}
