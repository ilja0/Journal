package com.iljas.journal.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

object JournalLogic {

  private val fullGermanDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEEE, d. MMMM yyyy", Locale.GERMAN)

  private val shortGermanDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d. MMM", Locale.GERMAN)

  private val mediumGermanDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d. MMM yyyy", Locale.GERMAN)

  private val shortWeekdayFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE", Locale.GERMAN)

  val weekdayLabels: List<Pair<Int, String>> = listOf(
    DayOfWeek.MONDAY.value to "Mo",
    DayOfWeek.TUESDAY.value to "Di",
    DayOfWeek.WEDNESDAY.value to "Mi",
    DayOfWeek.THURSDAY.value to "Do",
    DayOfWeek.FRIDAY.value to "Fr",
    DayOfWeek.SATURDAY.value to "Sa",
    DayOfWeek.SUNDAY.value to "So",
  )

  fun formatFullGermanDate(date: LocalDate): String =
    date.format(fullGermanDateFormatter)

  fun formatShortGermanDate(date: LocalDate): String =
    date.format(shortGermanDateFormatter)

  fun formatMediumGermanDate(date: LocalDate): String =
    date.format(mediumGermanDateFormatter)

  data class DeadlineDisplay(
    val label: String,
    val isOverdue: Boolean,
    val isDueToday: Boolean,
  )

  fun formatGoalDeadline(
    deadlineIso: String?,
    today: LocalDate,
    isCompleted: Boolean,
  ): DeadlineDisplay? {
    if (deadlineIso.isNullOrBlank()) return null
    val deadlineDate = runCatching { LocalDate.parse(deadlineIso) }.getOrNull() ?: return null
    val dateText = formatMediumGermanDate(deadlineDate)
    if (isCompleted) {
      return DeadlineDisplay(
        label = "Bis $dateText",
        isOverdue = false,
        isDueToday = false,
      )
    }
    val daysLeft = ChronoUnit.DAYS.between(today, deadlineDate)
    return when {
      daysLeft < 0 -> DeadlineDisplay(
        label = "Überfällig · $dateText",
        isOverdue = true,
        isDueToday = false,
      )
      daysLeft == 0L -> DeadlineDisplay(
        label = "Heute fällig · $dateText",
        isOverdue = false,
        isDueToday = true,
      )
      daysLeft == 1L -> DeadlineDisplay(
        label = "Morgen · $dateText",
        isOverdue = false,
        isDueToday = false,
      )
      else -> DeadlineDisplay(
        label = "Noch $daysLeft Tage · $dateText",
        isOverdue = false,
        isDueToday = false,
      )
    }
  }

  fun formatShortWeekday(date: LocalDate): String =
    date.format(shortWeekdayFormatter).replace(".", "")

  fun formatRepeatDays(task: RecurringTask): String {
    if (task.repeatDays.size == 7) return "Jeden Tag"
    if (task.repeatDays == setOf(1, 2, 3, 4, 5)) return "Mo – Fr"
    if (task.repeatDays == setOf(6, 7)) return "Wochenende"
    if (task.repeatDays.isNotEmpty()) {
      return weekdayLabels
        .filter { (day, _) -> day in task.repeatDays }
        .joinToString(", ") { it.second }
    }
    return task.specificDate?.let {
      runCatching { "Am ${formatShortGermanDate(LocalDate.parse(it))}" }.getOrDefault("Einmalig")
    } ?: "Einmalig"
  }

  /**
   * Computes "Tag X" relative to [startDate].
   * Day 1 is [startDate]; the next day is Tag 2, etc.
   */
  fun dayNumberFor(date: LocalDate, startDate: LocalDate): Int {
    val diff = ChronoUnit.DAYS.between(startDate, date).toInt()
    return (diff + 1).coerceAtLeast(1)
  }

  /**
   * Resolves the effective Day 1 start date from stored data.
   */
  fun resolveStartDate(data: JournalData, today: LocalDate): LocalDate {
    val parsedStart = data.startDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val earliestEntry = data.entries.keys
      .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
      .minOrNull()
    return listOfNotNull(parsedStart, earliestEntry, today).min()
  }

