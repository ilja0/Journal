import PhotosUI
import SwiftUI

struct DailyJournalView: View {
  @ObservedObject var store: JournalStore
  let onOpenMenu: () -> Void

  @State private var selectedPhotoItem: PhotosPickerItem? = nil
  @State private var viewingPhoto: FullScreenPhotoItem? = nil
  @State private var showStreakSheet: Bool = false

  private var hasOpenTasks: Bool {
    let completed = store.currentEntry.completedTaskIds
    return store.scheduledTasksForSelectedDate.contains { !completed.contains($0.id) }
  }

  var body: some View {
    VStack(spacing: 0) {
      // Ultra-clean top bar: menu icon on left, photo picker + flame on right
      HStack {
        Button(action: onOpenMenu) {
          ZStack(alignment: .topTrailing) {
            Image(systemName: "line.3.horizontal")
              .font(.system(size: 21, weight: .medium))
              .foregroundColor(JournalTheme.textPrimary)
              .frame(width: 40, height: 40)

            if hasOpenTasks {
              Circle()
                .fill(JournalTheme.flameOrange)
                .frame(width: 7, height: 7)
                .offset(x: -5, y: 7)
            }
          }
        }
        .buttonStyle(.plain)

        Spacer()

        HStack(spacing: 12) {
          if !store.isSelectedToday {
            Button {
              withAnimation(.easeInOut(duration: 0.18)) {
                store.jumpToToday()
              }
            } label: {
              Text("Heute")
                .font(.subheadline.weight(.semibold))
                .foregroundColor(JournalTheme.flameGold)
            }
            .buttonStyle(.plain)
          }

          PhotosPicker(selection: $selectedPhotoItem, matching: .images) {
            Image(systemName: "photo.badge.plus")
              .font(.system(size: 19, weight: .regular))
              .foregroundColor(JournalTheme.textSecondary)
              .frame(width: 36, height: 36)
          }
          .buttonStyle(.plain)

          Button {
            showStreakSheet = true
          } label: {
            let isLit = store.streak.isActiveToday && store.streak.currentStreak > 0
            HStack(spacing: 4) {
              Image(systemName: "flame.fill")
                .font(.system(size: 17))
                .foregroundColor(
                  isLit
                    ? JournalTheme.flameOrange
                    : (store.streak.currentStreak > 0
                      ? JournalTheme.flameGold.opacity(0.65)
                      : JournalTheme.textMuted)
                )
              Text("\(store.streak.currentStreak)")
                .font(.subheadline.weight(.semibold))
                .foregroundColor(isLit ? JournalTheme.flameGold : JournalTheme.textSecondary)
            }
            .padding(.horizontal, 6)
            .padding(.vertical, 6)
          }
          .buttonStyle(.plain)
        }
      }
      .padding(.horizontal, 16)
      .padding(.top, 8)
      .padding(.bottom, 6)

      // Minimal header + optional photo strip + borderless full-screen text canvas
      VStack(alignment: .leading, spacing: 0) {
        Text("Tag \(store.currentDayNumber)")
          .font(.system(size: 26, weight: .bold))
          .foregroundColor(JournalTheme.textPrimary)

        Text(JournalLogic.formatFullGermanDate(store.selectedDate))
          .font(.subheadline)
          .foregroundColor(JournalTheme.textMuted)
          .padding(.top, 2)

        if !store.currentEntry.imageIds.isEmpty {
          ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 10) {
              ForEach(store.currentEntry.imageIds, id: \.self) { imgId in
                EncryptedPhotoThumbnail(imageId: imgId, size: 78, cornerRadius: 14) {
                  viewingPhoto = FullScreenPhotoItem(id: imgId)
                }
              }
            }
            .padding(.top, 14)
          }
        }

        ZStack(alignment: .topLeading) {
          if store.currentEntry.content.isEmpty {
            Text("Schreib einfach los...")
              .font(.system(size: 17))
              .foregroundColor(JournalTheme.textMuted.opacity(0.65))
              .padding(.top, 8)
              .padding(.leading, 4)
              .allowsHitTesting(false)
          }

          TextEditor(
            text: Binding(
              get: { store.currentEntry.content },
              set: { store.updateContent($0) }
            )
          )
          .font(.system(size: 17))
          .lineSpacing(6)
          .foregroundColor(JournalTheme.textPrimary)
          .tint(JournalTheme.flameOrange)
          .scrollContentBackground(.hidden)
          .background(Color.clear)
        }
        .padding(.top, 14)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
      }
      .padding(.horizontal, 22)
    }
    .background(JournalTheme.obsidianBg.ignoresSafeArea())
    .onChange(of: selectedPhotoItem) { newItem in
      guard let newItem else { return }
      Task {
        if let rawData = try? await newItem.loadTransferable(type: Data.self) {
          await store.addEntryPhoto(rawData: rawData)
        }
        selectedPhotoItem = nil
      }
    }
    .fullScreenCover(item: $viewingPhoto) { item in
      FullScreenPhotoSheet(imageId: item.id) {
        store.removeEntryPhoto(item.id)
      }
    }
    .sheet(isPresented: $showStreakSheet) {
      StreakStatsSheet(streak: store.streak)
        .presentationDetents([.height(310)])
        .presentationDragIndicator(.visible)
    }
  }
}

private struct StreakStatsSheet: View {
  let streak: StreakInfo

  var body: some View {
    ZStack {
      JournalTheme.surfaceCard.ignoresSafeArea()
      VStack(alignment: .leading, spacing: 18) {
        HStack(spacing: 12) {
          ZStack {
            Circle()
              .fill(JournalTheme.flameSoftBg)
              .frame(width: 42, height: 42)
            Image(systemName: "flame.fill")
              .font(.system(size: 20))
              .foregroundColor(JournalTheme.flameOrange)
          }
          VStack(alignment: .leading, spacing: 2) {
            Text("Deine Serie")
              .font(.title3.weight(.semibold))
              .foregroundColor(JournalTheme.textPrimary)
            Text(streak.isActiveToday ? "Flamme heute aktiv" : "Heute noch offen")
              .font(.caption)
              .foregroundColor(streak.isActiveToday ? JournalTheme.flameGold : JournalTheme.textSecondary)
          }
        }

        HStack(spacing: 10) {
          statBox(label: "Aktuell", value: "\(streak.currentStreak)", color: JournalTheme.flameOrange)
          statBox(label: "Rekord", value: "\(streak.longestStreak)", color: JournalTheme.flameGold)
        }
        HStack(spacing: 10) {
          statBox(label: "Tage gesamt", value: "\(streak.totalJournalDays)", color: JournalTheme.accentIndigo)
          let avgText = streak.averageMood.map { String(format: "%.1f", $0).replacingOccurrences(of: ".", with: ",") } ?? "–"
          statBox(label: "Ø Level", value: avgText, color: JournalTheme.successGreen)
        }
      }
      .padding(22)
    }
  }

  private func statBox(label: String, value: String, color: Color) -> some View {
    VStack(alignment: .leading, spacing: 4) {
      Text(value)
        .font(.system(size: 24, weight: .bold))
        .foregroundColor(color)
      Text(label)
        .font(.caption)
        .foregroundColor(JournalTheme.textSecondary)
    }
    .frame(maxWidth: .infinity, alignment: .leading)
    .padding(14)
    .background(JournalTheme.surfaceElevated)
    .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
  }
}
