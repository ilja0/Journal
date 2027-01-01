package com.iljas.journal.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CleanDarkColorScheme = darkColorScheme(
  primary = FlameOrange,
  onPrimary = ObsidianBg,
  primaryContainer = FlameSoftBg,
  onPrimaryContainer = FlameGold,
  secondary = AccentIndigo,
  onSecondary = ObsidianBg,
  secondaryContainer = AccentIndigoSoft,
  onSecondaryContainer = AccentIndigo,
  background = ObsidianBg,
  onBackground = TextPrimary,
  surface = SurfaceCard,
  onSurface = TextPrimary,
  surfaceVariant = SurfaceElevated,
  onSurfaceVariant = TextSecondary,
  outline = SurfaceHairline,
  error = DangerRed,
)

@Composable
fun JournalTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = CleanDarkColorScheme,
    typography = Typography,
    content = content,
  )
}
