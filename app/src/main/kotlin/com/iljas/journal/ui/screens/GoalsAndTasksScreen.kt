package com.iljas.journal.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.iljas.journal.data.Goal
import com.iljas.journal.data.JournalLogic
import com.iljas.journal.data.RecurringTask
import com.iljas.journal.ui.JournalUiState
import com.iljas.journal.ui.components.EncryptedPhotoThumbnail
import com.iljas.journal.ui.components.FullScreenPhotoDialog
import com.iljas.journal.ui.theme.AccentIndigo
import com.iljas.journal.ui.theme.AccentIndigoSoft
import com.iljas.journal.ui.theme.DangerRed
import com.iljas.journal.ui.theme.FlameBorder
import com.iljas.journal.ui.theme.FlameGold
import com.iljas.journal.ui.theme.FlameOrange
import com.iljas.journal.ui.theme.FlameSoftBg
import com.iljas.journal.ui.theme.ObsidianBg
import com.iljas.journal.ui.theme.SuccessGreen
import com.iljas.journal.ui.theme.SuccessGreenSoft
import com.iljas.journal.ui.theme.SurfaceCard
import com.iljas.journal.ui.theme.SurfaceElevated
import com.iljas.journal.ui.theme.SurfaceHairline
import com.iljas.journal.ui.theme.TextMuted
import com.iljas.journal.ui.theme.TextPrimary
import com.iljas.journal.ui.theme.TextSecondary
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.launch

