import PhotosUI
import SwiftUI

struct GoalsAndTasksView: View {
  @ObservedObject var store: JournalStore
  let onBack: () -> Void

  @State private var selectedTab: Int = 0 // 0 = Aufgaben, 1 = Ziele
  @State private var showTaskSheet: Bool = false
  @State private var editingTask: RecurringTask? = nil
  @State private var showGoalSheet: Bool = false
  @State private var editingGoal: Goal? = nil
  @State private var viewingPhoto: FullScreenPhotoItem? = nil

  private var goalsById: [String: Goal] {
    Dictionary(uniqueKeysWithValues: store.data.goals.map { ($0.id, $0) })
  }

  var body: some View {
    ZStack(alignment: .bottomTrailing) {
      JournalTheme.obsidianBg.ignoresSafeArea()

      VStack(spacing: 12) {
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

          VStack(alignment: .leading, spacing: 2) {
            Text("Ziele & Aufgaben")
              .font(.title3.weight(.semibold))
              .foregroundColor(JournalTheme.textPrimary)
            Text("Tasks erscheinen automatisch an ihren Tagen")
              .font(.caption2)
              .foregroundColor(JournalTheme.textSecondary)
          }
          Spacer()
        }
        .padding(.horizontal, 18)
        .padding(.top, 10)

        // Segmented Switcher
        HStack(spacing: 4) {
          segmentButton(title: "Aufgaben (\(store.data.tasks.count))", isSelected: selectedTab == 0) {
            withAnimation(.easeInOut(duration: 0.16)) { selectedTab = 0 }
          }
          segmentButton(title: "Ziele (\(store.data.goals.count))", isSelected: selectedTab == 1) {
            withAnimation(.easeInOut(duration: 0.16)) { selectedTab = 1 }
          }
        }
        .padding(4)
        .background(JournalTheme.surfaceCard)
        .clipShape(RoundedRectangle(cornerRadius: 15, style: .continuous))
        .overlay(
          RoundedRectangle(cornerRadius: 15, style: .continuous)
            .stroke(JournalTheme.surfaceHairline, lineWidth: 1)
        )
        .padding(.horizontal, 18)

        ScrollView(showsIndicators: false) {
          if selectedTab == 0 {
            if store.data.tasks.isEmpty {
              emptyCard(
                icon: "repeat",
                title: "Noch keine Aufgaben",
                subtitle: "Erstelle z. B. „30 Minuten Sport“ für jeden Dienstag & Donnerstag – dann erscheint die Aufgabe automatisch an genau diesen Tagen.",
                actionTitle: "Erste Aufgabe anlegen"
              ) {
                editingTask = nil
                showTaskSheet = true
              }
            } else {
              LazyVStack(spacing: 12) {
                ForEach(store.data.tasks) { task in
                  taskCard(task)
                }
              }
              .padding(.horizontal, 18)
              .padding(.bottom, 90)
            }
          } else {
            if store.data.goals.isEmpty {
              emptyCard(
                icon: "flag.fill",
                title: "Noch keine Ziele",
                subtitle: "Setze dir persönliche Ziele mit Deadline & Bild und verknüpfe sie mit deinen wöchentlichen Aufgaben.",
                actionTitle: "Erstes Ziel anlegen"
              ) {
                editingGoal = nil
                showGoalSheet = true
              }
            } else {
              LazyVStack(spacing: 12) {
                ForEach(store.data.goals) { goal in
                  goalCard(goal)
                }
              }
              .padding(.horizontal, 18)
              .padding(.bottom, 90)
            }
          }
        }
      }

      // Floating + Button
      Button {
        if selectedTab == 0 {
          editingTask = nil
          showTaskSheet = true
        } else {
          editingGoal = nil
          showGoalSheet = true
        }
      } label: {
        Image(systemName: "plus")
          .font(.system(size: 22, weight: .bold))
          .foregroundColor(JournalTheme.obsidianBg)
          .frame(width: 56, height: 56)
          .background(JournalTheme.flameOrange)
          .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
          .shadow(color: JournalTheme.flameOrange.opacity(0.35), radius: 12, y: 4)
      }
      .padding(22)
    }
    .sheet(isPresented: $showTaskSheet) {
      TaskEditorSheet(
        initialTask: editingTask,
        goals: store.data.goals,
        todayIso: JournalLogic.isoString(from: store.today)
      ) { title, repeatDays, goalId, specificDate in
        if let existing = editingTask {
          store.updateTask(id: existing.id, title: title, repeatDays: repeatDays, goalId: goalId, specificDate: specificDate)
        } else {
          store.addTask(title: title, repeatDays: repeatDays, goalId: goalId, specificDate: specificDate)
        }
      }
    }
    .sheet(isPresented: $showGoalSheet) {
      GoalEditorSheet(initialGoal: editingGoal, today: store.today) { title, desc, deadline, imgId in
        if let existing = editingGoal {
          store.updateGoal(id: existing.id, title: title, description: desc, deadline: deadline, imageId: imgId)
        } else {
          store.addGoal(title: title, description: desc, deadline: deadline, imageId: imgId)
        }
      }
    }
    .fullScreenCover(item: $viewingPhoto) { item in
      FullScreenPhotoSheet(imageId: item.id)
    }
  }

  private func segmentButton(title: String, isSelected: Bool, action: @escaping () -> Void) -> some View {
    Button(action: action) {
      Text(title)
        .font(.subheadline.weight(.semibold))
        .foregroundColor(isSelected ? JournalTheme.textPrimary : JournalTheme.textSecondary)
        .frame(maxWidth: .infinity)
        .padding(.vertical, 10)
        .background(isSelected ? JournalTheme.surfaceElevated : Color.clear)
        .clipShape(RoundedRectangle(cornerRadius: 11, style: .continuous))
    }
    .buttonStyle(.plain)
  }

  private func taskCard(_ task: RecurringTask) -> some View {
    VStack(alignment: .leading, spacing: 10) {
      HStack {
        VStack(alignment: .leading, spacing: 2) {
          Text(task.title)
            .font(.headline)
            .foregroundColor(JournalTheme.textPrimary)
          if let gid = task.goalId, let gTitle = goalsById[gid]?.title {
            Text("Ziel: \(gTitle)")
              .font(.caption)
              .foregroundColor(JournalTheme.accentIndigo)
          }
        }
        Spacer()
        Button {
          store.deleteTask(task.id)
        } label: {
          Image(systemName: "trash")
            .foregroundColor(JournalTheme.textMuted)
            .padding(6)
        }
        .buttonStyle(.plain)
      }

      if !task.repeatDays.isEmpty {
        HStack(spacing: 6) {
          ForEach(JournalLogic.weekdayLabels, id: \.0) { dayVal, label in
            let active = task.repeatDays.contains(dayVal)
            Text(label)
              .font(.caption2.weight(active ? .bold : .regular))
              .foregroundColor(active ? JournalTheme.flameGold : JournalTheme.textMuted)
              .frame(maxWidth: .infinity)
              .padding(.vertical, 6)
              .background(active ? JournalTheme.flameSoftBg : JournalTheme.surfaceElevated)
              .clipShape(RoundedRectangle(cornerRadius: 8, style: .continuous))
              .overlay(
                RoundedRectangle(cornerRadius: 8, style: .continuous)
                  .stroke(active ? JournalTheme.flameBorder : JournalTheme.surfaceHairline, lineWidth: 1)
              )
          }
        }
      } else {
        Text(JournalLogic.formatRepeatDays(task))
          .font(.caption)
          .foregroundColor(JournalTheme.textSecondary)
      }
    }
    .padding(16)
    .background(JournalTheme.surfaceCard)
    .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
    .overlay(
      RoundedRectangle(cornerRadius: 18, style: .continuous)
        .stroke(JournalTheme.surfaceHairline, lineWidth: 1)
    )
    .onTapGesture {
      editingTask = task
      showTaskSheet = true
    }
  }

  private func goalCard(_ goal: Goal) -> some View {
    let deadline = JournalLogic.formatGoalDeadline(
      deadlineIso: goal.deadline,
      today: store.today,
      isCompleted: goal.isCompleted
    )
    let linkedCount = store.data.tasks.filter { $0.goalId == goal.id }.count

    return HStack(spacing: 12) {
      Button {
        store.toggleGoalCompleted(goal.id)
      } label: {
        ZStack {
          Circle()
            .fill(goal.isCompleted ? JournalTheme.successGreen : Color.clear)
            .frame(width: 26, height: 26)
          Circle()
            .stroke(goal.isCompleted ? JournalTheme.successGreen : JournalTheme.textMuted, lineWidth: 1.5)
            .frame(width: 26, height: 26)
          if goal.isCompleted {
            Image(systemName: "checkmark")
              .font(.system(size: 13, weight: .bold))
              .foregroundColor(JournalTheme.obsidianBg)
          }
        }
      }
      .buttonStyle(.plain)

      if let imgId = goal.imageId, !imgId.isEmpty {
        EncryptedPhotoThumbnail(imageId: imgId, size: 50, cornerRadius: 11) {
          viewingPhoto = FullScreenPhotoItem(id: imgId)
        }
      }

      VStack(alignment: .leading, spacing: 4) {
        Text(goal.title)
          .font(.headline)
          .foregroundColor(goal.isCompleted ? JournalTheme.textMuted : JournalTheme.textPrimary)
          .strikethrough(goal.isCompleted)

        if !goal.description.isEmpty {
          Text(goal.description)
            .font(.subheadline)
            .foregroundColor(JournalTheme.textSecondary)
            .lineLimit(2)
        }

        if let deadline {
          let badgeColor: Color = goal.isCompleted
            ? JournalTheme.textMuted
            : (deadline.isOverdue ? JournalTheme.dangerRed : (deadline.isDueToday ? JournalTheme.flameGold : JournalTheme.flameOrange))
          HStack(spacing: 5) {
            Image(systemName: "calendar")
              .font(.system(size: 11))
            Text(deadline.label)
              .font(.caption2.weight(.semibold))
          }
          .foregroundColor(badgeColor)
        }

        if linkedCount > 0 {
          Text("\(linkedCount) verknüpfte \(linkedCount == 1 ? "Aufgabe" : "Aufgaben")")
            .font(.caption2)
            .foregroundColor(JournalTheme.accentIndigo)
        }
      }

      Spacer()

      Button {
        editingGoal = goal
        showGoalSheet = true
      } label: {
        Image(systemName: "pencil")
          .foregroundColor(JournalTheme.textSecondary)
          .padding(6)
      }
      .buttonStyle(.plain)

      Button {
        store.deleteGoal(goal.id)
      } label: {
        Image(systemName: "trash")
          .foregroundColor(JournalTheme.textMuted)
          .padding(6)
      }
      .buttonStyle(.plain)
    }
    .padding(14)
    .background(JournalTheme.surfaceCard)
    .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
    .overlay(
      RoundedRectangle(cornerRadius: 18, style: .continuous)
        .stroke(goal.isCompleted ? JournalTheme.successGreen.opacity(0.45) : JournalTheme.surfaceHairline, lineWidth: 1)
    )
    .onTapGesture {
      editingGoal = goal
      showGoalSheet = true
    }
  }

  private func emptyCard(
    icon: String,
    title: String,
    subtitle: String,
    actionTitle: String,
    action: @escaping () -> Void
  ) -> some View {
    VStack(spacing: 12) {
      ZStack {
        RoundedRectangle(cornerRadius: 14, style: .continuous)
          .fill(JournalTheme.flameSoftBg)
          .frame(width: 48, height: 48)
        Image(systemName: icon)
          .font(.system(size: 20, weight: .semibold))
          .foregroundColor(JournalTheme.flameOrange)
      }
      Text(title)
        .font(.headline)
        .foregroundColor(JournalTheme.textPrimary)
      Text(subtitle)
        .font(.subheadline)
        .foregroundColor(JournalTheme.textSecondary)
        .multilineTextAlignment(.center)
      Button(action: action) {
        Text(actionTitle)
          .font(.subheadline.weight(.semibold))
          .foregroundColor(JournalTheme.obsidianBg)
          .padding(.horizontal, 18)
          .padding(.vertical, 11)
          .background(JournalTheme.flameOrange)
          .clipShape(RoundedRectangle(cornerRadius: 13, style: .continuous))
      }
      .padding(.top, 4)
    }
    .padding(24)
    .frame(maxWidth: .infinity)
    .background(JournalTheme.surfaceCard)
    .clipShape(RoundedRectangle(cornerRadius: 22, style: .continuous))
    .overlay(
      RoundedRectangle(cornerRadius: 22, style: .continuous)
        .stroke(JournalTheme.surfaceHairline, lineWidth: 1)
    )
    .padding(.horizontal, 18)
    .padding(.top, 10)
  }
}

