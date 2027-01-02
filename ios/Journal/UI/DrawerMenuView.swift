import SwiftUI

struct DrawerMenuView: View {
  @ObservedObject var store: JournalStore
  let onSelectDate: (Date) -> Void
  let onOpenGoals: () -> Void
  let onOpenSettings: () -> Void

  var body: some View {
    ScrollView(showsIndicators: false) {
      VStack(alignment: .leading, spacing: 16) {
        // Header: Brand + Streak pill
        HStack {
          Text("Journal")
            .font(.system(size: 24, weight: .bold))
            .foregroundColor(JournalTheme.textPrimary)

          Spacer()

          HStack(spacing: 4) {
            Image(systemName: "flame.fill")
              .font(.system(size: 14))
              .foregroundColor(store.streak.currentStreak > 0 ? JournalTheme.flameOrange : JournalTheme.textMuted)
            Text("\(store.streak.currentStreak) Serie")
              .font(.caption.weight(.semibold))
              .foregroundColor(store.streak.isActiveToday ? JournalTheme.flameGold : JournalTheme.textPrimary)
          }
          .padding(.horizontal, 10)
          .padding(.vertical, 6)
          .background(store.streak.isActiveToday ? JournalTheme.flameSoftBg : JournalTheme.surfaceCard)
          .clipShape(Capsule())
          .overlay(
            Capsule().stroke(
              store.streak.isActiveToday ? JournalTheme.flameBorder : JournalTheme.surfaceHairline,
              lineWidth: 1
            )
          )
        }

        // Daily Mood Level 1–5
        VStack(alignment: .leading, spacing: 8) {
          HStack {
            Text("Level für Tag \(store.currentDayNumber)")
              .font(.subheadline.weight(.medium))
              .foregroundColor(JournalTheme.textSecondary)
            Spacer()
            if let mood = store.currentEntry.moodLevel {
              Text("\(mood) · \(JournalLogic.moodLabel(mood))")
                .font(.caption.weight(.semibold))
                .foregroundColor(JournalTheme.moodColor(mood))
            } else {
              Text("1–5 wählen")
                .font(.caption)
                .foregroundColor(JournalTheme.textMuted)
            }
          }

          HStack(spacing: 6) {
            ForEach(1...5, id: \.self) { level in
              let isSelected = store.currentEntry.moodLevel == level
              let accent = JournalTheme.moodColor(level)
              Button {
                withAnimation(.easeInOut(duration: 0.16)) {
                  store.selectMood(level)
                }
              } label: {
                Text("\(level)")
                  .font(.subheadline.weight(isSelected ? .bold : .medium))
                  .foregroundColor(isSelected ? accent : JournalTheme.textSecondary)
                  .frame(maxWidth: .infinity)
                  .padding(.vertical, 10)
                  .background(isSelected ? accent.opacity(0.22) : JournalTheme.surfaceCard)
                  .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                  .overlay(
                    RoundedRectangle(cornerRadius: 12, style: .continuous)
                      .stroke(isSelected ? accent : JournalTheme.surfaceHairline, lineWidth: 1)
                  )
              }
              .buttonStyle(.plain)
            }
          }
        }

        // Today's scheduled tasks
        let tasks = store.scheduledTasksForSelectedDate
        if !tasks.isEmpty {
          let completedIds = store.currentEntry.completedTaskIds
          let doneCount = tasks.filter { completedIds.contains($0.id) }.count

          VStack(alignment: .leading, spacing: 8) {
            HStack {
              Text(store.isSelectedToday ? "Aufgaben heute" : "Aufgaben Tag \(store.currentDayNumber)")
                .font(.subheadline.weight(.medium))
                .foregroundColor(JournalTheme.textSecondary)
              Spacer()
              Text("\(doneCount)/\(tasks.count)")
                .font(.caption.weight(.medium))
                .foregroundColor(doneCount == tasks.count ? JournalTheme.successGreen : JournalTheme.textMuted)
            }

            VStack(spacing: 6) {
              ForEach(tasks) { task in
                let isChecked = completedIds.contains(task.id)
                Button {
                  withAnimation(.easeInOut(duration: 0.15)) {
                    store.toggleTask(task.id)
                  }
                } label: {
                  HStack(spacing: 10) {
                    ZStack {
                      Circle()
                        .fill(isChecked ? JournalTheme.successGreen : Color.clear)
                        .frame(width: 20, height: 20)
                      Circle()
                        .stroke(isChecked ? JournalTheme.successGreen : JournalTheme.textMuted, lineWidth: 1.5)
                        .frame(width: 20, height: 20)
                      if isChecked {
                        Image(systemName: "checkmark")
                          .font(.system(size: 11, weight: .bold))
                          .foregroundColor(JournalTheme.obsidianBg)
                      }
                    }

                    Text(task.title)
                      .font(.subheadline)
                      .foregroundColor(isChecked ? JournalTheme.textMuted : JournalTheme.textPrimary)
                      .strikethrough(isChecked)
                      .lineLimit(2)
                      .multilineTextAlignment(.leading)

                    Spacer()
                  }
                  .padding(.horizontal, 12)
                  .padding(.vertical, 10)
                  .background(JournalTheme.surfaceCard)
                  .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                  .overlay(
                    RoundedRectangle(cornerRadius: 12, style: .continuous)
                      .stroke(JournalTheme.surfaceHairline, lineWidth: 1)
                  )
                }
                .buttonStyle(.plain)
              }
            }
          }
        }

        // Goals & Tasks Shortcut
        drawerActionRow(
          icon: "flag.fill",
          iconColor: JournalTheme.accentIndigo,
          iconBg: JournalTheme.accentIndigoSoft,
          title: "Ziele & Aufgaben",
          subtitle: "\(store.data.tasks.count) Tasks · \(store.data.goals.count) Ziele",
          highlightBorder: false,
          action: onOpenGoals
        )

        // Settings Shortcut
        let hasUpdate = store.availableUpdate != nil
        drawerActionRow(
          icon: "gearshape.fill",
          iconColor: hasUpdate ? JournalTheme.flameOrange : JournalTheme.textSecondary,
          iconBg: JournalTheme.surfaceElevated,
          title: "Einstellungen",
          subtitle: store.availableUpdate.map { "Update verfügbar (\($0.latestVersion))" }
            ?? "Sicherheit, Erinnerung & Updates",
          subtitleColor: hasUpdate ? JournalTheme.flameGold : JournalTheme.textSecondary,
          highlightBorder: hasUpdate,
          action: onOpenSettings
        )

        Divider().background(JournalTheme.surfaceHairline)

        // All Days Overview
        HStack {
          Text("Alle Tage")
            .font(.subheadline.weight(.medium))
            .foregroundColor(JournalTheme.textSecondary)
          Spacer()
          Text("\(store.overviewDays.count)")
            .font(.caption)
            .foregroundColor(JournalTheme.textMuted)
        }

        LazyVStack(spacing: 8) {
          ForEach(store.overviewDays) { item in
            let isSelected = item.dateIso == store.selectedDateIso
            Button {
              onSelectDate(item.date)
            } label: {
              HStack(spacing: 12) {
                VStack(alignment: .leading, spacing: 3) {
                  HStack(spacing: 6) {
                    Text("Tag \(item.dayNumber)")
                      .font(.subheadline.weight(.bold))
                      .foregroundColor(JournalTheme.textPrimary)
                    Text("· \(JournalLogic.formatShortWeekday(item.date)), \(JournalLogic.formatShortGermanDate(item.date))")
                      .font(.caption)
                      .foregroundColor(JournalTheme.textSecondary)
                    if item.isToday {
                      Circle()
                        .fill(JournalTheme.flameOrange)
                        .frame(width: 6, height: 6)
                    }
                  }

                  Text(item.previewText.isEmpty ? (item.isToday ? "Noch kein Text..." : "Kein Text") : item.previewText)
                    .font(.caption)
                    .foregroundColor(item.previewText.isEmpty ? JournalTheme.textMuted : JournalTheme.textSecondary)
                    .lineLimit(1)

                  if item.totalTasksCount > 0 || item.imageCount > 0 {
                    HStack(spacing: 10) {
                      if item.totalTasksCount > 0 {
                        let allDone = item.completedTasksCount == item.totalTasksCount
                        HStack(spacing: 3) {
                          Image(systemName: "checkmark.circle.fill")
                            .font(.system(size: 11))
                          Text("\(item.completedTasksCount)/\(item.totalTasksCount) Tasks")
                            .font(.caption2)
                        }
                        .foregroundColor(allDone ? JournalTheme.successGreen : JournalTheme.textMuted)
                      }
                      if item.imageCount > 0 {
                        HStack(spacing: 3) {
                          Image(systemName: "photo")
                            .font(.system(size: 11))
                          Text("\(item.imageCount)")
                            .font(.caption2)
                        }
                        .foregroundColor(JournalTheme.textMuted)
                      }
                    }
                  }
                }

                Spacer()

                // Mood level 1–5 badge
                let accent = JournalTheme.moodColor(item.moodLevel)
                Text(item.moodLevel.map(String.init) ?? "–")
                  .font(.subheadline.weight(.bold))
                  .foregroundColor(item.moodLevel != nil ? accent : JournalTheme.textMuted)
                  .frame(width: 36, height: 36)
                  .background(item.moodLevel != nil ? accent.opacity(0.18) : JournalTheme.surfaceElevated)
                  .clipShape(RoundedRectangle(cornerRadius: 11, style: .continuous))
                  .overlay(
                    RoundedRectangle(cornerRadius: 11, style: .continuous)
                      .stroke(
                        item.moodLevel != nil ? accent.opacity(0.65) : JournalTheme.surfaceHairline,
                        lineWidth: 1
                      )
                  )
              }
              .padding(.horizontal, 13)
              .padding(.vertical, 11)
              .background(isSelected ? JournalTheme.surfaceElevated : JournalTheme.surfaceCard)
              .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
              .overlay(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                  .stroke(isSelected ? JournalTheme.flameBorder : JournalTheme.surfaceHairline, lineWidth: 1)
              )
            }
            .buttonStyle(.plain)
          }
        }
      }
      .padding(.horizontal, 18)
      .padding(.vertical, 18)
    }
    .frame(maxHeight: .infinity)
    .background(JournalTheme.obsidianBg.ignoresSafeArea())
  }

