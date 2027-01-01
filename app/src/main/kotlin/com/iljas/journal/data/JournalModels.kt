package com.iljas.journal.data

import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
data class AppSettings(
  val biometricLockEnabled: Boolean = false,
  val reminderEnabled: Boolean = false,
  val reminderHour: Int = 20,
  val reminderMinute: Int = 0,
)

@Serializable
data class JournalData(
  val startDate: String? = null,
  val entries: Map<String, JournalEntry> = emptyMap(),
  val goals: List<Goal> = emptyList(),
  val tasks: List<RecurringTask> = emptyList(),
  val settings: AppSettings = AppSettings(),
)

@Serializable
data class JournalEntry(
  val date: String,
  val content: String = "",
  val moodLevel: Int? = null,
  val completedTaskIds: Set<String> = emptySet(),
  val imageIds: List<String> = emptyList(),
  val updatedAt: Long = 0L,
) {
  /**
   * Counts as a completed journal day for the streak as soon as
   * the user writes text, adds a photo, or rates their day (1–5).
   */
  val isJournalDone: Boolean
    get() = content.isNotBlank() || moodLevel != null || imageIds.isNotEmpty()
}

@Serializable
data class Goal(
  val id: String,
  val title: String,
  val description: String = "",
  /** Optional ISO YYYY-MM-DD deadline */
  val deadline: String? = null,
  val imageId: String? = null,
  val isCompleted: Boolean = false,
  val createdAt: Long = 0L,
)

@Serializable
data class RecurringTask(
  val id: String,
  val title: String,
  val goalId: String? = null,
  /** ISO DayOfWeek values: 1 = Montag .. 7 = Sonntag */
  val repeatDays: Set<Int> = emptySet(),
  /** Optional ISO YYYY-MM-DD for a one-off task */
  val specificDate: String? = null,
  val createdAt: Long = 0L,
)

data class StreakInfo(
  val currentStreak: Int,
  val longestStreak: Int,
  val isActiveToday: Boolean,
  val totalJournalDays: Int,
  val averageMood: Double?,
)

data class DayOverviewItem(
  val date: LocalDate,
  val dayNumber: Int,
  val isToday: Boolean,
  val moodLevel: Int?,
  val previewText: String,
  val completedTasksCount: Int,
  val totalTasksCount: Int,
  val isJournalDone: Boolean,
  val imageCount: Int = 0,
)
