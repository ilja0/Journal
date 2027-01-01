package com.iljas.journal.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate
import java.util.UUID

class JournalRepository(context: Context) {

  private val json = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  private val storageFile = File(context.filesDir, "journal_data.json")
  private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val fileLock = Any()

  private val _data = MutableStateFlow(loadInitialData())
  val data: StateFlow<JournalData> = _data.asStateFlow()

  private fun loadInitialData(): JournalData {
    val todayIso = LocalDate.now().toString()
    val loaded = synchronized(fileLock) {
      if (storageFile.exists()) {
        runCatching {
          json.decodeFromString<JournalData>(storageFile.readText(Charsets.UTF_8))
        }.getOrNull()
      } else {
        null
      }
    }
    if (loaded != null) {
      if (loaded.startDate == null) {
        val patched = loaded.copy(startDate = todayIso)
        persistAsync(patched)
        return patched
      }
      return loaded
    }
    val fresh = JournalData(startDate = todayIso)
    persistAsync(fresh)
    return fresh
  }

  private fun mutate(transform: (JournalData) -> JournalData) {
    var updatedSnapshot: JournalData? = null
    _data.update { current ->
      val next = transform(current)
      updatedSnapshot = next
      next
    }
    updatedSnapshot?.let { persistAsync(it) }
  }

  private fun persistAsync(snapshot: JournalData) {
    ioScope.launch {
      synchronized(fileLock) {
        runCatching {
          val encoded = json.encodeToString(snapshot)
          val tmpFile = File(storageFile.parentFile, "${storageFile.name}.tmp")
          tmpFile.writeText(encoded, Charsets.UTF_8)
          if (!tmpFile.renameTo(storageFile)) {
            storageFile.writeText(encoded, Charsets.UTF_8)
            tmpFile.delete()
          }
        }
      }
    }
  }

  fun updateEntryContent(date: LocalDate, content: String) {
    val key = date.toString()
    val now = System.currentTimeMillis()
    mutate { current ->
      val existing = current.entries[key] ?: JournalEntry(date = key)
      val updatedEntry = existing.copy(content = content, updatedAt = now)
      val ensuredStart = current.startDate ?: key
      current.copy(
        startDate = ensuredStart,
        entries = current.entries + (key to updatedEntry),
      )
    }
  }

  fun updateMoodLevel(date: LocalDate, moodLevel: Int?) {
    val key = date.toString()
    val now = System.currentTimeMillis()
    mutate { current ->
      val existing = current.entries[key] ?: JournalEntry(date = key)
      val updatedEntry = existing.copy(moodLevel = moodLevel, updatedAt = now)
      val ensuredStart = current.startDate ?: key
      current.copy(
        startDate = ensuredStart,
        entries = current.entries + (key to updatedEntry),
      )
    }
  }

  fun toggleTaskCompleted(date: LocalDate, taskId: String) {
    val key = date.toString()
    val now = System.currentTimeMillis()
    mutate { current ->
      val existing = current.entries[key] ?: JournalEntry(date = key)
      val updatedIds = if (taskId in existing.completedTaskIds) {
        existing.completedTaskIds - taskId
      } else {
        existing.completedTaskIds + taskId
      }
      val updatedEntry = existing.copy(completedTaskIds = updatedIds, updatedAt = now)
      val ensuredStart = current.startDate ?: key
      current.copy(
        startDate = ensuredStart,
        entries = current.entries + (key to updatedEntry),
      )
    }
  }

  fun addGoal(title: String, description: String, deadline: String? = null) {
    val trimmedTitle = title.trim()
    if (trimmedTitle.isEmpty()) return
    val newGoal = Goal(
      id = UUID.randomUUID().toString(),
      title = trimmedTitle,
      description = description.trim(),
      deadline = deadline?.takeIf { it.isNotBlank() },
      isCompleted = false,
      createdAt = System.currentTimeMillis(),
    )
    mutate { current ->
      current.copy(goals = listOf(newGoal) + current.goals)
    }
  }

  fun updateGoal(goalId: String, title: String, description: String, deadline: String? = null) {
    val trimmedTitle = title.trim()
    if (trimmedTitle.isEmpty()) return
    mutate { current ->
      current.copy(
        goals = current.goals.map { goal ->
          if (goal.id == goalId) {
            goal.copy(
              title = trimmedTitle,
              description = description.trim(),
              deadline = deadline?.takeIf { it.isNotBlank() },
            )
          } else {
            goal
          }
        }
      )
    }
  }

  fun toggleGoalCompleted(goalId: String) {
    mutate { current ->
      current.copy(
        goals = current.goals.map { goal ->
          if (goal.id == goalId) goal.copy(isCompleted = !goal.isCompleted) else goal
        }
      )
    }
  }

  fun deleteGoal(goalId: String) {
    mutate { current ->
      current.copy(
        goals = current.goals.filterNot { it.id == goalId },
        tasks = current.tasks.map { task ->
          if (task.goalId == goalId) task.copy(goalId = null) else task
        },
      )
    }
  }

  fun addTask(
    title: String,
    repeatDays: Set<Int>,
    goalId: String?,
    specificDate: String? = null,
  ) {
    val trimmedTitle = title.trim()
    if (trimmedTitle.isEmpty()) return
    val newTask = RecurringTask(
      id = UUID.randomUUID().toString(),
      title = trimmedTitle,
      goalId = goalId,
      repeatDays = repeatDays,
      specificDate = if (repeatDays.isEmpty()) (specificDate ?: LocalDate.now().toString()) else null,
      createdAt = System.currentTimeMillis(),
    )
    mutate { current ->
      current.copy(tasks = listOf(newTask) + current.tasks)
    }
  }

  fun updateTask(
    taskId: String,
    title: String,
    repeatDays: Set<Int>,
    goalId: String?,
    specificDate: String? = null,
  ) {
    val trimmedTitle = title.trim()
    if (trimmedTitle.isEmpty()) return
    mutate { current ->
      current.copy(
        tasks = current.tasks.map { task ->
          if (task.id == taskId) {
            task.copy(
              title = trimmedTitle,
              repeatDays = repeatDays,
              goalId = goalId,
              specificDate = if (repeatDays.isEmpty()) (specificDate ?: task.specificDate ?: LocalDate.now().toString()) else null,
            )
          } else {
            task
          }
        }
      )
    }
  }

  fun deleteTask(taskId: String) {
    mutate { current ->
      current.copy(tasks = current.tasks.filterNot { it.id == taskId })
    }
  }
}