  private func drawerActionRow(
    icon: String,
    iconColor: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    subtitleColor: Color = JournalTheme.textSecondary,
    highlightBorder: Bool,
    action: @escaping () -> Void
  ) -> some View {
    Button(action: action) {
      HStack(spacing: 10) {
        ZStack {
          RoundedRectangle(cornerRadius: 9, style: .continuous)
            .fill(iconBg)
            .frame(width: 32, height: 32)
          Image(systemName: icon)
            .font(.system(size: 14, weight: .semibold))
            .foregroundColor(iconColor)
        }
        VStack(alignment: .leading, spacing: 2) {
          Text(title)
            .font(.subheadline.weight(.semibold))
            .foregroundColor(JournalTheme.textPrimary)
          Text(subtitle)
            .font(.caption2)
            .foregroundColor(subtitleColor)
        }
        Spacer()
        Image(systemName: "chevron.right")
          .font(.system(size: 13, weight: .semibold))
          .foregroundColor(JournalTheme.textMuted)
      }
      .padding(.horizontal, 13)
      .padding(.vertical, 12)
      .background(JournalTheme.surfaceCard)
      .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
      .overlay(
        RoundedRectangle(cornerRadius: 14, style: .continuous)
          .stroke(highlightBorder ? JournalTheme.flameBorder : JournalTheme.surfaceHairline, lineWidth: 1)
      )
    }
    .buttonStyle(.plain)
  }
}
