package com.iljas.journal.ui.theme

import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF0D0E12)
val SurfaceCard = Color(0xFF15171F)
val SurfaceElevated = Color(0xFF1D202B)
val SurfaceHairline = Color(0xFF282C3A)

val TextPrimary = Color(0xFFF3F4F6)
val TextSecondary = Color(0xFF9CA3AF)
val TextMuted = Color(0xFF6B7280)

val FlameOrange = Color(0xFFFF7A2F)
val FlameGold = Color(0xFFFFB347)
val FlameSoftBg = Color(0x24FF7A2F)
val FlameBorder = Color(0x66FF7A2F)

val AccentIndigo = Color(0xFF818CF8)
val AccentIndigoSoft = Color(0x24818CF8)

val SuccessGreen = Color(0xFF4ADE80)
val SuccessGreenSoft = Color(0x224ADE80)

val DangerRed = Color(0xFFF87171)

fun moodColor(level: Int?): Color = when (level) {
  1 -> Color(0xFFEF5350)
  2 -> Color(0xFFFF8A65)
  3 -> Color(0xFFFFD54F)
  4 -> Color(0xFF81C784)
  5 -> Color(0xFF4ADE80)
  else -> TextMuted
}
