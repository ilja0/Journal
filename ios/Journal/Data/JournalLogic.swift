import Foundation

enum JournalLogic {
  static let germanLocale = Locale(identifier: "de_DE")

  static let weekdayLabels: [(Int, String)] = [
    (1, "Mo"), (2, "Di"), (3, "Mi"), (4, "Do"), (5, "Fr"), (6, "Sa"), (7, "So"),
  ]

  private static let isoFormatter: DateFormatter = {
    let f = DateFormatter()
    f.calendar = Calendar(identifier: .gregorian)
    f.locale = Locale(identifier: "en_US_POSIX")
    f.dateFormat = "yyyy-MM-dd"
    return f
  }()

  private static let fullGermanFormatter: DateFormatter = {
    let f = DateFormatter()
    f.locale = germanLocale
    f.dateFormat = "EEEE, d. MMMM yyyy"
    return f
  }()

  private static let shortGermanFormatter: DateFormatter = {
    let f = DateFormatter()
    f.locale = germanLocale
    f.dateFormat = "d. MMM"
    return f
  }()

  private static let mediumGermanFormatter: DateFormatter = {
    let f = DateFormatter()
    f.locale = germanLocale
    f.dateFormat = "d. MMM yyyy"
    return f
  }()

  private static let shortWeekdayFormatter: DateFormatter = {
    let f = DateFormatter()
    f.locale = germanLocale
    f.dateFormat = "EEE"
    return f
  }()

  static func startOfDay(_ date: Date = Date()) -> Date {
    Calendar.current.startOfDay(for: date)
  }

  static func isoString(from date: Date) -> String {
    isoFormatter.string(from: startOfDay(date))
  }

  static func date(fromIso iso: String) -> Date? {
    isoFormatter.date(from: iso).map { startOfDay($0) }
  }

  /// ISO weekday: 1 = Monday .. 7 = Sunday
  static func isoWeekday(for date: Date) -> Int {
    let calWeekday = Calendar.current.component(.weekday, from: date) // 1 = Sun, 2 = Mon .. 7 = Sat
    return calWeekday == 1 ? 7 : calWeekday - 1
  }

  static func formatFullGermanDate(_ date: Date) -> String {
    fullGermanFormatter.string(from: date)
  }

  static func formatShortGermanDate(_ date: Date) -> String {
    shortGermanFormatter.string(from: date)
  }

  static func formatMediumGermanDate(_ date: Date) -> String {
    mediumGermanFormatter.string(from: date)
  }

  static func formatShortWeekday(_ date: Date) -> String {
    shortWeekdayFormatter.string(from: date).replacingOccurrences(of: ".", with: "")
  }

  static func formatRepeatDays(_ task: RecurringTask) -> String {
    if task.repeatDays.count == 7 { return "Jeden Tag" }
    if task.repeatDays == Set([1, 2, 3, 4, 5]) { return "Mo – Fr" }
    if task.repeatDays == Set([6, 7]) { return "Wochenende" }
    if !task.repeatDays.isEmpty {
      return weekdayLabels
        .filter { task.repeatDays.contains($0.0) }
        .map { $0.1 }
        .joined(separator: ", ")
    }
    if let specific = task.specificDate, let parsed = date(fromIso: specific) {
      return "Am \(formatShortGermanDate(parsed))"
    }
    return "Einmalig"
  }

  static func dayNumber(for date: Date, startDate: Date) -> Int {
    let diff = Calendar.current.dateComponents([.day], from: startOfDay(startDate), to: startOfDay(date)).day ?? 0
    return max(1, diff + 1)
  }

  static func resolveStartDate(data: JournalData, today: Date) -> Date {
    var candidates: [Date] = [startOfDay(today)]
    if let start = data.startDate, let parsed = date(fromIso: start) {
      candidates.append(parsed)
    }
    for key in data.entries.keys {
      if let parsed = date(fromIso: key) {
        candidates.append(parsed)
      }
    }
    return candidates.min() ?? startOfDay(today)
  }

  static func tasks(for date: Date, from allTasks: [RecurringTask]) -> [RecurringTask] {
    let weekday = isoWeekday(for: date)
    let iso = isoString(from: date)
    return allTasks.filter { task in
      task.repeatDays.contains(weekday) || task.specificDate == iso
    }
  }

