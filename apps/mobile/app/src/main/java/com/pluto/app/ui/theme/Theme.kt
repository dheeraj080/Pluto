package com.pluto.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.pluto.app.domain.model.ThemeMode

@Immutable
data class PlutoExtendedColors(
  val isDark: Boolean,
  val heroContainer: Color,
  val onHeroContainer: Color,
  val heroBorder: Color?,
  val heroDayIconTint: Color
)

private val LightExtendedColors = PlutoExtendedColors(
  isDark = false,
  heroContainer = ForestPrimary,
  onHeroContainer = Color.White,
  heroBorder = null,
  heroDayIconTint = HarvestGoldContainer
)

private val DarkExtendedColors = PlutoExtendedColors(
  isDark = true,
  heroContainer = DeepEmeraldHeroSurface,
  onHeroContainer = DeepEmeraldHeroOnSurface,
  heroBorder = DeepEmeraldHeroBorder,
  heroDayIconTint = WarmAmberTertiary
)

@Immutable
data class SwissHomeColors(
  val isDark: Boolean,
  val canvas: Color,
  val surface: Color,
  val surfaceElevated: Color,
  val ink: Color,
  val onInk: Color,
  val inkMuted: Color,
  val hairline: Color,
  val hairlineStrong: Color,
  val ringTrack: Color,
  val signalSafe: Color,
  val signalCaution: Color,
  val signalDeficit: Color
)

private val LightSwissHomeColors = SwissHomeColors(
  isDark = false,
  canvas = SwissCanvasLight,
  surface = SwissSurfaceLight,
  surfaceElevated = SwissSurfaceElevatedLight,
  ink = SwissInkLight,
  onInk = SwissOnInkLight,
  inkMuted = SwissInkMutedLight,
  hairline = SwissHairlineLight,
  hairlineStrong = SwissHairlineStrongLight,
  ringTrack = SwissRingTrackLight,
  signalSafe = SwissSignalSafeLight,
  signalCaution = SwissSignalCautionLight,
  signalDeficit = SwissSignalDeficitLight
)

private val DarkSwissHomeColors = SwissHomeColors(
  isDark = true,
  canvas = SwissCanvasDark,
  surface = SwissSurfaceDark,
  surfaceElevated = SwissSurfaceElevatedDark,
  ink = SwissInkDark,
  onInk = SwissOnInkDark,
  inkMuted = SwissInkMutedDark,
  hairline = SwissHairlineDark,
  hairlineStrong = SwissHairlineStrongDark,
  ringTrack = SwissRingTrackDark,
  signalSafe = SwissSignalSafeDark,
  signalCaution = SwissSignalCautionDark,
  signalDeficit = SwissSignalDeficitDark
)

val LocalPlutoExtendedColors = staticCompositionLocalOf { LightExtendedColors }
val LocalSwissHomeColors = staticCompositionLocalOf { LightSwissHomeColors }

object PlutoThemeDefaults {
  val extendedColors: PlutoExtendedColors
    @Composable get() = LocalPlutoExtendedColors.current

  val swissHomeColors: SwissHomeColors
    @Composable get() = LocalSwissHomeColors.current
}

val EditorialDarkColorScheme = darkColorScheme(
  primary = LuminousMintPrimary,
  onPrimary = DeepPineOnPrimary,
  primaryContainer = DeepPineContainer,
  onPrimaryContainer = DeepPineOnContainer,
  secondary = SageEmeraldSecondary,
  onSecondary = SageEmeraldOnSecondary,
  secondaryContainer = SageEmeraldContainer,
  onSecondaryContainer = SageEmeraldOnContainer,
  tertiary = WarmAmberTertiary,
  onTertiary = WarmAmberOnTertiary,
  tertiaryContainer = WarmAmberContainer,
  onTertiaryContainer = WarmAmberOnContainer,
  error = CoralErrorDark,
  onError = CoralErrorDarkOnError,
  errorContainer = CoralErrorDarkContainer,
  onErrorContainer = CoralErrorDarkOnContainer,
  background = EspressoForestCanvas,
  onBackground = EspressoInkPrimary,
  surface = CharcoalPineSurface,
  onSurface = EspressoInkPrimary,
  surfaceVariant = DarkMossElevated,
  onSurfaceVariant = EspressoInkSecondary,
  surfaceContainerLowest = EspressoForestCanvas,
  surfaceContainerLow = CharcoalPineSurface,
  surfaceContainer = CharcoalPineSurface,
  surfaceContainerHigh = DarkMossElevated,
  surfaceContainerHighest = DarkMossElevatedHighest,
  outline = EspressoOutline,
  outlineVariant = EspressoOutlineSubtle
)

