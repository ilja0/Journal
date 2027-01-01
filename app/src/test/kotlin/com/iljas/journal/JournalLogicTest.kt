package com.iljas.journal

import com.iljas.journal.data.JournalData
import com.iljas.journal.data.JournalEntry
import com.iljas.journal.data.JournalLogic
import com.iljas.journal.data.RecurringTask
import com.iljas.journal.update.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class JournalLogicTest {

  @Test
  fun dayNumberIncrementsPerCalendarDay() {
    val start = LocalDate.of(2027, 1, 1)
    assertEquals(1, JournalLogic.dayNumberFor(LocalDate.of(2027, 1, 1), start))
    assertEquals(2, JournalLogic.dayNumberFor(LocalDate.of(2027, 1, 2), start))
    assertEquals(10, JournalLogic.dayNumberFor(LocalDate.of(2027, 1, 10), start))
  }

  @Test
  fun streakCountsConsecutiveDaysAndKeepsPendingFlameAlive() {
    val day1 = LocalDate.of(2027, 1, 1)
    val day2 = LocalDate.of(2027, 1, 2)
    val day3 = LocalDate.of(2027, 1, 3)

    val entries = mapOf(
      day1.toString() to JournalEntry(date = day1.toString(), content = "Erster Tag", moodLevel = 4),
      day2.toString() to JournalEntry(date = day2.toString(), content = "Zweiter Tag", moodLevel = 5),
    )

    // On day 3 before writing, streak from day1..day2 is still alive (2) but not active today yet
    val pending = JournalLogic.calculateStreak(entries, today = day3)
    assertEquals(2, pending.currentStreak)
    assertFalse(pending.isActiveToday)
    assertEquals(2, pending.longestStreak)

    // After writing on day 3, streak becomes 3 and active today
    val updated = entries + (day3.toString() to JournalEntry(date = day3.toString(), content = "Dritter Tag", moodLevel = 5))
    val active = JournalLogic.calculateStreak(updated, today = day3)
    assertEquals(3, active.currentStreak)
    assertTrue(active.isActiveToday)
    assertEquals(3, active.longestStreak)
  }

  @Test
  fun recurringTaskAppearsOnlyOnMatchingWeekdays() {
    val sportTask = RecurringTask(
      id = "sport",
      title = "30 Minuten Sport",
      repeatDays = setOf(DayOfWeek.TUESDAY.value, DayOfWeek.THURSDAY.value),
    )

    val tuesday = LocalDate.of(2027, 1, 5) // Tuesday
    val wednesday = LocalDate.of(2027, 1, 6) // Wednesday
    val thursday = LocalDate.of(2027, 1, 7) // Thursday

    assertEquals(listOf(sportTask), JournalLogic.tasksForDate(listOf(sportTask), tuesday))
    assertEquals(emptyList<RecurringTask>(), JournalLogic.tasksForDate(listOf(sportTask), wednesday))
    assertEquals(listOf(sportTask), JournalLogic.tasksForDate(listOf(sportTask), thursday))
  }

  @Test
  fun overviewIncludesTodayAndRecordedDaysWithMoodLevels() {
    val day1 = LocalDate.of(2027, 1, 1)
    val day2 = LocalDate.of(2027, 1, 2)
    val data = JournalData(
      startDate = day1.toString(),
      entries = mapOf(
        day1.toString() to JournalEntry(date = day1.toString(), content = "Super Start", moodLevel = 5),
      ),
    )

    val overview = JournalLogic.buildDayOverviewList(data, today = day2)
    assertEquals(2, overview.size)
    assertEquals(day2, overview[0].date)
    assertEquals(2, overview[0].dayNumber)
    assertTrue(overview[0].isToday)
    assertEquals(day1, overview[1].date)
    assertEquals(1, overview[1].dayNumber)
    assertEquals(5, overview[1].moodLevel)
  }

  @Test
  fun goalDeadlineFormatsFutureTodayAndOverdueCorrectly() {
    val today = LocalDate.of(2027, 1, 10)

    val future = JournalLogic.formatGoalDeadline("2027-01-15", today, isCompleted = false)!!
    assertTrue(future.label.startsWith("Noch 5 Tage"))
    assertFalse(future.isOverdue)
    assertFalse(future.isDueToday)

    val dueToday = JournalLogic.formatGoalDeadline("2027-01-10", today, isCompleted = false)!!
    assertTrue(dueToday.label.startsWith("Heute fällig"))
    assertTrue(dueToday.isDueToday)

    val overdue = JournalLogic.formatGoalDeadline("2027-01-08", today, isCompleted = false)!!
    assertTrue(overdue.label.startsWith("Überfällig"))
    assertTrue(overdue.isOverdue)
  }

  @Test
  fun updateVersionComparisonWorksCorrectly() {
    assertTrue(UpdateChecker.isNewerVersion("v1.2.0", "1.1.0"))
    assertTrue(UpdateChecker.isNewerVersion("v2.0.0", "1.9.9"))
    assertTrue(UpdateChecker.isNewerVersion("1.1.1", "1.1.0"))
    assertFalse(UpdateChecker.isNewerVersion("v1.1.0", "1.1.0"))
    assertFalse(UpdateChecker.isNewerVersion("v1.0.9", "1.1.0"))
  }

  @Test
  fun photoOnlyEntryCountsAsJournalDone() {
    val entry = JournalEntry(date = "2027-01-10", content = "", imageIds = listOf("img-1"))
    assertTrue(entry.isJournalDone)
  }
}