@Composable
fun GoalsAndTasksScreen(
  uiState: JournalUiState,
  onBack: () -> Unit,
  onAddTask: (title: String, repeatDays: Set<Int>, goalId: String?, specificDate: String?) -> Unit,
  onUpdateTask: (taskId: String, title: String, repeatDays: Set<Int>, goalId: String?, specificDate: String?) -> Unit,
  onDeleteTask: (String) -> Unit,
  onAddGoal: (title: String, description: String, deadline: String?, imageId: String?) -> Unit,
  onUpdateGoal: (goalId: String, title: String, description: String, deadline: String?, imageId: String?) -> Unit,
  onToggleGoalCompleted: (String) -> Unit,
  onDeleteGoal: (String) -> Unit,
  saveEncryptedPhoto: suspend (Uri) -> String?,
  loadBitmap: suspend (String) -> Bitmap?,
  onExternalPickerLaunching: () -> Unit,
) {
  var selectedTab by remember { mutableIntStateOf(0) } // 0 = Aufgaben, 1 = Ziele
  var showAddTaskDialog by remember { mutableStateOf(false) }
  var editingTask by remember { mutableStateOf<RecurringTask?>(null) }
  var showGoalDialog by remember { mutableStateOf(false) }
  var editingGoal by remember { mutableStateOf<Goal?>(null) }
  var viewingPhotoId by remember { mutableStateOf<String?>(null) }

  val goalsById = remember(uiState.goals) { uiState.goals.associateBy { it.id } }

  Scaffold(
    containerColor = ObsidianBg,
    floatingActionButton = {
      FloatingActionButton(
        onClick = {
          if (selectedTab == 0) {
            editingTask = null
            showAddTaskDialog = true
          } else {
            editingGoal = null
            showGoalDialog = true
          }
        },
        containerColor = FlameOrange,
        contentColor = ObsidianBg,
        shape = RoundedCornerShape(18.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Add,
          contentDescription = if (selectedTab == 0) "Aufgabe hinzufügen" else "Ziel hinzufügen",
        )
      }
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .statusBarsPadding()
        .navigationBarsPadding(),
    ) {
      // Top Bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          onClick = onBack,
          shape = RoundedCornerShape(14.dp),
          color = SurfaceCard,
          border = BorderStroke(1.dp, SurfaceHairline),
        ) {
          Box(
            modifier = Modifier.size(44.dp),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Zurück",
              tint = TextPrimary,
              modifier = Modifier.size(22.dp),
            )
          }
        }
        Column {
          Text(
            text = "Ziele & Aufgaben",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
          )
          Text(
            text = "Tasks erscheinen automatisch an ihren Tagen",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
          )
        }
      }

      // Segmented Switcher: Aufgaben | Ziele
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 6.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(SurfaceCard)
          .border(1.dp, SurfaceHairline, RoundedCornerShape(16.dp))
          .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        SegmentedTabButton(
          label = "Aufgaben (${uiState.allTasks.size})",
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          modifier = Modifier.weight(1f),
        )
        SegmentedTabButton(
          label = "Ziele (${uiState.goals.size})",
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          modifier = Modifier.weight(1f),
        )
      }

      Spacer(modifier = Modifier.height(8.dp))

      if (selectedTab == 0) {
        if (uiState.allTasks.isEmpty()) {
          EmptyStateCard(
            icon = Icons.Rounded.Repeat,
            title = "Noch keine Aufgaben",
            subtitle = "Erstelle z. B. „30 Minuten Sport“ für jeden Dienstag & Donnerstag – dann erscheint die Aufgabe automatisch an genau diesen Tagen.",
            actionLabel = "Erste Aufgabe anlegen",
            onAction = {
              editingTask = null
              showAddTaskDialog = true
            },
          )
        } else {
          LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            items(uiState.allTasks, key = { it.id }) { task ->
              TaskConfigCard(
                task = task,
                goalTitle = task.goalId?.let { goalsById[it]?.title },
                onEdit = {
                  editingTask = task
                  showAddTaskDialog = true
                },
                onDelete = { onDeleteTask(task.id) },
              )
            }
            item { Spacer(modifier = Modifier.height(80.dp)) }
          }
        }
      } else {
        if (uiState.goals.isEmpty()) {
          EmptyStateCard(
            icon = Icons.Rounded.Flag,
            title = "Noch keine Ziele",
            subtitle = "Setze dir persönliche Ziele (z. B. „Fitter werden“ oder „Mehr lesen“) und verknüpfe sie mit deinen wöchentlichen Aufgaben.",
            actionLabel = "Erstes Ziel anlegen",
            onAction = {
              editingGoal = null
              showGoalDialog = true
            },
          )
        } else {
          LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            items(uiState.goals, key = { it.id }) { goal ->
              val linkedCount = uiState.allTasks.count { it.goalId == goal.id }
              GoalCard(
                goal = goal,
                today = uiState.today,
                linkedTasksCount = linkedCount,
                loadBitmap = loadBitmap,
                onPhotoClick = { viewingPhotoId = it },
                onEdit = {
                  editingGoal = goal
                  showGoalDialog = true
                },
                onToggleCompleted = { onToggleGoalCompleted(goal.id) },
                onDelete = { onDeleteGoal(goal.id) },
              )
            }
            item { Spacer(modifier = Modifier.height(80.dp)) }
          }
        }
      }
    }
  }

  if (showAddTaskDialog) {
    TaskEditorDialog(
      initialTask = editingTask,
      goals = uiState.goals,
      todayIso = uiState.today.toString(),
      onDismiss = {
        showAddTaskDialog = false
        editingTask = null
      },
      onSave = { title, repeatDays, goalId, specificDate ->
        val existing = editingTask
        if (existing != null) {
          onUpdateTask(existing.id, title, repeatDays, goalId, specificDate)
        } else {
          onAddTask(title, repeatDays, goalId, specificDate)
        }
        showAddTaskDialog = false
        editingTask = null
      },
    )
  }

  if (showGoalDialog) {
    GoalEditorDialog(
      initialGoal = editingGoal,
      today = uiState.today,
      saveEncryptedPhoto = saveEncryptedPhoto,
      loadBitmap = loadBitmap,
      onExternalPickerLaunching = onExternalPickerLaunching,
      onDismiss = {
        showGoalDialog = false
        editingGoal = null
      },
      onSave = { title, description, deadline, imageId ->
        val existing = editingGoal
        if (existing != null) {
          onUpdateGoal(existing.id, title, description, deadline, imageId)
        } else {
          onAddGoal(title, description, deadline, imageId)
        }
        showGoalDialog = false
        editingGoal = null
      },
    )
  }

  viewingPhotoId?.let { id ->
    FullScreenPhotoDialog(
      imageId = id,
      loadBitmap = loadBitmap,
      onDismiss = { viewingPhotoId = null },
    )
  }
}

