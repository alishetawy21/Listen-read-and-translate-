package com.linguafloat.core.ui.theme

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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.linguafloat.core.common.model.AppLanguage
import com.linguafloat.core.common.model.AppThemeMode
import com.linguafloat.core.ui.strings.LocalAppStrings
import com.linguafloat.core.ui.strings.appStringsFor

private val LightColors = lightColorScheme(
  primary = EmeraldPrimary,
  onPrimary = EmeraldOnPrimary,
  primaryContainer = EmeraldPrimaryContainer,
  onPrimaryContainer = EmeraldOnPrimaryContainer,
  secondary = BrassSecondary,
  onSecondary = BrassOnSecondary,
  secondaryContainer = BrassSecondaryContainer,
  onSecondaryContainer = BrassOnSecondaryContainer,
  tertiary = IndigoTertiary,
  onTertiary = IndigoOnTertiary,
  tertiaryContainer = IndigoTertiaryContainer,
  onTertiaryContainer = IndigoOnTertiaryContainer,
  background = ParchmentBackground,
  onBackground = InkOnBackground,
  surface = ParchmentSurface,
  onSurface = InkOnBackground,
  surfaceVariant = ParchmentSurfaceVariant,
  onSurfaceVariant = InkOnSurfaceVariant,
  outline = WarmOutline,
  error = Color(0xFFB3261E),
  onError = Color.White,
)

private val DarkColors = darkColorScheme(
  primary = DarkEmeraldPrimary,
  onPrimary = DarkEmeraldOnPrimary,
  primaryContainer = DarkEmeraldPrimaryContainer,
  onPrimaryContainer = DarkEmeraldOnPrimaryContainer,
  secondary = DarkBrassSecondary,
  onSecondary = DarkBrassOnSecondary,
  secondaryContainer = DarkBrassSecondaryContainer,
  onSecondaryContainer = DarkBrassOnSecondaryContainer,
  tertiary = Color(0xFF9AC9F5),
  onTertiary = Color(0xFF0A2E4D),
  background = DarkSlateBackground,
  onBackground = Color(0xFFE6EFECE),
  surface = DarkSlateSurface,
  onSurface = Color(0xFFE6EFECE),
  surfaceVariant = DarkSlateSurfaceVariant,
  onSurfaceVariant = MutedInkOnDark,
  outline = DarkOutline,
  error = Color(0xFFF2B8B5),
  onError = Color(0xFF601410),
)

val LinguaShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun LinguaFloatTheme(
  language: AppLanguage = AppLanguage.EN,
  themeMode: AppThemeMode = AppThemeMode.SYSTEM,
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val isDark = when (themeMode) {
    AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    AppThemeMode.LIGHT -> false
    AppThemeMode.DARK -> true
  }

  val colorScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      val context = LocalContext.current
      if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    isDark -> DarkColors
    else -> LightColors
  }

  val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
  val strings = appStringsFor(language)

  CompositionLocalProvider(
    LocalLayoutDirection provides layoutDirection,
    LocalAppStrings provides strings,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = linguaTypography(language),
      shapes = LinguaShapes,
      content = content,
    )
  }
}
