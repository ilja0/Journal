import Foundation

@MainActor
final class JournalStore: ObservableObject {
  @Published private(set) var data: JournalData
  @Published var today: Date = JournalLogic.startOfDay()
  @Published var selectedDate: Date = JournalLogic.startOfDay()
  @Published var availableUpdate: AppUpdateInfo? = nil
  @Published var updateDismissed: Bool = false
  @Published var updateCheckStatus: UpdateCheckStatus = .idle

  private let storageUrl: URL
  private let encoder = JSONEncoder()
  private let decoder = JSONDecoder()

  init() {
    let appSupport = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first!
    try? FileManager.default.createDirectory(at: appSupport, withIntermediateDirectories: true)
    var dir = appSupport
    var values = URLResourceValues()
    values.isExcludedFromBackup = true
    try? dir.setResourceValues(values)

    self.storageUrl = appSupport.appendingPathComponent("journal_data.enc")
    self.data = Self.loadInitial(from: storageUrl, decoder: decoder)
    if self.data.startDate == nil {
      self.data.startDate = JournalLogic.isoString(from: Date())
      persist()
    }

    Task {
      await checkForUpdatesSilently()
    }
  }

  private static func loadInitial(from url: URL, decoder: JSONDecoder) -> JournalData {
    guard let encrypted = try? Data(contentsOf: url),
          let decrypted = try? CryptoManager.decrypt(encrypted),
          let decoded = try? decoder.decode(JournalData.self, from: decrypted) else {
      return JournalData(startDate: JournalLogic.isoString(from: Date()))
    }
    return decoded
  }

  private func persist() {
    let snapshot = data
    let url = storageUrl
    let encoder = self.encoder
    Task.detached(priority: .utility) {
      guard let raw = try? encoder.encode(snapshot),
            let encrypted = try? CryptoManager.encrypt(raw) else { return }
      try? encrypted.write(to: url, options: [.atomic, .completeFileProtection])
    }
  }

  // MARK: - Computed Properties

  var selectedDateIso: String { JournalLogic.isoString(from: selectedDate) }
  var isSelectedToday: Bool { selectedDateIso == JournalLogic.isoString(from: today) }

  var currentDayNumber: Int {
    let start = JournalLogic.resolveStartDate(data: data, today: today)
    return JournalLogic.dayNumber(for: selectedDate, startDate: start)
  }

  var currentEntry: JournalEntry {
    data.entries[selectedDateIso] ?? JournalEntry(date: selectedDateIso)
  }

  var scheduledTasksForSelectedDate: [RecurringTask] {
    JournalLogic.tasks(for: selectedDate, from: data.tasks)
  }

  var streak: StreakInfo {
    JournalLogic.calculateStreak(entries: data.entries, today: today)
  }

  var overviewDays: [DayOverviewItem] {
    JournalLogic.buildDayOverviewList(data: data, today: today)
  }

  // MARK: - Navigation & Date

  func refreshTodayIfNeeded() {
    let now = JournalLogic.startOfDay()
    if now != today {
      let wasOnToday = isSelectedToday
      today = now
      if wasOnToday {
        selectedDate = now
      }
    }
  }

  func selectDate(_ date: Date) {
    selectedDate = JournalLogic.startOfDay(date)
  }

  func jumpToToday() {
    let now = JournalLogic.startOfDay()
    today = now
    selectedDate = now
  }

  // MARK: - Journal Entry Actions

  func updateContent(_ text: String) {
    let key = selectedDateIso
    var entry = data.entries[key] ?? JournalEntry(date: key)
    entry.content = text
    entry.updatedAt = Date().timeIntervalSince1970
    if data.startDate == nil { data.startDate = key }
    data.entries[key] = entry
    persist()
  }

  func selectMood(_ level: Int) {
    let key = selectedDateIso
    var entry = data.entries[key] ?? JournalEntry(date: key)
    entry.moodLevel = (entry.moodLevel == level) ? nil : level
    entry.updatedAt = Date().timeIntervalSince1970
    if data.startDate == nil { data.startDate = key }
    data.entries[key] = entry
    persist()
  }

  func addEntryPhoto(rawData: Data) async {
    let key = selectedDateIso
    guard let imageId = await EncryptedImageStore.shared.saveEncryptedImage(data: rawData) else { return }
    var entry = data.entries[key] ?? JournalEntry(date: key)
    entry.imageIds.append(imageId)
    entry.updatedAt = Date().timeIntervalSince1970
    if data.startDate == nil { data.startDate = key }
    data.entries[key] = entry
    persist()
  }

  func removeEntryPhoto(_ imageId: String) {
    let key = selectedDateIso
    guard var entry = data.entries[key] else { return }
    entry.imageIds.removeAll { $0 == imageId }
    entry.updatedAt = Date().timeIntervalSince1970
    data.entries[key] = entry
    EncryptedImageStore.shared.deleteImage(id: imageId)
    persist()
  }