@Composable
private fun SegmentedTabButton(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bg by animateColorAsState(
    targetValue = if (selected) SurfaceElevated else Color.Transparent,
    animationSpec = tween(180),
    label = "segBg",
  )
  val textColor by animateColorAsState(
    targetValue = if (selected) TextPrimary else TextSecondary,
    animationSpec = tween(180),
    label = "segText",
  )

  Box(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .background(bg)
      .clickable { onClick() }
      .padding(vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = textColor,
    )
  }
}

@Composable
private fun TaskConfigCard(
  task: RecurringTask,
  goalTitle: String?,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  Surface(
    onClick = onEdit,
    shape = RoundedCornerShape(18.dp),
    color = SurfaceCard,
    border = BorderStroke(1.dp, SurfaceHairline),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = task.title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
          )
          if (!goalTitle.isNullOrBlank()) {
            Text(
              text = "Ziel: $goalTitle",
              style = MaterialTheme.typography.labelSmall,
              color = AccentIndigo,
              modifier = Modifier.padding(top = 2.dp),
            )
          }
        }
        IconButton(onClick = onDelete) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = "Aufgabe löschen",
            tint = TextMuted,
          )
        }
      }

      if (task.repeatDays.isNotEmpty()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          JournalLogic.weekdayLabels.forEach { (dayValue, label) ->
            val active = dayValue in task.repeatDays
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(9.dp))
                .background(if (active) FlameSoftBg else SurfaceElevated)
                .border(
                  1.dp,
                  if (active) FlameBorder else SurfaceHairline,
                  RoundedCornerShape(9.dp),
                )
                .padding(vertical = 6.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                color = if (active) FlameGold else TextMuted,
              )
            }
          }
        }
      } else {
        Text(
          text = JournalLogic.formatRepeatDays(task),
          style = MaterialTheme.typography.labelMedium,
          color = TextSecondary,
        )
      }
    }
  }
}

@Composable
private fun GoalCard(
  goal: Goal,
  today: LocalDate,
  linkedTasksCount: Int,
  loadBitmap: suspend (String) -> Bitmap?,
  onPhotoClick: (String) -> Unit,
  onEdit: () -> Unit,
  onToggleCompleted: () -> Unit,
  onDelete: () -> Unit,
) {
  val deadlineDisplay = remember(goal.deadline, today, goal.isCompleted) {
    JournalLogic.formatGoalDeadline(goal.deadline, today, goal.isCompleted)
  }

  Surface(
    onClick = onEdit,
    shape = RoundedCornerShape(18.dp),
    color = SurfaceCard,
    border = BorderStroke(
      1.dp,
      if (goal.isCompleted) SuccessGreen.copy(alpha = 0.45f) else SurfaceHairline,
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(26.dp)
          .clip(CircleShape)
          .background(if (goal.isCompleted) SuccessGreen else Color.Transparent)
          .border(1.5.dp, if (goal.isCompleted) SuccessGreen else TextMuted, CircleShape)
          .clickable { onToggleCompleted() },
        contentAlignment = Alignment.Center,
      ) {
        if (goal.isCompleted) {
          Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = "Erreicht",
            tint = ObsidianBg,
            modifier = Modifier.size(16.dp),
          )
        }
      }

      if (!goal.imageId.isNullOrBlank()) {
        EncryptedPhotoThumbnail(
          imageId = goal.imageId,
          loadBitmap = loadBitmap,
          onClick = { onPhotoClick(goal.imageId) },
          modifier = Modifier.size(50.dp),
          cornerRadius = 11.dp,
        )
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = goal.title,
          style = MaterialTheme.typography.titleMedium,
          color = if (goal.isCompleted) TextMuted else TextPrimary,
          textDecoration = if (goal.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
        )
        if (goal.description.isNotBlank()) {
          Text(
            text = goal.description,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
        }

        if (deadlineDisplay != null) {
          val badgeColor = when {
            goal.isCompleted -> TextMuted
            deadlineDisplay.isOverdue -> DangerRed
            deadlineDisplay.isDueToday -> FlameGold
            else -> FlameOrange
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(top = 2.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.CalendarToday,
              contentDescription = null,
              tint = badgeColor,
              modifier = Modifier.size(13.dp),
            )
            Text(
              text = deadlineDisplay.label,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = badgeColor,
            )
          }
        }

        if (linkedTasksCount > 0) {
          Text(
            text = "$linkedTasksCount verknüpfte ${if (linkedTasksCount == 1) "Aufgabe" else "Aufgaben"}",
            style = MaterialTheme.typography.labelSmall,
            color = AccentIndigo,
          )
        }
      }

      IconButton(onClick = onEdit) {
        Icon(
          imageVector = Icons.Rounded.Edit,
          contentDescription = "Ziel bearbeiten",
          tint = TextSecondary,
          modifier = Modifier.size(19.dp),
        )
      }

      IconButton(onClick = onDelete) {
        Icon(
          imageVector = Icons.Rounded.DeleteOutline,
          contentDescription = "Ziel löschen",
          tint = TextMuted,
        )
      }
    }
  }
}