  /**
   * Returns all tasks scheduled for [date] (matching weekday or specific date).
   */
  fun tasksForDate(tasks: List<RecurringTask>, date: LocalDate): List<RecurringTask> {
    val dayOfWeek = date.dayOfWeek.value
    val isoDate = date.toString()
    return tasks.filter { task ->
      dayOfWeek in task.repeatDays || task.specificDate == isoDate
    }
  }

  /**
   * Calculates Snapchat-style flame streak:
   * - If today is done: counts backwards from today while consecutive days are done.
   * - If today is not done yet, but yesterday was done: keeps yesterday's streak alive
   *   with [StreakInfo.isActiveToday] = false so the user can extend it today.
   * - Otherwise streak is 0.
   */
  fun calculateStreak(entries: Map<String, JournalEntry>, today: LocalDate): StreakInfo {
    val completedDates = entries.values
      .filter { it.isJournalDone }
      .mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
      .toSet()

    val isActiveToday = today in completedDates
    val currentStreak = when {
      isActiveToday -> countConsecutiveBackwards(completedDates, today)
      today.minusDays(1) in completedDates -> countConsecutiveBackwards(completedDates, today.minusDays(1))
      else -> 0
    }

    val longestStreak = computeLongestStreak(completedDates)

    val moods = entries.values.mapNotNull { it.moodLevel }
    val averageMood = if (moods.isNotEmpty()) moods.average() else null

    return StreakInfo(
      currentStreak = currentStreak,
      longestStreak = longestStreak,
      isActiveToday = isActiveToday,
      totalJournalDays = completedDates.size,
      averageMood = averageMood,
    )
  }

  private fun countConsecutiveBackwards(dates: Set<LocalDate>, start: LocalDate): Int {
    var count = 0
    var cursor = start
    while (cursor in dates) {
      count++
      cursor = cursor.minusDays(1)
    }
    return count
  }

  private fun computeLongestStreak(dates: Set<LocalDate>): Int {
    if (dates.isEmpty()) return 0
    val sorted = dates.sorted()
    var longest = 1
    var run = 1
    for (i in 1 until sorted.size) {
      if (ChronoUnit.DAYS.between(sorted[i - 1], sorted[i]) == 1L) {
        run++
        if (run > longest) longest = run
      } else {
        run = 1
      }
    }
    return longest
  }

  /**
   * Builds the overview list of all days for the left menu drawer (newest first).
   * Always includes [today] plus every recorded day.
   */
  fun buildDayOverviewList(data: JournalData, today: LocalDate): List<DayOverviewItem> {
    val startDate = resolveStartDate(data, today)
    val allDates = buildSet {
      add(today)
      data.entries.keys.forEach { key ->
        runCatching { LocalDate.parse(key) }.getOrNull()?.let { add(it) }
      }
    }.sortedDescending()

    return allDates.map { date ->
      val key = date.toString()
      val entry = data.entries[key]
      val scheduledTasks = tasksForDate(data.tasks, date)
      val completedCount = scheduledTasks.count { task ->
        entry?.completedTaskIds?.contains(task.id) == true
      }
      val preview = entry?.content
        ?.trim()
        ?.replace(Regex("\\s+"), " ")
        ?.take(72)
        .orEmpty()

      DayOverviewItem(
        date = date,
        dayNumber = dayNumberFor(date, startDate),
        isToday = date == today,
        moodLevel = entry?.moodLevel,
        previewText = preview,
        completedTasksCount = completedCount,
        totalTasksCount = scheduledTasks.size,
        isJournalDone = entry?.isJournalDone == true,
        imageCount = entry?.imageIds?.size ?: 0,
      )
    }
  }

  fun moodLabel(level: Int): String = when (level) {
    1 -> "Schwierig"
    2 -> "Naja"
    3 -> "Okay"
    4 -> "Gut"
    5 -> "Stark"
    else -> ""
  }
}