val EditorialLightColorScheme = lightColorScheme(
  primary = ForestPrimary,
  onPrimary = Color.White,
  primaryContainer = EditorialMintContainer,
  onPrimaryContainer = EditorialMintOnContainer,
  secondary = BotanicalSecondary,
  onSecondary = Color.White,
  secondaryContainer = BotanicalSecondaryContainer,
  onSecondaryContainer = BotanicalSecondaryOnContainer,
  tertiary = HarvestGold,
  onTertiary = Color.White,
  tertiaryContainer = HarvestGoldContainer,
  onTertiaryContainer = HarvestGoldOnContainer,
  error = TerracottaError,
  onError = Color.White,
  errorContainer = TerracottaErrorContainer,
  onErrorContainer = TerracottaErrorOnContainer,
  background = AlabasterCanvas,
  onBackground = SageInkPrimary,
  surface = IvoryCardSurface,
  onSurface = SageInkPrimary,
  surfaceVariant = SoftSageMist,
  onSurfaceVariant = SageInkSecondary,
  surfaceContainerLowest = IvoryCardSurface,
  surfaceContainerLow = AlabasterCanvas,
  surfaceContainer = IvoryCardSurface,
  surfaceContainerHigh = SoftSageMist,
  surfaceContainerHighest = SoftSageMistHighest,
  outline = SageOutline,
  outlineVariant = SageOutlineSubtle
)

val SwissDarkColorScheme = darkColorScheme(
  primary = SwissInkDark,
  onPrimary = SwissOnInkDark,
  primaryContainer = SwissSurfaceElevatedDark,
  onPrimaryContainer = SwissInkDark,
  secondary = SwissSignalSafeDark,
  onSecondary = SwissOnInkDark,
  secondaryContainer = SwissSurfaceElevatedDark,
  onSecondaryContainer = SwissInkDark,
  tertiary = SwissSignalCautionDark,
  onTertiary = SwissOnInkDark,
  tertiaryContainer = SwissSurfaceElevatedDark,
  onTertiaryContainer = SwissInkDark,
  error = SwissSignalDeficitDark,
  onError = SwissOnInkDark,
  errorContainer = SwissSurfaceElevatedDark,
  onErrorContainer = SwissSignalDeficitDark,
  background = SwissCanvasDark,
  onBackground = SwissInkDark,
  surface = SwissSurfaceDark,
  onSurface = SwissInkDark,
  surfaceVariant = SwissSurfaceElevatedDark,
  onSurfaceVariant = SwissInkMutedDark,
  surfaceContainerLowest = SwissCanvasDark,
  surfaceContainerLow = SwissSurfaceDark,
  surfaceContainer = SwissSurfaceDark,
  surfaceContainerHigh = SwissSurfaceElevatedDark,
  surfaceContainerHighest = SwissSurfaceElevatedDark,
  outline = SwissHairlineDark,
  outlineVariant = SwissHairlineDark
)