@Composable
private fun EmptyStateCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  actionLabel: String,
  onAction: () -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp, vertical = 16.dp),
    shape = RoundedCornerShape(22.dp),
    color = SurfaceCard,
    border = BorderStroke(1.dp, SurfaceHairline),
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(48.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(FlameSoftBg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = FlameOrange,
          modifier = Modifier.size(24.dp),
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )
      Button(
        onClick = onAction,
        colors = ButtonDefaults.buttonColors(
          containerColor = FlameOrange,
          contentColor = ObsidianBg,
        ),
        shape = RoundedCornerShape(14.dp),
      ) {
        Text(actionLabel, fontWeight = FontWeight.SemiBold)
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskEditorDialog(
  initialTask: RecurringTask?,
  goals: List<Goal>,
  todayIso: String,
  onDismiss: () -> Unit,
  onSave: (title: String, repeatDays: Set<Int>, goalId: String?, specificDate: String?) -> Unit,
) {
  var title by remember { mutableStateOf(initialTask?.title.orEmpty()) }
  var selectedDays by remember {
    mutableStateOf(initialTask?.repeatDays ?: setOf(2, 4)) // Default Di & Do as helpful starting point
  }
  var selectedGoalId by remember { mutableStateOf(initialTask?.goalId) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = SurfaceCard,
    shape = RoundedCornerShape(24.dp),
    title = {
      Text(
        text = if (initialTask == null) "Neue Aufgabe" else "Aufgabe bearbeiten",
        style = MaterialTheme.typography.titleLarge,
        color = TextPrimary,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Was willst du erledigen?") },
          placeholder = { Text("z. B. 30 Minuten Sport") },
          singleLine = true,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = FlameOrange,
            unfocusedBorderColor = SurfaceHairline,
            focusedLabelColor = FlameGold,
            unfocusedLabelColor = TextSecondary,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            cursorColor = FlameOrange,
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "An welchen Tagen?",
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            JournalLogic.weekdayLabels.forEach { (dayValue, label) ->
              val active = dayValue in selectedDays
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(10.dp))
                  .background(if (active) FlameOrange else SurfaceElevated)
                  .border(
                    1.dp,
                    if (active) FlameOrange else SurfaceHairline,
                    RoundedCornerShape(10.dp),
                  )
                  .clickable {
                    selectedDays = if (active) selectedDays - dayValue else selectedDays + dayValue
                  }
                  .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = if (active) ObsidianBg else TextSecondary,
                )
              }
            }
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            QuickPresetChip(
              label = "Jeden Tag",
              active = selectedDays.size == 7,
              onClick = { selectedDays = setOf(1, 2, 3, 4, 5, 6, 7) },
            )
            QuickPresetChip(
              label = "Mo–Fr",
              active = selectedDays == setOf(1, 2, 3, 4, 5),
              onClick = { selectedDays = setOf(1, 2, 3, 4, 5) },
            )
            QuickPresetChip(
              label = "Einmalig heute",
              active = selectedDays.isEmpty(),
              onClick = { selectedDays = emptySet() },
            )
          }
        }

        if (goals.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Mit Ziel verknüpfen (optional)",
              style = MaterialTheme.typography.labelLarge,
              color = TextPrimary,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              QuickPresetChip(
                label = "Keins",
                active = selectedGoalId == null,
                onClick = { selectedGoalId = null },
              )
              goals.forEach { goal ->
                QuickPresetChip(
                  label = goal.title,
                  active = selectedGoalId == goal.id,
                  onClick = { selectedGoalId = goal.id },
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (title.isNotBlank()) {
            onSave(
              title,
              selectedDays,
              selectedGoalId,
              if (selectedDays.isEmpty()) todayIso else null,
            )
          }
        },
        enabled = title.isNotBlank(),
        colors = ButtonDefaults.buttonColors(
          containerColor = FlameOrange,
          contentColor = ObsidianBg,
        ),
        shape = RoundedCornerShape(12.dp),
      ) {
        Text("Speichern", fontWeight = FontWeight.SemiBold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Abbrechen", color = TextSecondary)
      }
    },
  )
}

