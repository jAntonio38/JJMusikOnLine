package com.music.bitchord.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.music.bitchord.R
import com.music.bitchord.data.settings.AppFont

// Apple Music's signature red. No longer the primary accent, but kept for the
// spots (Replay's rank badge) that want that specific red regardless of theme.
val AccentRed = Color(0xFFFA2D48)

/** The signal gradient's two ends: cyan where it starts, violet where it lands. */
val SignalCyan = Color(0xFF2EE6F0)
val SignalViolet = Color(0xFF7C5CFF)

/** The dark theme's page, a blue-black night. Also the window background in colors.xml. */
private val Night = Color(0xFF070A14)

private val DarkColors = darkColorScheme(
    primary = SignalCyan,
    onPrimary = Color(0xFF04101C),
    primaryContainer = Color(0xFF133A4A),
    onPrimaryContainer = Color(0xFF7EEAF2),
    inversePrimary = Color(0xFF06707F),
    secondary = Color(0xFFB7A8FF),
    onSecondary = Color(0xFF150C3A),
    secondaryContainer = Color(0xFF2A2358),
    onSecondaryContainer = Color(0xFFE4DEFF),
    tertiary = Color(0xFF7EEAF2),
    onTertiary = Color(0xFF04101C),
    tertiaryContainer = Color(0xFF17213C),
    onTertiaryContainer = Color(0xFFEAF2FF),
    background = Night,
    onBackground = Color(0xFFEAF2FF),
    surface = Color(0xFF0C1120),
    onSurface = Color(0xFFEAF2FF),
    surfaceTint = SignalCyan,
    surfaceVariant = Color(0xFF17213C),
    onSurfaceVariant = Color(0xFF93A3C4),
    surfaceDim = Night,
    surfaceBright = Color(0xFF243152),
    surfaceContainerLowest = Night,
    surfaceContainerLow = Color(0xFF10172B),
    surfaceContainer = Color(0xFF121A2E),
    surfaceContainerHigh = Color(0xFF17213C),
    surfaceContainerHighest = Color(0xFF1D2847),
    outline = Color(0xFF2B3859),
    outlineVariant = Color(0xFF1F2A47),
)

// Pure black pages on OLED panels; cards keep their night blue so they still read as cards.
private val AmoledColors = DarkColors.copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF06707F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDEFF4),
    onPrimaryContainer = Color(0xFF04363F),
    inversePrimary = SignalCyan,
    secondary = Color(0xFF5B3FE0),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE4DEFF),
    onSecondaryContainer = Color(0xFF24127A),
    tertiary = Color(0xFF53617F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE6EDFB),
    onTertiaryContainer = Color(0xFF0B1326),
    background = Color(0xFFF3F7FF),
    onBackground = Color(0xFF0B1326),
    surface = Color.White,
    onSurface = Color(0xFF0B1326),
    surfaceTint = Color(0xFF06707F),
    surfaceVariant = Color(0xFFE6EDFB),
    onSurfaceVariant = Color(0xFF53617F),
    surfaceDim = Color(0xFFD9E2F3),
    surfaceBright = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7FAFF),
    surfaceContainer = Color(0xFFEDF2FD),
    surfaceContainerHigh = Color(0xFFE6EDFB),
    surfaceContainerHighest = Color(0xFFDDE6F7),
    outline = Color(0xFFC3CFE6),
    outlineVariant = Color(0xFFDDE6F7),
)

/** Figtree: everything that is read rather than announced. */
val AppTextFamily = FontFamily(
    Font(R.font.figtree_regular, FontWeight.W400),
    Font(R.font.figtree_medium, FontWeight.W500),
    Font(R.font.figtree_semibold, FontWeight.W600),
    Font(R.font.figtree_bold, FontWeight.W700),
)

/** Sora: page and section titles. Wider than Figtree, hence the tighter spacing it is set with. */
val AppTitleFamily = FontFamily(
    Font(R.font.sora_semibold, FontWeight.W600),
    Font(R.font.sora_bold, FontWeight.W700),
)

private val TextTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.W700, fontSize = 32.sp, letterSpacing = (-0.5).sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.W700, fontSize = 27.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.W700, fontSize = 21.sp, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.W600, fontSize = 19.sp, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 16.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.W400, fontSize = 16.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.W400, fontSize = 14.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 12.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.W600, fontSize = 11.sp),
).withFamily(AppTextFamily)

/** The scale the app ships with: Sora for titles over Figtree for the rest. */
private val SignalTypography = TextTypography.copy(
    displayLarge = TextTypography.displayLarge.copy(fontFamily = AppTitleFamily),
    displayMedium = TextTypography.displayMedium.copy(fontFamily = AppTitleFamily),
    displaySmall = TextTypography.displaySmall.copy(fontFamily = AppTitleFamily),
    headlineLarge = TextTypography.headlineLarge.copy(fontFamily = AppTitleFamily),
    headlineMedium = TextTypography.headlineMedium.copy(fontFamily = AppTitleFamily),
    headlineSmall = TextTypography.headlineSmall.copy(fontFamily = AppTitleFamily),
    titleLarge = TextTypography.titleLarge.copy(fontFamily = AppTitleFamily),
)

/** Applies [family] to every style in the scale, so nothing is left on Roboto. */
private fun Typography.withFamily(family: FontFamily) = Typography(
    displayLarge = displayLarge.copy(fontFamily = family),
    displayMedium = displayMedium.copy(fontFamily = family),
    displaySmall = displaySmall.copy(fontFamily = family),
    headlineLarge = headlineLarge.copy(fontFamily = family),
    headlineMedium = headlineMedium.copy(fontFamily = family),
    headlineSmall = headlineSmall.copy(fontFamily = family),
    titleLarge = titleLarge.copy(fontFamily = family),
    titleMedium = titleMedium.copy(fontFamily = family),
    titleSmall = titleSmall.copy(fontFamily = family),
    bodyLarge = bodyLarge.copy(fontFamily = family),
    bodyMedium = bodyMedium.copy(fontFamily = family),
    bodySmall = bodySmall.copy(fontFamily = family),
    labelLarge = labelLarge.copy(fontFamily = family),
    labelMedium = labelMedium.copy(fontFamily = family),
    labelSmall = labelSmall.copy(fontFamily = family),
)

@Composable
fun BitChordTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    font: AppFont = AppFont.DEFAULT,
    amoled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val scheme = if (amoled) AmoledColors else if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = scheme,
        typography = when (font) {
            AppFont.DEFAULT -> SignalTypography
            // Figtree throughout, for whoever finds Sora too wide.
            AppFont.LEGACY -> TextTypography
        },
    ) {
        CompositionLocalProvider(LocalContentColor provides scheme.onBackground) {
            content()
        }
    }
}

/**
 * Draws the status and navigation bar glyphs dark or light.
 *
 * `enableEdgeToEdge()` decides this from the *system* dark-mode setting, which
 * is the wrong input the moment the in-app theme disagrees with it: Light theme
 * on a phone in dark mode left white icons on a white bar, invisible. The bars
 * have to follow the content the app is actually painting. The player supplies
 * its own stable light-icon value and paints contrast behind it; every other
 * surface follows the theme. Hence a parameter rather than reading it here.
 */
@Composable
fun SystemBarIcons(dark: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    val window = findWindow(view) ?: return
    SideEffect {
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = dark
            isAppearanceLightNavigationBars = dark
        }
    }
}