  static func calculateStreak(entries: [String: JournalEntry], today: Date) -> StreakInfo {
    let completedDates: Set<String> = Set(
      entries.values.filter { $0.isJournalDone }.map { $0.date }
    )
    let todayStart = startOfDay(today)
    let todayIso = isoString(from: todayStart)
    let yesterdayDate = Calendar.current.date(byAdding: .day, value: -1, to: todayStart) ?? todayStart
    let yesterdayIso = isoString(from: yesterdayDate)

    let isActiveToday = completedDates.contains(todayIso)
    let currentStreak: Int
    if isActiveToday {
      currentStreak = countConsecutiveBackwards(completedDates, from: todayStart)
    } else if completedDates.contains(yesterdayIso) {
      currentStreak = countConsecutiveBackwards(completedDates, from: yesterdayDate)
    } else {
      currentStreak = 0
    }

    let parsedDates = completedDates.compactMap { date(fromIso: $0) }.sorted()
    var longest = parsedDates.isEmpty ? 0 : 1
    var run = 1
    if parsedDates.count > 1 {
      for i in 1..<parsedDates.count {
        let diff = Calendar.current.dateComponents([.day], from: parsedDates[i - 1], to: parsedDates[i]).day ?? 0
        if diff == 1 {
          run += 1
          longest = max(longest, run)
        } else {
          run = 1
        }
      }
    }

    let moods = entries.values.compactMap { $0.moodLevel }
    let avgMood = moods.isEmpty ? nil : Double(moods.reduce(0, +)) / Double(moods.count)

    return StreakInfo(
      currentStreak: currentStreak,
      longestStreak: longest,
      isActiveToday: isActiveToday,
      totalJournalDays: completedDates.count,
      averageMood: avgMood
    )
  }

  private static func countConsecutiveBackwards(_ dates: Set<String>, from start: Date) -> Int {
    var count = 0
    var cursor = startOfDay(start)
    while dates.contains(isoString(from: cursor)) {
      count += 1
      guard let prev = Calendar.current.date(byAdding: .day, value: -1, to: cursor) else { break }
      cursor = prev
    }
    return count
  }

  static func buildDayOverviewList(data: JournalData, today: Date) -> [DayOverviewItem] {
    let startDate = resolveStartDate(data: data, today: today)
    let todayStart = startOfDay(today)
    let todayIso = isoString(from: todayStart)

    var dateSet = Set<String>([todayIso])
    for key in data.entries.keys {
      if date(fromIso: key) != nil {
        dateSet.insert(key)
      }
    }

    let sortedDates = dateSet.compactMap { date(fromIso: $0) }.sorted(by: >)
    return sortedDates.map { d in
      let iso = isoString(from: d)
      let entry = data.entries[iso]
      let scheduled = tasks(for: d, from: data.tasks)
      let completedCount = scheduled.filter { entry?.completedTaskIds.contains($0.id) == true }.count
      let preview = (entry?.content ?? "")
        .trimmingCharacters(in: .whitespacesAndNewlines)
        .replacingOccurrences(of: "\\s+", with: " ", options: .regularExpression)
        .prefix(72)

      return DayOverviewItem(
        date: d,
        dateIso: iso,
        dayNumber: dayNumber(for: d, startDate: startDate),
        isToday: iso == todayIso,
        moodLevel: entry?.moodLevel,
        previewText: String(preview),
        completedTasksCount: completedCount,
        totalTasksCount: scheduled.count,
        isJournalDone: entry?.isJournalDone == true,
        imageCount: entry?.imageIds.count ?? 0
      )
    }
  }

  static func formatGoalDeadline(deadlineIso: String?, today: Date, isCompleted: Bool) -> DeadlineDisplay? {
    guard let iso = deadlineIso, !iso.isEmpty, let deadlineDate = date(fromIso: iso) else {
      return nil
    }
    let dateText = formatMediumGermanDate(deadlineDate)
    if isCompleted {
      return DeadlineDisplay(label: "Bis \(dateText)", isOverdue: false, isDueToday: false)
    }
    let daysLeft = Calendar.current.dateComponents([.day], from: startOfDay(today), to: startOfDay(deadlineDate)).day ?? 0
    if daysLeft < 0 {
      return DeadlineDisplay(label: "Überfällig · \(dateText)", isOverdue: true, isDueToday: false)
    } else if daysLeft == 0 {
      return DeadlineDisplay(label: "Heute fällig · \(dateText)", isOverdue: false, isDueToday: true)
    } else if daysLeft == 1 {
      return DeadlineDisplay(label: "Morgen · \(dateText)", isOverdue: false, isDueToday: false)
    } else {
      return DeadlineDisplay(label: "Noch \(daysLeft) Tage · \(dateText)", isOverdue: false, isDueToday: false)
    }
  }

  static func moodLabel(_ level: Int) -> String {
    switch level {
    case 1: return "Schwierig"
    case 2: return "Naja"
    case 3: return "Okay"
    case 4: return "Gut"
    case 5: return "Stark"
    default: return ""
    }
  }
}