@Composable
private fun QuickPresetChip(
  label: String,
  active: Boolean,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(999.dp),
    color = if (active) AccentIndigoSoft else SurfaceElevated,
    border = BorderStroke(1.dp, if (active) AccentIndigo else SurfaceHairline),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = if (active) AccentIndigo else TextSecondary,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalEditorDialog(
  initialGoal: Goal?,
  today: LocalDate,
  saveEncryptedPhoto: suspend (Uri) -> String?,
  loadBitmap: suspend (String) -> Bitmap?,
  onExternalPickerLaunching: () -> Unit,
  onDismiss: () -> Unit,
  onSave: (title: String, description: String, deadline: String?, imageId: String?) -> Unit,
) {
  var title by remember { mutableStateOf(initialGoal?.title.orEmpty()) }
  var description by remember { mutableStateOf(initialGoal?.description.orEmpty()) }
  var deadlineIso by remember { mutableStateOf(initialGoal?.deadline) }
  var imageId by remember { mutableStateOf(initialGoal?.imageId) }
  var showDatePicker by remember { mutableStateOf(false) }
  val scope = rememberCoroutineScope()

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val savedId = saveEncryptedPhoto(uri)
        if (savedId != null) {
          imageId = savedId
        }
      }
    }
  }

  val parsedDeadline = remember(deadlineIso) {
    deadlineIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = SurfaceCard,
    shape = RoundedCornerShape(24.dp),
    title = {
      Text(
        text = if (initialGoal == null) "Neues Ziel" else "Ziel bearbeiten",
        style = MaterialTheme.typography.titleLarge,
        color = TextPrimary,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Ziel") },
          placeholder = { Text("z. B. Fitter werden") },
          singleLine = true,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = FlameOrange,
            unfocusedBorderColor = SurfaceHairline,
            focusedLabelColor = FlameGold,
            unfocusedLabelColor = TextSecondary,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            cursorColor = FlameOrange,
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Beschreibung (optional)") },
          placeholder = { Text("Warum ist dir das wichtig?") },
          maxLines = 3,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = FlameOrange,
            unfocusedBorderColor = SurfaceHairline,
            focusedLabelColor = FlameGold,
            unfocusedLabelColor = TextSecondary,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            cursorColor = FlameOrange,
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        // Deadline picker row
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Deadline (optional)",
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
          )
          Surface(
            onClick = { showDatePicker = true },
            shape = RoundedCornerShape(14.dp),
            color = SurfaceElevated,
            border = BorderStroke(
              1.dp,
              if (parsedDeadline != null) FlameBorder else SurfaceHairline,
            ),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.CalendarToday,
                  contentDescription = null,
                  tint = if (parsedDeadline != null) FlameOrange else TextMuted,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = parsedDeadline?.let {
                    "Bis ${JournalLogic.formatMediumGermanDate(it)}"
                  } ?: "Datum auswählen...",
                  style = MaterialTheme.typography.bodyMedium,
                  color = if (parsedDeadline != null) TextPrimary else TextMuted,
                )
              }

              if (parsedDeadline != null) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "Deadline entfernen",
                  tint = TextSecondary,
                  modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .clickable { deadlineIso = null },
                )
              }
            }
          }
        }

        // Optional Goal Photo Picker
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Bild (optional)",
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
          )
          Surface(
            onClick = {
              onExternalPickerLaunching()
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
              )
            },
            shape = RoundedCornerShape(14.dp),
            color = SurfaceElevated,
            border = BorderStroke(
              1.dp,
              if (imageId != null) FlameBorder else SurfaceHairline,
            ),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                val currentImg = imageId
                if (currentImg != null) {
                  EncryptedPhotoThumbnail(
                    imageId = currentImg,
                    loadBitmap = loadBitmap,
                    onClick = {
                      onExternalPickerLaunching()
                      photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                      )
                    },
                    modifier = Modifier.size(36.dp),
                    cornerRadius = 8.dp,
                  )
                } else {
                  Icon(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(18.dp),
                  )
                }
                Text(
                  text = if (imageId != null) "Bild ändern" else "Bild auswählen...",
                  style = MaterialTheme.typography.bodyMedium,
                  color = if (imageId != null) TextPrimary else TextMuted,
                )
              }

              if (imageId != null) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "Bild entfernen",
                  tint = TextSecondary,
                  modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .clickable { imageId = null },
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (title.isNotBlank()) onSave(title, description, deadlineIso, imageId)
        },
        enabled = title.isNotBlank(),
        colors = ButtonDefaults.buttonColors(
          containerColor = FlameOrange,
          contentColor = ObsidianBg,
        ),
        shape = RoundedCornerShape(12.dp),
      ) {
        Text("Speichern", fontWeight = FontWeight.SemiBold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Abbrechen", color = TextSecondary)
      }
    },
  )

  if (showDatePicker) {
    val initialMillis = remember(parsedDeadline, today) {
      (parsedDeadline ?: today.plusDays(7))
        .atStartOfDay(ZoneOffset.UTC)
        .toInstant()
        .toEpochMilli()
    }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      colors = DatePickerDefaults.colors(containerColor = SurfaceCard),
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { millis ->
              val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
              deadlineIso = picked.toString()
            }
            showDatePicker = false
          },
        ) {
          Text("Übernehmen", color = FlameGold, fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) {
          Text("Abbrechen", color = TextSecondary)
        }
      },
    ) {
      DatePicker(
        state = datePickerState,
        colors = DatePickerDefaults.colors(
          containerColor = SurfaceCard,
          titleContentColor = TextPrimary,
          headlineContentColor = TextPrimary,
          weekdayContentColor = TextSecondary,
          subheadContentColor = TextSecondary,
          navigationContentColor = TextPrimary,
          yearContentColor = TextPrimary,
          currentYearContentColor = FlameOrange,
          selectedYearContentColor = ObsidianBg,
          selectedYearContainerColor = FlameOrange,
          dayContentColor = TextPrimary,
          selectedDayContentColor = ObsidianBg,
          selectedDayContainerColor = FlameOrange,
          todayContentColor = FlameGold,
          todayDateBorderColor = FlameOrange,
        ),
      )
    }
  }
}
