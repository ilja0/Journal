import Foundation
import UserNotifications

enum ReminderScheduler {
  private static let notificationId = "journal_daily_reminder"

  static func requestPermission() async -> Bool {
    do {
      return try await UNUserNotificationCenter.current()
        .requestAuthorization(options: [.alert, .sound, .badge])
    } catch {
      return false
    }
  }

  static func apply(enabled: Bool, hour: Int, minute: Int) {
    let center = UNUserNotificationCenter.current()
    center.removePendingNotificationRequests(withIdentifiers: [notificationId])
    guard enabled else { return }

    let content = UNMutableNotificationContent()
    content.title = "Zeit für dein Journal"
    content.body = "Schreib kurz über deinen Tag und halte deine Flamme am Laufen."
    content.sound = .default

    var dateComponents = DateComponents()
    dateComponents.hour = hour
    dateComponents.minute = minute

    let trigger = UNCalendarNotificationTrigger(dateMatching: dateComponents, repeats: true)
    let request = UNNotificationRequest(identifier: notificationId, content: content, trigger: trigger)
    center.add(request)
  }
}
