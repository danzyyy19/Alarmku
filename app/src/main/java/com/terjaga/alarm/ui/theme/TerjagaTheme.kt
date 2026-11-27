package com.terjaga.alarm.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.terjaga.alarm.data.model.AppThemeId
import com.terjaga.alarm.data.model.ThemeBrightnessMode

@Immutable
data class TerjagaExtendedColors(
    val success: Color,
    val subtleSurface: Color,
    val border: Color
)

val LocalTerjagaColors = staticCompositionLocalOf {
    TerjagaExtendedColors(
        success = Color(0xFF4ADE80),
        subtleSurface = Color(0xFF22262C),
        border = Color(0xFF2B3039)
    )
}

data class ThemePaletteSpec(
    val lightScheme: ColorScheme,
    val darkScheme: ColorScheme,
    val lightExtended: TerjagaExtendedColors,
    val darkExtended: TerjagaExtendedColors,
    val previewSwatch: Color
)

object ThemeCatalog {
    val slate = ThemePaletteSpec(
        lightScheme = lightColorScheme(
            primary = Color(0xFFB54B0D),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFCEAD8),
            onPrimaryContainer = Color(0xFF692703),
            secondary = Color(0xFF525866),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFE7E7E0),
            onSecondaryContainer = Color(0xFF141619),
            background = Color(0xFFF7F7F5),
            onBackground = Color(0xFF141619),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF141619),
            surfaceVariant = Color(0xFFEFEFE9),
            onSurfaceVariant = Color(0xFF525866),
            outline = Color(0xFFE1E2DC),
            error = Color(0xFFB91C1C),
            onError = Color(0xFFFFFFFF)
        ),
        darkScheme = darkColorScheme(
            primary = Color(0xFFE8833A),
            onPrimary = Color(0xFF1A0C02),
            primaryContainer = Color(0xFF3B2313),
            onPrimaryContainer = Color(0xFFFAD2B4),
            secondary = Color(0xFF9AA3B2),
            onSecondary = Color(0xFF101215),
            secondaryContainer = Color(0xFF2A2F37),
            onSecondaryContainer = Color(0xFFF1F3F5),
            background = Color(0xFF101215),
            onBackground = Color(0xFFF1F3F5),
            surface = Color(0xFF191C21),
            onSurface = Color(0xFFF1F3F5),
            surfaceVariant = Color(0xFF22262C),
            onSurfaceVariant = Color(0xFF9AA3B2),
            outline = Color(0xFF2B3039),
            error = Color(0xFFF87171),
            onError = Color(0xFF240505)
        ),
        lightExtended = TerjagaExtendedColors(
            success = Color(0xFF166534),
            subtleSurface = Color(0xFFEFEFE9),
            border = Color(0xFFE1E2DC)
        ),
        darkExtended = TerjagaExtendedColors(
            success = Color(0xFF4ADE80),
            subtleSurface = Color(0xFF22262C),
            border = Color(0xFF2B3039)
        ),
        previewSwatch = Color(0xFFE8833A)
    )

    val nordic = ThemePaletteSpec(
        lightScheme = lightColorScheme(
            primary = Color(0xFF1D4ED8),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFDBEAFE),
            onPrimaryContainer = Color(0xFF1E3A8A),
            secondary = Color(0xFF475569),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFE9EEF5),
            onSecondaryContainer = Color(0xFF0F172A),
            background = Color(0xFFF4F7FA),
            onBackground = Color(0xFF0F172A),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFE9EEF5),
            onSurfaceVariant = Color(0xFF475569),
            outline = Color(0xFFDCE3EC),
            error = Color(0xFFDC2626),
            onError = Color(0xFFFFFFFF)
        ),
        darkScheme = darkColorScheme(
            primary = Color(0xFF60A5FA),
            onPrimary = Color(0xFF081830),
            primaryContainer = Color(0xFF172E52),
            onPrimaryContainer = Color(0xFFBFDBFE),
            secondary = Color(0xFF94A3B8),
            onSecondary = Color(0xFF0C121E),
            secondaryContainer = Color(0xFF23314A),
            onSecondaryContainer = Color(0xFFF1F5F9),
            background = Color(0xFF0C121E),
            onBackground = Color(0xFFF1F5F9),
            surface = Color(0xFF141D2E),
            onSurface = Color(0xFFF1F5F9),
            surfaceVariant = Color(0xFF1B273D),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0xFF25324B),
            error = Color(0xFFF87171),
            onError = Color(0xFF240505)
        ),
        lightExtended = TerjagaExtendedColors(
            success = Color(0xFF15803D),
            subtleSurface = Color(0xFFE9EEF5),
            border = Color(0xFFDCE3EC)
        ),
        darkExtended = TerjagaExtendedColors(
            success = Color(0xFF4ADE80),
            subtleSurface = Color(0xFF1B273D),
            border = Color(0xFF25324B)
        ),
        previewSwatch = Color(0xFF3B82F6)
    )

    val sage = ThemePaletteSpec(
        lightScheme = lightColorScheme(
            primary = Color(0xFF2D5A43),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFD6E8DC),
            onPrimaryContainer = Color(0xFF143323),
            secondary = Color(0xFF4D5C53),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFE8ECE3),
            onSecondaryContainer = Color(0xFF18221D),
            background = Color(0xFFF4F5F0),
            onBackground = Color(0xFF18221D),
            surface = Color(0xFFFCFDFB),
            onSurface = Color(0xFF18221D),
            surfaceVariant = Color(0xFFE8ECE3),
            onSurfaceVariant = Color(0xFF4D5C53),
            outline = Color(0xFFDCE1D7),
            error = Color(0xFFB91C1C),
            onError = Color(0xFFFFFFFF)
        ),
        darkScheme = darkColorScheme(
            primary = Color(0xFF52B788),
            onPrimary = Color(0xFF071F13),
            primaryContainer = Color(0xFF183B2A),
            onPrimaryContainer = Color(0xFFB7E4CC),
            secondary = Color(0xFF96AA9E),
            onSecondary = Color(0xFF0E1511),
            secondaryContainer = Color(0xFF26362E),
            onSecondaryContainer = Color(0xFFECF2EE),
            background = Color(0xFF0E1511),
            onBackground = Color(0xFFECF2EE),
            surface = Color(0xFF16201A),
            onSurface = Color(0xFFECF2EE),
            surfaceVariant = Color(0xFF1E2B24),
            onSurfaceVariant = Color(0xFF96AA9E),
            outline = Color(0xFF26352C),
            error = Color(0xFFF87171),
            onError = Color(0xFF240505)
        ),
        lightExtended = TerjagaExtendedColors(
            success = Color(0xFF166534),
            subtleSurface = Color(0xFFE8ECE3),
            border = Color(0xFFDCE1D7)
        ),
        darkExtended = TerjagaExtendedColors(
            success = Color(0xFF6EE7B7),
            subtleSurface = Color(0xFF1E2B24),
            border = Color(0xFF26352C)
        ),
        previewSwatch = Color(0xFF52B788)
    )

    val midnight = ThemePaletteSpec(
        lightScheme = lightColorScheme(
            primary = Color(0xFFB91C1C),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFEE2E2),
            onPrimaryContainer = Color(0xFF7F1D1D),
            secondary = Color(0xFF52525B),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFE6E9EF),
            onSecondaryContainer = Color(0xFF09090B),
            background = Color(0xFFF2F4F7),
            onBackground = Color(0xFF09090B),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF09090B),
            surfaceVariant = Color(0xFFE6E9EF),
            onSurfaceVariant = Color(0xFF52525B),
            outline = Color(0xFFDFE2E8),
            error = Color(0xFFB91C1C),
            onError = Color(0xFFFFFFFF)
        ),
        darkScheme = darkColorScheme(
            primary = Color(0xFFEF5350),
            onPrimary = Color(0xFF240505),
            primaryContainer = Color(0xFF3D1313),
            onPrimaryContainer = Color(0xFFFECACA),
            secondary = Color(0xFFA1A1AA),
            onSecondary = Color(0xFF000000),
            secondaryContainer = Color(0xFF24272E),
            onSecondaryContainer = Color(0xFFF4F4F5),
            background = Color(0xFF000000),
            onBackground = Color(0xFFF4F4F5),
            surface = Color(0xFF111215),
            onSurface = Color(0xFFF4F4F5),
            surfaceVariant = Color(0xFF1B1D22),
            onSurfaceVariant = Color(0xFFA1A1AA),
            outline = Color(0xFF23252C),
            error = Color(0xFFF87171),
            onError = Color(0xFF240505)
        ),
        lightExtended = TerjagaExtendedColors(
            success = Color(0xFF15803D),
            subtleSurface = Color(0xFFE6E9EF),
            border = Color(0xFFDFE2E8)
        ),
        darkExtended = TerjagaExtendedColors(
            success = Color(0xFF4ADE80),
            subtleSurface = Color(0xFF1B1D22),
            border = Color(0xFF23252C)
        ),
        previewSwatch = Color(0xFFEF5350)
    )

    fun specFor(themeId: AppThemeId): ThemePaletteSpec = when (themeId) {
        AppThemeId.SLATE_ATELIER -> slate
        AppThemeId.NORDIC_DAWN -> nordic
        AppThemeId.SAGE_CALM -> sage
        AppThemeId.PURE_MIDNIGHT -> midnight
        AppThemeId.DYNAMIC_YOU -> slate
    }
}

/**
 * Clean geometric/humanist sans-serif with tabular numerals (`tnum`) and NO dotted/slashed zero.
 */
val TerjagaTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 56.sp,
        lineHeight = 62.sp,
        letterSpacing = (-1.5).sp,
        fontFeatureSettings = "tnum"
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontFeatureSettings = "tnum"
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum"
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun TerjagaTheme(
    themeId: AppThemeId,
    brightnessMode: ThemeBrightnessMode,
    content: @Composable () -> Unit
) {
    val isDark = when (brightnessMode) {
        ThemeBrightnessMode.SYSTEM -> isSystemInDarkTheme()
        ThemeBrightnessMode.LIGHT -> false
        ThemeBrightnessMode.DARK -> true
    }

    val context = LocalContext.current
    val spec = ThemeCatalog.specFor(themeId)

    val colorScheme = if (themeId == AppThemeId.DYNAMIC_YOU && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (isDark) spec.darkScheme else spec.lightScheme
    }

    val extended = if (isDark) spec.darkExtended else spec.lightExtended

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    CompositionLocalProvider(LocalTerjagaColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TerjagaTypography,
            content = content
        )
    }
}
