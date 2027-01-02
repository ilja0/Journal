import SwiftUI

struct BiometricLockView: View {
  let onUnlock: () -> Void

  var body: some View {
    ZStack {
      JournalTheme.obsidianBg.ignoresSafeArea()

      VStack(spacing: 14) {
        ZStack {
          Circle()
            .fill(
              LinearGradient(
                colors: [
                  JournalTheme.flameOrange.opacity(0.25),
                  JournalTheme.flameGold.opacity(0.12),
                ],
                startPoint: .topLeading,
                endPoint: .bottomTrailing
              )
            )
            .frame(width: 74, height: 74)

          Image(systemName: "lock.fill")
            .font(.system(size: 30, weight: .semibold))
            .foregroundColor(JournalTheme.flameOrange)
        }

        Text("Journal gesperrt")
          .font(.system(size: 24, weight: .semibold))
          .foregroundColor(JournalTheme.textPrimary)

        Text("Deine Einträge sind AES-256 verschlüsselt.")
          .font(.subheadline)
          .foregroundColor(JournalTheme.textSecondary)

        Button(action: onUnlock) {
          HStack(spacing: 8) {
            Image(systemName: "faceid")
            Text("Entsperren")
              .fontWeight(.semibold)
          }
          .foregroundColor(JournalTheme.obsidianBg)
          .padding(.horizontal, 22)
          .padding(.vertical, 12)
          .background(JournalTheme.flameOrange)
          .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
        }
        .padding(.top, 10)
      }
      .padding(32)
    }
  }
}