  func toggleTask(_ taskId: String) {
    let key = selectedDateIso
    var entry = data.entries[key] ?? JournalEntry(date: key)
    if entry.completedTaskIds.contains(taskId) {
      entry.completedTaskIds.remove(taskId)
    } else {
      entry.completedTaskIds.insert(taskId)
    }
    entry.updatedAt = Date().timeIntervalSince1970
    if data.startDate == nil { data.startDate = key }
    data.entries[key] = entry
    persist()
  }

  // MARK: - Goals & Recurring Tasks

  func addGoal(title: String, description: String, deadline: String?, imageId: String?) {
    let trimmed = title.trimmingCharacters(in: .whitespacesAndNewlines)
    guard !trimmed.isEmpty else { return }
    let goal = Goal(
      id: UUID().uuidString,
      title: trimmed,
      description: description.trimmingCharacters(in: .whitespacesAndNewlines),
      deadline: deadline?.isEmpty == false ? deadline : nil,
      imageId: imageId,
      isCompleted: false,
      createdAt: Date().timeIntervalSince1970
    )
    data.goals.insert(goal, at: 0)
    persist()
  }

  func updateGoal(id: String, title: String, description: String, deadline: String?, imageId: String?) {
    let trimmed = title.trimmingCharacters(in: .whitespacesAndNewlines)
    guard !trimmed.isEmpty, let idx = data.goals.firstIndex(where: { $0.id == id }) else { return }
    let oldImageId = data.goals[idx].imageId
    data.goals[idx].title = trimmed
    data.goals[idx].description = description.trimmingCharacters(in: .whitespacesAndNewlines)
    data.goals[idx].deadline = deadline?.isEmpty == false ? deadline : nil
    data.goals[idx].imageId = imageId
    if let old = oldImageId, old != imageId {
      EncryptedImageStore.shared.deleteImage(id: old)
    }
    persist()
  }

  func toggleGoalCompleted(_ id: String) {
    guard let idx = data.goals.firstIndex(where: { $0.id == id }) else { return }
    data.goals[idx].isCompleted.toggle()
    persist()
  }

  func deleteGoal(_ id: String) {
    if let old = data.goals.first(where: { $0.id == id })?.imageId {
      EncryptedImageStore.shared.deleteImage(id: old)
    }
    data.goals.removeAll { $0.id == id }
    for idx in data.tasks.indices where data.tasks[idx].goalId == id {
      data.tasks[idx].goalId = nil
    }
    persist()
  }

  func addTask(title: String, repeatDays: Set<Int>, goalId: String?, specificDate: String? = nil) {
    let trimmed = title.trimmingCharacters(in: .whitespacesAndNewlines)
    guard !trimmed.isEmpty else { return }
    let task = RecurringTask(
      id: UUID().uuidString,
      title: trimmed,
      goalId: goalId,
      repeatDays: repeatDays,
      specificDate: repeatDays.isEmpty ? (specificDate ?? JournalLogic.isoString(from: today)) : nil,
      createdAt: Date().timeIntervalSince1970
    )
    data.tasks.insert(task, at: 0)
    persist()
  }

  func updateTask(id: String, title: String, repeatDays: Set<Int>, goalId: String?, specificDate: String? = nil) {
    let trimmed = title.trimmingCharacters(in: .whitespacesAndNewlines)
    guard !trimmed.isEmpty, let idx = data.tasks.firstIndex(where: { $0.id == id }) else { return }
    data.tasks[idx].title = trimmed
    data.tasks[idx].repeatDays = repeatDays
    data.tasks[idx].goalId = goalId
    data.tasks[idx].specificDate = repeatDays.isEmpty ? (specificDate ?? data.tasks[idx].specificDate ?? JournalLogic.isoString(from: today)) : nil
    persist()
  }

  func deleteTask(_ id: String) {
    data.tasks.removeAll { $0.id == id }
    persist()
  }

  // MARK: - Settings

  func setBiometricLockEnabled(_ enabled: Bool) {
    data.settings.biometricLockEnabled = enabled
    persist()
  }

  func setReminderEnabled(_ enabled: Bool) {
    data.settings.reminderEnabled = enabled
    persist()
    ReminderScheduler.apply(
      enabled: enabled,
      hour: data.settings.reminderHour,
      minute: data.settings.reminderMinute
    )
  }

  func setReminderTime(hour: Int, minute: Int) {
    data.settings.reminderHour = hour
    data.settings.reminderMinute = minute
    persist()
    ReminderScheduler.apply(
      enabled: data.settings.reminderEnabled,
      hour: hour,
      minute: minute
    )
  }

  // MARK: - Updates

  func checkForUpdatesSilently() async {
    let current = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "1.1.0"
    if let info = await UpdateChecker.checkForUpdate(currentVersion: current) {
      availableUpdate = info
      updateCheckStatus = .available(info)
    }
  }

  func checkForUpdatesManually() async {
    updateCheckStatus = .checking
    let current = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "1.1.0"
    if let info = await UpdateChecker.checkForUpdate(currentVersion: current) {
      availableUpdate = info
      updateDismissed = false
      updateCheckStatus = .available(info)
    } else {
      updateCheckStatus = .upToDate
    }
  }
}
