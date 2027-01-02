import SwiftUI

enum JournalTheme {
  static let obsidianBg = Color(hex: 0x0D0E12)
  static let surfaceCard = Color(hex: 0x15171F)
  static let surfaceElevated = Color(hex: 0x1D202B)
  static let surfaceHairline = Color(hex: 0x282C3A)

  static let textPrimary = Color(hex: 0xF3F4F6)
  static let textSecondary = Color(hex: 0x9CA3AF)
  static let textMuted = Color(hex: 0x6B7280)

  static let flameOrange = Color(hex: 0xFF7A2F)
  static let flameGold = Color(hex: 0xFFB347)
  static let flameSoftBg = Color(hex: 0xFF7A2F).opacity(0.15)
  static let flameBorder = Color(hex: 0xFF7A2F).opacity(0.42)

  static let accentIndigo = Color(hex: 0x818CF8)
  static let accentIndigoSoft = Color(hex: 0x818CF8).opacity(0.15)

  static let successGreen = Color(hex: 0x4ADE80)
  static let successGreenSoft = Color(hex: 0x4ADE80).opacity(0.15)

  static let dangerRed = Color(hex: 0xF87171)

  static func moodColor(_ level: Int?) -> Color {
    switch level {
    case 1: return Color(hex: 0xEF5350)
    case 2: return Color(hex: 0xFF8A65)
    case 3: return Color(hex: 0xFFD54F)
    case 4: return Color(hex: 0x81C784)
    case 5: return Color(hex: 0x4ADE80)
    default: return textMuted
    }
  }
}

extension Color {
  init(hex: UInt32) {
    let r = Double((hex >> 16) & 0xFF) / 255.0
    let g = Double((hex >> 8) & 0xFF) / 255.0
    let b = Double(hex & 0xFF) / 255.0
    self.init(red: r, green: g, blue: b)
  }
}
