package com.iljas.journal.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.iljas.journal.data.DayOverviewItem
import com.iljas.journal.data.Goal
import com.iljas.journal.data.JournalEntry
import com.iljas.journal.data.JournalLogic
import com.iljas.journal.data.JournalRepository
import com.iljas.journal.data.RecurringTask
import com.iljas.journal.data.StreakInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

enum class AppScreen {
  DAILY,
  GOALS,
}

data class JournalUiState(
  val today: LocalDate = LocalDate.now(),
  val selectedDate: LocalDate = LocalDate.now(),
  val activeScreen: AppScreen = AppScreen.DAILY,
  val dayNumber: Int = 1,
  val isSelectedToday: Boolean = true,
  val entry: JournalEntry = JournalEntry(date = LocalDate.now().toString()),
  val scheduledTasks: List<RecurringTask> = emptyList(),
  val allTasks: List<RecurringTask> = emptyList(),
  val goals: List<Goal> = emptyList(),
  val overviewDays: List<DayOverviewItem> = emptyList(),
  val streak: StreakInfo = StreakInfo(
    currentStreak = 0,
    longestStreak = 0,
    isActiveToday = false,
    totalJournalDays = 0,
    averageMood = null,
  ),
)

class JournalViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = JournalRepository(application.applicationContext)

  private val _today = MutableStateFlow(LocalDate.now())
  private val _selectedDate = MutableStateFlow(LocalDate.now())
  private val _activeScreen = MutableStateFlow(AppScreen.DAILY)

  val uiState: StateFlow<JournalUiState> = combine(
    repository.data,
    _today,
    _selectedDate,
    _activeScreen,
  ) { data, today, selectedDate, activeScreen ->
    val startDate = JournalLogic.resolveStartDate(data, today)
    val dayNumber = JournalLogic.dayNumberFor(selectedDate, startDate)
    val entry = data.entries[selectedDate.toString()] ?: JournalEntry(date = selectedDate.toString())
    val scheduledTasks = JournalLogic.tasksForDate(data.tasks, selectedDate)
    val overviewDays = JournalLogic.buildDayOverviewList(data, today)
    val streak = JournalLogic.calculateStreak(data.entries, today)

    JournalUiState(
      today = today,
      selectedDate = selectedDate,
      activeScreen = activeScreen,
      dayNumber = dayNumber,
      isSelectedToday = selectedDate == today,
      entry = entry,
      scheduledTasks = scheduledTasks,
      allTasks = data.tasks,
      goals = data.goals,
      overviewDays = overviewDays,
      streak = streak,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = JournalUiState(),
  )

  fun refreshTodayIfNeeded() {
    val now = LocalDate.now()
    val previousToday = _today.value
    if (now != previousToday) {
      _today.value = now
      if (_selectedDate.value == previousToday) {
        _selectedDate.value = now
      }
    }
  }

  fun selectDate(date: LocalDate) {
    _selectedDate.value = date
    _activeScreen.value = AppScreen.DAILY
  }

  fun jumpToToday() {
    val now = LocalDate.now()
    _today.value = now
    _selectedDate.value = now
    _activeScreen.value = AppScreen.DAILY
  }

  fun openGoalsScreen() {
    _activeScreen.value = AppScreen.GOALS
  }

  fun openDailyScreen() {
    _activeScreen.value = AppScreen.DAILY
  }

  fun updateContent(text: String) {
    repository.updateEntryContent(_selectedDate.value, text)
  }

  fun selectMood(level: Int) {
    val currentMood = uiState.value.entry.moodLevel
    val nextMood = if (currentMood == level) null else level
    repository.updateMoodLevel(_selectedDate.value, nextMood)
  }

  fun toggleTask(taskId: String) {
    repository.toggleTaskCompleted(_selectedDate.value, taskId)
  }

  fun addGoal(title: String, description: String, deadline: String? = null) {
    repository.addGoal(title, description, deadline)
  }

  fun updateGoal(goalId: String, title: String, description: String, deadline: String? = null) {
    repository.updateGoal(goalId, title, description, deadline)
  }

  fun toggleGoalCompleted(goalId: String) {
    repository.toggleGoalCompleted(goalId)
  }

  fun deleteGoal(goalId: String) {
    repository.deleteGoal(goalId)
  }

  fun addTask(title: String, repeatDays: Set<Int>, goalId: String?, specificDate: String? = null) {
    repository.addTask(title, repeatDays, goalId, specificDate)
  }

  fun updateTask(taskId: String, title: String, repeatDays: Set<Int>, goalId: String?, specificDate: String? = null) {
    repository.updateTask(taskId, title, repeatDays, goalId, specificDate)
  }

  fun deleteTask(taskId: String) {
    repository.deleteTask(taskId)
  }
}
