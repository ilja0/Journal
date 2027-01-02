import SwiftUI

struct SettingsView: View {
  @ObservedObject var store: JournalStore
  let onBack: () -> Void

  @Environment(\.openURL) private var openURL
  @State private var reminderTime: Date
  @State private var notificationDeniedHint: Bool = false

  private let canUseBiometric = BiometricHelper.canAuthenticate()

  init(store: JournalStore, onBack: @escaping () -> Void) {
    self.store = store
    self.onBack = onBack
    var comps = DateComponents()
    comps.hour = store.data.settings.reminderHour
    comps.minute = store.data.settings.reminderMinute
    _reminderTime = State(initialValue: Calendar.current.date(from: comps) ?? Date())
  }

  private var appVersion: String {
    Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "1.1.0"
  }

  var body: some View {
    VStack(spacing: 0) {
      // Top Bar
      HStack(spacing: 12) {
        Button(action: onBack) {
          Image(systemName: "chevron.left")
            .font(.system(size: 17, weight: .semibold))
            .foregroundColor(JournalTheme.textPrimary)
            .frame(width: 42, height: 42)
            .background(JournalTheme.surfaceCard)
            .clipShape(RoundedRectangle(cornerRadius: 13, style: .continuous))
            .overlay(
              RoundedRectangle(cornerRadius: 13, style: .continuous)
                .stroke(JournalTheme.surfaceHairline, lineWidth: 1)
            )
        }
        .buttonStyle(.plain)

        Text("Einstellungen")
          .font(.title3.weight(.semibold))
          .foregroundColor(JournalTheme.textPrimary)

        Spacer()
      }
      .padding(.horizontal, 18)
      .padding(.vertical, 12)

      ScrollView(showsIndicators: false) {
        VStack(alignment: .leading, spacing: 16) {
          sectionHeader("Sicherheit & Datenschutz")

          VStack(spacing: 0) {
            HStack(spacing: 12) {
              iconBadge("faceid", color: JournalTheme.flameOrange, bg: JournalTheme.flameSoftBg)
              VStack(alignment: .leading, spacing: 2) {
                Text("Face ID / Code-Sperre")
                  .font(.subheadline.weight(.semibold))
                  .foregroundColor(JournalTheme.textPrimary)
                Text(canUseBiometric ? "Schützt dein Journal beim Öffnen" : "Auf diesem Gerät nicht eingerichtet")
                  .font(.caption2)
                  .foregroundColor(JournalTheme.textSecondary)
              }
              Spacer()
              Toggle(
                "",
                isOn: Binding(
                  get: { store.data.settings.biometricLockEnabled },
                  set: { wantEnable in
                    if wantEnable {
                      Task {
                        let ok = await BiometricHelper.authenticate(reason: "Biometrie-Sperre aktivieren")
                        if ok {
                          store.setBiometricLockEnabled(true)
                        }
                      }
                    } else {
                      store.setBiometricLockEnabled(false)
                    }
                  }
                )
              )
              .labelsHidden()
              .disabled(!canUseBiometric)
              .tint(JournalTheme.flameOrange)
            }
            .padding(16)

            HStack(spacing: 12) {
              iconBadge("checkmark.shield.fill", color: JournalTheme.successGreen, bg: JournalTheme.successGreenSoft)
              VStack(alignment: .leading, spacing: 2) {
                Text("AES-256-GCM Verschlüsselung aktiv")
                  .font(.caption.weight(.semibold))
                  .foregroundColor(JournalTheme.successGreen)
                Text("Alle Einträge & Fotos sind lokal per iOS Keychain verschlüsselt.")
                  .font(.caption2)
                  .foregroundColor(JournalTheme.textSecondary)
              }
              Spacer()
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 12)
            .background(JournalTheme.surfaceElevated.opacity(0.55))
          }
          .background(JournalTheme.surfaceCard)
          .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
          .overlay(
            RoundedRectangle(cornerRadius: 18, style: .continuous)
              .stroke(JournalTheme.surfaceHairline, lineWidth: 1)
          )

          sectionHeader("Erinnerung")

          VStack(spacing: 0) {
            HStack(spacing: 12) {
              iconBadge("bell.badge.fill", color: JournalTheme.accentIndigo, bg: JournalTheme.accentIndigoSoft)
              VStack(alignment: .leading, spacing: 2) {
                Text("Tägliche Erinnerung")
                  .font(.subheadline.weight(.semibold))
                  .foregroundColor(JournalTheme.textPrimary)
                Text("Benachrichtigung für dein tägliches Journal")
                  .font(.caption2)
                  .foregroundColor(JournalTheme.textSecondary)
              }
              Spacer()
              Toggle(
                "",
                isOn: Binding(
                  get: { store.data.settings.reminderEnabled },
                  set: { wantEnable in
                    if !wantEnable {
                      notificationDeniedHint = false
                      store.setReminderEnabled(false)
                    } else {
                      Task {
                        let granted = await ReminderScheduler.requestPermission()
                        if granted {
                          notificationDeniedHint = false
                          store.setReminderEnabled(true)
                        } else {
                          notificationDeniedHint = true
                        }
                      }
                    }
                  }
                )
              )
              .labelsHidden()
              .tint(JournalTheme.accentIndigo)
            }
            .padding(16)

            if notificationDeniedHint {
              Button {
                if let url = URL(string: UIApplication.openSettingsURLString) {
                  openURL(url)
                }
              } label: {
                Text("Benachrichtigungen sind blockiert – tippen zum Freigeben")
                  .font(.caption2)
                  .foregroundColor(JournalTheme.flameGold)
                  .frame(maxWidth: .infinity, alignment: .leading)
                  .padding(.horizontal, 16)
                  .padding(.vertical, 10)
                  .background(JournalTheme.surfaceElevated)
              }
              .buttonStyle(.plain)
            }

            HStack {
              HStack(spacing: 10) {
                Image(systemName: "clock")
                  .foregroundColor(JournalTheme.textSecondary)
                Text("Uhrzeit")
                  .font(.subheadline)
                  .foregroundColor(JournalTheme.textPrimary)
              }
              Spacer()
              DatePicker("", selection: $reminderTime, displayedComponents: .hourAndMinute)
                .labelsHidden()
                .tint(JournalTheme.flameOrange)
                .environment(\.locale, JournalLogic.germanLocale)
                .onChange(of: reminderTime) { newDate in
                  let comps = Calendar.current.dateComponents([.hour, .minute], from: newDate)
                  store.setReminderTime(hour: comps.hour ?? 20, minute: comps.minute ?? 0)
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 10)
            .background(JournalTheme.surfaceElevated.opacity(0.55))
          }
          .background(JournalTheme.surfaceCard)
          .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
          .overlay(
            RoundedRectangle(cornerRadius: 18, style: .continuous)
              .stroke(JournalTheme.surfaceHairline, lineWidth: 1)
          )

          sectionHeader("Updates")

          VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 12) {
              iconBadge("arrow.down.app.fill", color: JournalTheme.flameGold, bg: JournalTheme.flameSoftBg)
              VStack(alignment: .leading, spacing: 2) {
                Text("Journal v\(appVersion)")
                  .font(.subheadline.weight(.semibold))
                  .foregroundColor(JournalTheme.textPrimary)
                Text(updateStatusText)
                  .font(.caption2)
                  .foregroundColor(updateStatusColor)
              }
              Spacer()
            }

            if let update = store.availableUpdate, let url = URL(string: update.downloadUrl) {
              Button {
                openURL(url)
              } label: {
                Text("Update \(update.latestVersion) laden (.ipa)")
                  .font(.subheadline.weight(.semibold))
                  .foregroundColor(JournalTheme.obsidianBg)
                  .frame(maxWidth: .infinity)
                  .padding(.vertical, 11)
                  .background(JournalTheme.flameOrange)
                  .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
              }
              .buttonStyle(.plain)
            } else {
              Button {
                Task { await store.checkForUpdatesManually() }
              } label: {
                Text("Nach Updates suchen")
                  .font(.subheadline.weight(.semibold))
                  .foregroundColor(JournalTheme.textPrimary)
                  .frame(maxWidth: .infinity)
                  .padding(.vertical, 11)
                  .background(JournalTheme.surfaceElevated)
                  .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                  .overlay(
                    RoundedRectangle(cornerRadius: 12, style: .continuous)
                      .stroke(JournalTheme.surfaceHairline, lineWidth: 1)
                  )
              }
              .buttonStyle(.plain)
            }
          }
          .padding(16)
          .background(JournalTheme.surfaceCard)
          .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
          .overlay(
            RoundedRectangle(cornerRadius: 18, style: .continuous)
              .stroke(JournalTheme.surfaceHairline, lineWidth: 1)
          )
        }
        .padding(.horizontal, 18)
        .padding(.bottom, 32)
      }
    }
    .background(JournalTheme.obsidianBg.ignoresSafeArea())
  }

  private var updateStatusText: String {
    switch store.updateCheckStatus {
    case .idle: return "GitHub Releases (ilja0/Journal)"
    case .checking: return "Suche nach Updates..."
    case .upToDate: return "Du nutzt die neueste Version"
    case .available(let info): return "Update verfügbar: \(info.latestVersion)"
    }
  }

  private var updateStatusColor: Color {
    switch store.updateCheckStatus {
    case .available: return JournalTheme.flameGold
    case .upToDate: return JournalTheme.successGreen
    default: return JournalTheme.textSecondary
    }
  }

  private func sectionHeader(_ text: String) -> some View {
    Text(text)
      .font(.caption.weight(.semibold))
      .foregroundColor(JournalTheme.textMuted)
      .padding(.leading, 4)
      .padding(.top, 4)
  }

  private func iconBadge(_ systemName: String, color: Color, bg: Color) -> some View {
    ZStack {
      RoundedRectangle(cornerRadius: 10, style: .continuous)
        .fill(bg)
        .frame(width: 36, height: 36)
      Image(systemName: systemName)
        .font(.system(size: 16, weight: .semibold))
        .foregroundColor(color)
    }
  }
}