val SwissLightColorScheme = lightColorScheme(
  primary = SwissInkLight,
  onPrimary = SwissOnInkLight,
  primaryContainer = SwissSurfaceElevatedLight,
  onPrimaryContainer = SwissInkLight,
  secondary = SwissSignalSafeLight,
  onSecondary = SwissOnInkLight,
  secondaryContainer = SwissSurfaceElevatedLight,
  onSecondaryContainer = SwissInkLight,
  tertiary = SwissSignalCautionLight,
  onTertiary = SwissOnInkLight,
  tertiaryContainer = SwissSurfaceElevatedLight,
  onTertiaryContainer = SwissInkLight,
  error = SwissSignalDeficitLight,
  onError = SwissOnInkLight,
  errorContainer = SwissSurfaceElevatedLight,
  onErrorContainer = SwissSignalDeficitLight,
  background = SwissCanvasLight,
  onBackground = SwissInkLight,
  surface = SwissSurfaceLight,
  onSurface = SwissInkLight,
  surfaceVariant = SwissSurfaceElevatedLight,
  onSurfaceVariant = SwissInkMutedLight,
  surfaceContainerLowest = SwissSurfaceLight,
  surfaceContainerLow = SwissCanvasLight,
  surfaceContainer = SwissSurfaceLight,
  surfaceContainerHigh = SwissSurfaceElevatedLight,
  surfaceContainerHighest = SwissSurfaceElevatedLight,
  outline = SwissHairlineLight,
  outlineVariant = SwissHairlineLight
)

@Composable
fun PlutoTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit
) {
  val isDark = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }

  val colorScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      val context = LocalContext.current
      if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    isDark -> SwissDarkColorScheme
    else -> SwissLightColorScheme
  }

  val extendedColors = if (isDark) DarkExtendedColors else LightExtendedColors
  val swissHomeColors = if (isDark) DarkSwissHomeColors else LightSwissHomeColors

  CompositionLocalProvider(
    LocalPlutoExtendedColors provides extendedColors,
    LocalSwissHomeColors provides swissHomeColors
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      shapes = PlutoShapes,
      content = content
    )
  }
}

/**
 * High-contrast monochrome Swiss Finance MaterialTheme overlay scoped to Home composables.
 */
@Composable
fun PlutoSwissHomeTheme(
  content: @Composable () -> Unit
) {
  val swiss = PlutoThemeDefaults.swissHomeColors
  val baseScheme = MaterialTheme.colorScheme
  val swissScheme = baseScheme.copy(
    primary = swiss.ink,
    onPrimary = swiss.onInk,
    primaryContainer = swiss.surfaceElevated,
    onPrimaryContainer = swiss.ink,
    secondary = swiss.signalSafe,
    onSecondary = swiss.onInk,
    secondaryContainer = swiss.surfaceElevated,
    onSecondaryContainer = swiss.ink,
    tertiary = swiss.signalCaution,
    onTertiary = swiss.onInk,
    tertiaryContainer = swiss.surfaceElevated,
    onTertiaryContainer = swiss.ink,
    error = swiss.signalDeficit,
    onError = swiss.onInk,
    errorContainer = swiss.surfaceElevated,
    onErrorContainer = swiss.signalDeficit,
    background = swiss.canvas,
    onBackground = swiss.ink,
    surface = swiss.surface,
    onSurface = swiss.ink,
    surfaceVariant = swiss.surfaceElevated,
    onSurfaceVariant = swiss.inkMuted,
    surfaceContainerLowest = swiss.surface,
    surfaceContainerLow = swiss.canvas,
    surfaceContainer = swiss.surface,
    surfaceContainerHigh = swiss.surfaceElevated,
    surfaceContainerHighest = swiss.surfaceElevated,
    outline = swiss.hairline,
    outlineVariant = swiss.hairline
  )
  MaterialTheme(
    colorScheme = swissScheme,
    typography = MaterialTheme.typography,
    shapes = MaterialTheme.shapes,
    content = content
  )
}

/**
 * Backward-compatible boolean overload for [PlutoTheme].
 */
@Composable
fun PlutoTheme(
  darkTheme: Boolean,
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit
) = PlutoTheme(
  themeMode = if (darkTheme) ThemeMode.DARK else ThemeMode.LIGHT,
  dynamicColor = dynamicColor,
  content = content
)
