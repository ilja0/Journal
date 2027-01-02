import SwiftUI

private enum ActiveScreen {
  case daily
  case goals
  case settings
}

@main
struct JournalApp: App {
  @StateObject private var store = JournalStore()

  var body: some Scene {
    WindowGroup {
      RootContentView(store: store)
        .preferredColorScheme(.dark)
    }
  }
}

private struct RootContentView: View {
  @ObservedObject var store: JournalStore
  @Environment(\.scenePhase) private var scenePhase
  @Environment(\.openURL) private var openURL

  @State private var activeScreen: ActiveScreen = .daily
  @State private var isDrawerOpen: Bool = false
  @State private var isLocked: Bool = false
  @State private var initializedLock: Bool = false

  private let drawerWidth: CGFloat = 316

  var body: some View {
    ZStack(alignment: .leading) {
      JournalTheme.obsidianBg.ignoresSafeArea()

      Group {
        switch activeScreen {
        case .daily:
          DailyJournalView(store: store) {
            withAnimation(.spring(response: 0.28, dampingFraction: 0.88)) {
              isDrawerOpen = true
            }
          }
        case .goals:
          GoalsAndTasksView(store: store) {
            withAnimation(.easeInOut(duration: 0.2)) {
              activeScreen = .daily
            }
          }
        case .settings:
          SettingsView(store: store) {
            withAnimation(.easeInOut(duration: 0.2)) {
              activeScreen = .daily
            }
          }
        }
      }

      // Dimmed backdrop when drawer is open
      if isDrawerOpen {
        Color.black.opacity(0.55)
          .ignoresSafeArea()
          .onTapGesture {
            withAnimation(.spring(response: 0.26, dampingFraction: 0.9)) {
              isDrawerOpen = false
            }
          }
          .transition(.opacity)
      }

      // Slide-in left menu drawer
      if isDrawerOpen {
        DrawerMenuView(
          store: store,
          onSelectDate: { date in
            store.selectDate(date)
            activeScreen = .daily
            withAnimation(.spring(response: 0.26, dampingFraction: 0.9)) {
              isDrawerOpen = false
            }
          },
          onOpenGoals: {
            activeScreen = .goals
            withAnimation(.spring(response: 0.26, dampingFraction: 0.9)) {
              isDrawerOpen = false
            }
          },
          onOpenSettings: {
            activeScreen = .settings
            withAnimation(.spring(response: 0.26, dampingFraction: 0.9)) {
              isDrawerOpen = false
            }
          }
        )
        .frame(width: drawerWidth)
        .transition(.move(edge: .leading))
      }

      // Biometric Lock Overlay
      if isLocked {
        BiometricLockView {
          triggerUnlock()
        }
        .transition(.opacity)
      }
    }
    .onAppear {
      if !initializedLock {
        initializedLock = true
        if store.data.settings.biometricLockEnabled {
          isLocked = true
          triggerUnlock()
        }
      }
    }
    .onChange(of: scenePhase) { phase in
      switch phase {
      case .active:
        store.refreshTodayIfNeeded()
      case .background:
        if store.data.settings.biometricLockEnabled {
          isLocked = true
        }
      default:
        break
      }
    }
    .alert(
      "Update verfügbar (\(store.availableUpdate?.latestVersion ?? ""))",
      isPresented: Binding(
        get: { store.availableUpdate != nil && !store.updateDismissed && !isLocked },
        set: { if !$0 { store.updateDismissed = true } }
      )
    ) {
      Button("Herunterladen") {
        if let urlStr = store.availableUpdate?.downloadUrl, let url = URL(string: urlStr) {
          openURL(url)
        }
        store.updateDismissed = true
      }
      Button("Später", role: .cancel) {
        store.updateDismissed = true
      }
    } message: {
      Text("Eine neue Version von Journal ist auf GitHub verfügbar.")
    }
  }

  private func triggerUnlock() {
    Task {
      let ok = await BiometricHelper.authenticate()
      if ok {
        withAnimation(.easeOut(duration: 0.2)) {
          isLocked = false
        }
      }
    }
  }
}