private struct TaskEditorSheet: View {
  let initialTask: RecurringTask?
  let goals: [Goal]
  let todayIso: String
  let onSave: (String, Set<Int>, String?, String?) -> Void

  @Environment(\.dismiss) private var dismiss
  @State private var title: String
  @State private var selectedDays: Set<Int>
  @State private var selectedGoalId: String?

  init(
    initialTask: RecurringTask?,
    goals: [Goal],
    todayIso: String,
    onSave: @escaping (String, Set<Int>, String?, String?) -> Void
  ) {
    self.initialTask = initialTask
    self.goals = goals
    self.todayIso = todayIso
    self.onSave = onSave
    _title = State(initialValue: initialTask?.title ?? "")
    _selectedDays = State(initialValue: initialTask?.repeatDays ?? Set([2, 4]))
    _selectedGoalId = State(initialValue: initialTask?.goalId)
  }

  var body: some View {
    NavigationStack {
      ZStack {
        JournalTheme.obsidianBg.ignoresSafeArea()
        ScrollView {
          VStack(alignment: .leading, spacing: 18) {
            VStack(alignment: .leading, spacing: 6) {
              Text("Aufgabe")
                .font(.caption.weight(.semibold))
                .foregroundColor(JournalTheme.textSecondary)
              TextField("z. B. 30 Minuten Sport", text: $title)
                .padding(14)
                .background(JournalTheme.surfaceCard)
                .foregroundColor(JournalTheme.textPrimary)
                .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                .overlay(
                  RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .stroke(JournalTheme.surfaceHairline, lineWidth: 1)
                )
            }

            VStack(alignment: .leading, spacing: 10) {
              Text("An welchen Tagen?")
                .font(.caption.weight(.semibold))
                .foregroundColor(JournalTheme.textSecondary)

              HStack(spacing: 6) {
                ForEach(JournalLogic.weekdayLabels, id: \.0) { dayVal, label in
                  let active = selectedDays.contains(dayVal)
                  Button {
                    if active { selectedDays.remove(dayVal) } else { selectedDays.insert(dayVal) }
                  } label: {
                    Text(label)
                      .font(.caption.weight(.bold))
                      .foregroundColor(active ? JournalTheme.obsidianBg : JournalTheme.textSecondary)
                      .frame(maxWidth: .infinity)
                      .padding(.vertical, 10)
                      .background(active ? JournalTheme.flameOrange : JournalTheme.surfaceCard)
                      .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
                      .overlay(
                        RoundedRectangle(cornerRadius: 10, style: .continuous)
                          .stroke(active ? JournalTheme.flameOrange : JournalTheme.surfaceHairline, lineWidth: 1)
                      )
                  }
                  .buttonStyle(.plain)
                }
              }

              HStack(spacing: 8) {
                presetChip("Jeden Tag", active: selectedDays.count == 7) {
                  selectedDays = Set(1...7)
                }
                presetChip("Mo–Fr", active: selectedDays == Set(1...5)) {
                  selectedDays = Set(1...5)
                }
                presetChip("Einmalig heute", active: selectedDays.isEmpty) {
                  selectedDays = []
                }
              }
            }

            if !goals.isEmpty {
              VStack(alignment: .leading, spacing: 8) {
                Text("Mit Ziel verknüpfen (optional)")
                  .font(.caption.weight(.semibold))
                  .foregroundColor(JournalTheme.textSecondary)

                ScrollView(.horizontal, showsIndicators: false) {
                  HStack(spacing: 8) {
                    presetChip("Keins", active: selectedGoalId == nil) {
                      selectedGoalId = nil
                    }
                    ForEach(goals) { goal in
                      presetChip(goal.title, active: selectedGoalId == goal.id) {
                        selectedGoalId = goal.id
                      }
                    }
                  }
                }
              }
            }
          }
          .padding(20)
        }
      }
      .navigationTitle(initialTask == nil ? "Neue Aufgabe" : "Aufgabe bearbeiten")
      .navigationBarTitleDisplayMode(.inline)
      .toolbar {
        ToolbarItem(placement: .cancellationAction) {
          Button("Abbrechen") { dismiss() }
            .foregroundColor(JournalTheme.textSecondary)
        }
        ToolbarItem(placement: .confirmationAction) {
          Button("Speichern") {
            onSave(title, selectedDays, selectedGoalId, selectedDays.isEmpty ? todayIso : nil)
            dismiss()
          }
          .disabled(title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
          .foregroundColor(JournalTheme.flameGold)
        }
      }
    }
    .preferredColorScheme(.dark)
  }

  private func presetChip(_ label: String, active: Bool, action: @escaping () -> Void) -> some View {
    Button(action: action) {
      Text(label)
        .font(.caption.weight(.medium))
        .foregroundColor(active ? JournalTheme.accentIndigo : JournalTheme.textSecondary)
        .padding(.horizontal, 12)
        .padding(.vertical, 7)
        .background(active ? JournalTheme.accentIndigoSoft : JournalTheme.surfaceCard)
        .clipShape(Capsule())
        .overlay(
          Capsule().stroke(active ? JournalTheme.accentIndigo : JournalTheme.surfaceHairline, lineWidth: 1)
        )
    }
    .buttonStyle(.plain)
  }
}

private struct GoalEditorSheet: View {
  let initialGoal: Goal?
  let today: Date
  let onSave: (String, String, String?, String?) -> Void

