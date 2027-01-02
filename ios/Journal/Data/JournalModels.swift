import Foundation

struct AppSettings: Codable, Equatable {
  var biometricLockEnabled: Bool = false
  var reminderEnabled: Bool = false
  var reminderHour: Int = 20
  var reminderMinute: Int = 0
}

struct JournalData: Codable, Equatable {
  var startDate: String? = nil
  var entries: [String: JournalEntry] = [:]
  var goals: [Goal] = []
  var tasks: [RecurringTask] = []
  var settings: AppSettings = AppSettings()
}

struct JournalEntry: Codable, Equatable {
  var date: String
  var content: String = ""
  var moodLevel: Int? = nil
  var completedTaskIds: Set<String> = []
  var imageIds: [String] = []
  var updatedAt: TimeInterval = 0

  var isJournalDone: Bool {
    !content.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
      || moodLevel != nil
      || !imageIds.isEmpty
  }
}

struct Goal: Codable, Equatable, Identifiable {
  var id: String
  var title: String
  var description: String = ""
  /// Optional ISO YYYY-MM-DD deadline
  var deadline: String? = nil
  var imageId: String? = nil
  var isCompleted: Bool = false
  var createdAt: TimeInterval = 0
}

struct RecurringTask: Codable, Equatable, Identifiable {
  var id: String
  var title: String
  var goalId: String? = nil
  /// ISO weekday values: 1 = Montag .. 7 = Sonntag
  var repeatDays: Set<Int> = []
  /// Optional ISO YYYY-MM-DD for a one-off task
  var specificDate: String? = nil
  var createdAt: TimeInterval = 0
}

struct StreakInfo: Equatable {
  let currentStreak: Int
  let longestStreak: Int
  let isActiveToday: Bool
  let totalJournalDays: Int
  let averageMood: Double?
}

struct DayOverviewItem: Identifiable, Equatable {
  var id: String { dateIso }
  let date: Date
  let dateIso: String
  let dayNumber: Int
  let isToday: Bool
  let moodLevel: Int?
  let previewText: String
  let completedTasksCount: Int
  let totalTasksCount: Int
  let isJournalDone: Bool
  let imageCount: Int
}

struct DeadlineDisplay: Equatable {
  let label: String
  let isOverdue: Bool
  let isDueToday: Bool
}
