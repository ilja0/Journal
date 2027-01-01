package com.iljas.journal.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.iljas.journal.BuildConfig
import com.iljas.journal.data.AppSettings
import com.iljas.journal.data.DayOverviewItem
import com.iljas.journal.data.EncryptedImageStore
import com.iljas.journal.data.Goal
import com.iljas.journal.data.JournalEntry
import com.iljas.journal.data.JournalLogic
import com.iljas.journal.data.JournalRepository
import com.iljas.journal.data.RecurringTask
import com.iljas.journal.data.StreakInfo
import com.iljas.journal.reminder.ReminderScheduler
import com.iljas.journal.update.AppUpdateInfo
import com.iljas.journal.update.UpdateChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class AppScreen {
  DAILY,
  GOALS,
  SETTINGS,
}

sealed interface UpdateCheckStatus {
  data object Idle : UpdateCheckStatus
  data object Checking : UpdateCheckStatus
  data class Available(val info: AppUpdateInfo) : UpdateCheckStatus
  data object UpToDate : UpdateCheckStatus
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
  val settings: AppSettings = AppSettings(),
  val availableUpdate: AppUpdateInfo? = null,
  val updateDismissed: Boolean = false,
  val updateCheckStatus: UpdateCheckStatus = UpdateCheckStatus.Idle,
)

class JournalViewModel(application: Application) : AndroidViewModel(application) {

  private val appContext = application.applicationContext
  private val repository = JournalRepository(appContext)
  private val imageStore = EncryptedImageStore(appContext)

  private val _today = MutableStateFlow(LocalDate.now())
  private val _selectedDate = MutableStateFlow(LocalDate.now())
  private val _activeScreen = MutableStateFlow(AppScreen.DAILY)
  private val _availableUpdate = MutableStateFlow<AppUpdateInfo?>(null)
  private val _updateDismissed = MutableStateFlow(false)
  private val _updateCheckStatus = MutableStateFlow<UpdateCheckStatus>(UpdateCheckStatus.Idle)

  val uiState: StateFlow<JournalUiState> = combine(
    repository.data,
    _today,
    _selectedDate,
    _activeScreen,
    combine(_availableUpdate, _updateDismissed, _updateCheckStatus) { upd, dismissed, status ->
      Triple(upd, dismissed, status)
    },
  ) { data, today, selectedDate, activeScreen, updateTriple ->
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
      settings = data.settings,
      availableUpdate = updateTriple.first,
      updateDismissed = updateTriple.second,
      updateCheckStatus = updateTriple.third,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = JournalUiState(),
  )

  init {
    checkForUpdatesSilently()
  }

  fun checkForUpdatesSilently() {
    viewModelScope.launch {
      val info = UpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
      if (info != null) {
        _availableUpdate.value = info
        _updateCheckStatus.value = UpdateCheckStatus.Available(info)
      }
    }
  }

  fun checkForUpdatesManually() {
    viewModelScope.launch {
      _updateCheckStatus.value = UpdateCheckStatus.Checking
      val info = UpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
      if (info != null) {
        _availableUpdate.value = info
        _updateDismissed.value = false
        _updateCheckStatus.value = UpdateCheckStatus.Available(info)
      } else {
        _updateCheckStatus.value = UpdateCheckStatus.UpToDate
      }
    }
  }

  fun dismissUpdateDialog() {
    _updateDismissed.value = true
  }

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

  fun openSettingsScreen() {
    _activeScreen.value = AppScreen.SETTINGS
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

  fun addEntryPhoto(uri: Uri) {
    val targetDate = _selectedDate.value
    viewModelScope.launch {
      val imageId = imageStore.saveEncryptedImage(uri) ?: return@launch
      repository.addEntryImage(targetDate, imageId)
    }
  }

  fun removeEntryPhoto(imageId: String) {
    repository.removeEntryImage(_selectedDate.value, imageId)
    imageStore.deleteImage(imageId)
  }

  suspend fun saveEncryptedPhoto(uri: Uri): String? = imageStore.saveEncryptedImage(uri)

  suspend fun loadDecryptedPhoto(imageId: String): Bitmap? = imageStore.loadDecryptedBitmap(imageId)

  fun deleteOrphanPhoto(imageId: String) {
    imageStore.deleteImage(imageId)
  }

  fun toggleTask(taskId: String) {
    repository.toggleTaskCompleted(_selectedDate.value, taskId)
  }

  fun addGoal(title: String, description: String, deadline: String? = null, imageId: String? = null) {
    repository.addGoal(title, description, deadline, imageId)
  }

  fun updateGoal(
    goalId: String,
    title: String,
    description: String,
    deadline: String? = null,
    imageId: String? = null,
  ) {
    val oldImageId = uiState.value.goals.firstOrNull { it.id == goalId }?.imageId
    repository.updateGoal(goalId, title, description, deadline, imageId)
    if (oldImageId != null && oldImageId != imageId) {
      imageStore.deleteImage(oldImageId)
    }
  }

  fun toggleGoalCompleted(goalId: String) {
    repository.toggleGoalCompleted(goalId)
  }

  fun deleteGoal(goalId: String) {
    val oldImageId = uiState.value.goals.firstOrNull { it.id == goalId }?.imageId
    repository.deleteGoal(goalId)
    if (oldImageId != null) {
      imageStore.deleteImage(oldImageId)
    }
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

  fun setBiometricLockEnabled(enabled: Boolean) {
    repository.updateSettings { it.copy(biometricLockEnabled = enabled) }
  }

  fun setReminderEnabled(enabled: Boolean) {
    val current = repository.data.value.settings
    repository.updateSettings { it.copy(reminderEnabled = enabled) }
    ReminderScheduler.saveAndApply(appContext, enabled, current.reminderHour, current.reminderMinute)
  }

  fun setReminderTime(hour: Int, minute: Int) {
    val current = repository.data.value.settings
    repository.updateSettings { it.copy(reminderHour = hour, reminderMinute = minute) }
    if (current.reminderEnabled) {
      ReminderScheduler.saveAndApply(appContext, true, hour, minute)
    } else {
      ReminderScheduler.saveAndApply(appContext, false, hour, minute)
    }
  }
}