  @Environment(\.dismiss) private var dismiss
  @State private var title: String
  @State private var description: String
  @State private var hasDeadline: Bool
  @State private var deadlineDate: Date
  @State private var imageId: String?
  @State private var selectedPhotoItem: PhotosPickerItem? = nil

  init(
    initialGoal: Goal?,
    today: Date,
    onSave: @escaping (String, String, String?, String?) -> Void
  ) {
    self.initialGoal = initialGoal
    self.today = today
    self.onSave = onSave
    _title = State(initialValue: initialGoal?.title ?? "")
    _description = State(initialValue: initialGoal?.description ?? "")
    if let iso = initialGoal?.deadline, let parsed = JournalLogic.date(fromIso: iso) {
      _hasDeadline = State(initialValue: true)
      _deadlineDate = State(initialValue: parsed)
    } else {
      _hasDeadline = State(initialValue: false)
      _deadlineDate = State(initialValue: Calendar.current.date(byAdding: .day, value: 7, to: today) ?? today)
    }
    _imageId = State(initialValue: initialGoal?.imageId)
  }

  var body: some View {
    NavigationStack {
      ZStack {
        JournalTheme.obsidianBg.ignoresSafeArea()
        ScrollView {
          VStack(alignment: .leading, spacing: 16) {
            VStack(alignment: .leading, spacing: 6) {
              Text("Ziel")
                .font(.caption.weight(.semibold))
                .foregroundColor(JournalTheme.textSecondary)
              TextField("z. B. Fitter werden", text: $title)
                .padding(14)
                .background(JournalTheme.surfaceCard)
                .foregroundColor(JournalTheme.textPrimary)
                .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                .overlay(
                  RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .stroke(JournalTheme.surfaceHairline, lineWidth: 1)
                )
            }

            VStack(alignment: .leading, spacing: 6) {
              Text("Beschreibung (optional)")
                .font(.caption.weight(.semibold))
                .foregroundColor(JournalTheme.textSecondary)
              TextField("Warum ist dir das wichtig?", text: $description, axis: .vertical)
                .lineLimit(2...4)
                .padding(14)
                .background(JournalTheme.surfaceCard)
                .foregroundColor(JournalTheme.textPrimary)
                .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                .overlay(
                  RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .stroke(JournalTheme.surfaceHairline, lineWidth: 1)
                )
            }

            // Deadline toggle & DatePicker
            VStack(alignment: .leading, spacing: 10) {
              Toggle(isOn: $hasDeadline) {
                Text("Deadline setzen")
                  .font(.subheadline.weight(.medium))
                  .foregroundColor(JournalTheme.textPrimary)
              }
              .tint(JournalTheme.flameOrange)

              if hasDeadline {
                DatePicker(
                  "Bis wann?",
                  selection: $deadlineDate,
                  displayedComponents: .date
                )
                .datePickerStyle(.graphical)
                .tint(JournalTheme.flameOrange)
                .environment(\.locale, JournalLogic.germanLocale)
                .padding(10)
                .background(JournalTheme.surfaceCard)
                .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
              }
            }

            // Optional Goal Photo
            VStack(alignment: .leading, spacing: 8) {
              Text("Bild (optional)")
                .font(.caption.weight(.semibold))
                .foregroundColor(JournalTheme.textSecondary)

              HStack(spacing: 12) {
                PhotosPicker(selection: $selectedPhotoItem, matching: .images) {
                  HStack(spacing: 10) {
                    if let imageId {
                      EncryptedPhotoThumbnail(imageId: imageId, size: 42, cornerRadius: 9) {}
                        .allowsHitTesting(false)
                    } else {
                      Image(systemName: "photo.badge.plus")
                        .foregroundColor(JournalTheme.textMuted)
                    }
                    Text(imageId != nil ? "Bild ändern" : "Bild auswählen...")
                      .font(.subheadline)
                      .foregroundColor(imageId != nil ? JournalTheme.textPrimary : JournalTheme.textMuted)
                    Spacer()
                  }
                  .padding(.horizontal, 14)
                  .padding(.vertical, 10)
                  .background(JournalTheme.surfaceCard)
                  .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                  .overlay(
                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                      .stroke(imageId != nil ? JournalTheme.flameBorder : JournalTheme.surfaceHairline, lineWidth: 1)
                  )
                }
                .buttonStyle(.plain)

                if imageId != nil {
                  Button {
                    imageId = nil
                  } label: {
                    Image(systemName: "xmark.circle.fill")
                      .font(.system(size: 22))
                      .foregroundColor(JournalTheme.textSecondary)
                  }
                  .buttonStyle(.plain)
                }
              }
            }
          }
          .padding(20)
        }
      }
      .navigationTitle(initialGoal == nil ? "Neues Ziel" : "Ziel bearbeiten")
      .navigationBarTitleDisplayMode(.inline)
      .toolbar {
        ToolbarItem(placement: .cancellationAction) {
          Button("Abbrechen") { dismiss() }
            .foregroundColor(JournalTheme.textSecondary)
        }
        ToolbarItem(placement: .confirmationAction) {
          Button("Speichern") {
            let deadlineIso = hasDeadline ? JournalLogic.isoString(from: deadlineDate) : nil
            onSave(title, description, deadlineIso, imageId)
            dismiss()
          }
          .disabled(title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
          .foregroundColor(JournalTheme.flameGold)
        }
      }
    }
    .preferredColorScheme(.dark)
    .onChange(of: selectedPhotoItem) { newItem in
      guard let newItem else { return }
      Task {
        if let raw = try? await newItem.loadTransferable(type: Data.self),
           let savedId = await EncryptedImageStore.shared.saveEncryptedImage(data: raw) {
          imageId = savedId
        }
        selectedPhotoItem = nil
      }
    }
  }
}
