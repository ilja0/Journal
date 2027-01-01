package com.iljas.journal.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.iljas.journal.data.DayOverviewItem
import com.iljas.journal.data.JournalLogic
import com.iljas.journal.ui.JournalUiState
import com.iljas.journal.ui.theme.AccentIndigo
import com.iljas.journal.ui.theme.AccentIndigoSoft
import com.iljas.journal.ui.theme.FlameBorder
import com.iljas.journal.ui.theme.FlameGold
import com.iljas.journal.ui.theme.FlameOrange
import com.iljas.journal.ui.theme.FlameSoftBg
import com.iljas.journal.ui.theme.ObsidianBg
import com.iljas.journal.ui.theme.SuccessGreen
import com.iljas.journal.ui.theme.SurfaceCard
import com.iljas.journal.ui.theme.SurfaceElevated
import com.iljas.journal.ui.theme.SurfaceHairline
import com.iljas.journal.ui.theme.TextMuted
import com.iljas.journal.ui.theme.TextPrimary
import com.iljas.journal.ui.theme.TextSecondary
import com.iljas.journal.ui.theme.moodColor
import java.time.LocalDate

@Composable
fun JournalDrawerContent(
  uiState: JournalUiState,
  onSelectDate: (LocalDate) -> Unit,
  onSelectMood: (Int) -> Unit,
  onToggleTask: (String) -> Unit,
  onOpenGoals: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  ModalDrawerSheet(
    modifier = Modifier
      .width(324.dp)
      .fillMaxHeight(),
    drawerContainerColor = ObsidianBg,
    drawerContentColor = TextPrimary,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxHeight()
        .statusBarsPadding()
        .navigationBarsPadding(),
      contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Top Header: Brand + Flame Streak
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Journal",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
          )
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (uiState.streak.isActiveToday) FlameSoftBg else SurfaceCard,
            border = BorderStroke(
              1.dp,
              if (uiState.streak.isActiveToday) FlameBorder else SurfaceHairline,
            ),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                tint = if (uiState.streak.currentStreak > 0) FlameOrange else TextMuted,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "${uiState.streak.currentStreak} Serie",
                style = MaterialTheme.typography.labelMedium,
                color = if (uiState.streak.isActiveToday) FlameGold else TextPrimary,
              )
            }
          }
        }
      }

      // Mood Level 1–5 for the currently open day
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Level für Tag ${uiState.dayNumber}",
              style = MaterialTheme.typography.titleSmall,
              color = TextSecondary,
            )
            Text(
              text = uiState.entry.moodLevel?.let { "$it · ${JournalLogic.moodLabel(it)}" } ?: "1–5 wählen",
              style = MaterialTheme.typography.labelSmall,
              color = if (uiState.entry.moodLevel != null) moodColor(uiState.entry.moodLevel) else TextMuted,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            (1..5).forEach { level ->
              val isSelected = uiState.entry.moodLevel == level
              val accent = moodColor(level)
              val bg by animateColorAsState(
                targetValue = if (isSelected) accent.copy(alpha = 0.22f) else SurfaceCard,
                animationSpec = tween(160),
                label = "drawerMoodBg$level",
              )
              val border by animateColorAsState(
                targetValue = if (isSelected) accent else SurfaceHairline,
                animationSpec = tween(160),
                label = "drawerMoodBorder$level",
              )
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(12.dp))
                  .background(bg)
                  .border(1.dp, border, RoundedCornerShape(12.dp))
                  .clickable { onSelectMood(level) }
                  .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "$level",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                  color = if (isSelected) accent else TextSecondary,
                )
              }
            }
          }
        }
      }

      // Tasks scheduled for this day (directly checkable here!)
      if (uiState.scheduledTasks.isNotEmpty()) {
        item {
          val doneCount = uiState.scheduledTasks.count { it.id in uiState.entry.completedTaskIds }
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = if (uiState.isSelectedToday) "Aufgaben heute" else "Aufgaben Tag ${uiState.dayNumber}",
                style = MaterialTheme.typography.titleSmall,
                color = TextSecondary,
              )
              Text(
                text = "$doneCount/${uiState.scheduledTasks.size}",
                style = MaterialTheme.typography.labelSmall,
                color = if (doneCount == uiState.scheduledTasks.size) SuccessGreen else TextMuted,
              )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              uiState.scheduledTasks.forEach { task ->
                val isChecked = task.id in uiState.entry.completedTaskIds
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceCard)
                    .border(1.dp, SurfaceHairline, RoundedCornerShape(12.dp))
                    .clickable { onToggleTask(task.id) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(20.dp)
                      .clip(CircleShape)
                      .background(if (isChecked) SuccessGreen else Color.Transparent)
                      .border(1.5.dp, if (isChecked) SuccessGreen else TextMuted, CircleShape),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (isChecked) {
                      Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Erledigt",
                        tint = ObsidianBg,
                        modifier = Modifier.size(13.dp),
                      )
                    }
                  }
                  Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isChecked) TextMuted else TextPrimary,
                    textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }

      // Goals & Recurring Tasks Shortcut
      item {
        Surface(
          onClick = onOpenGoals,
          shape = RoundedCornerShape(14.dp),
          color = SurfaceCard,
          border = BorderStroke(1.dp, SurfaceHairline),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(32.dp)
                  .clip(RoundedCornerShape(9.dp))
                  .background(AccentIndigoSoft),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.Flag,
                  contentDescription = null,
                  tint = AccentIndigo,
                  modifier = Modifier.size(17.dp),
                )
              }
              Column {
                Text(
                  text = "Ziele & Aufgaben",
                  style = MaterialTheme.typography.titleSmall,
                  color = TextPrimary,
                )
                Text(
                  text = "${uiState.allTasks.size} Tasks · ${uiState.goals.size} Ziele",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary,
                )
              }
            }
            Icon(
              imageVector = Icons.Rounded.ChevronRight,
              contentDescription = null,
              tint = TextMuted,
              modifier = Modifier.size(19.dp),
            )
          }
        }
      }

      // Settings Shortcut (Biometrics, Reminder, Updates, Encryption)
      item {
        val hasUpdate = uiState.availableUpdate != null
        Surface(
          onClick = onOpenSettings,
          shape = RoundedCornerShape(14.dp),
          color = SurfaceCard,
          border = BorderStroke(1.dp, if (hasUpdate) FlameBorder else SurfaceHairline),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(32.dp)
                  .clip(RoundedCornerShape(9.dp))
                  .background(SurfaceElevated),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.Settings,
                  contentDescription = null,
                  tint = if (hasUpdate) FlameOrange else TextSecondary,
                  modifier = Modifier.size(17.dp),
                )
              }
              Column {
                Text(
                  text = "Einstellungen",
                  style = MaterialTheme.typography.titleSmall,
                  color = TextPrimary,
                )
                Text(
                  text = if (hasUpdate) {
                    "Update verfügbar (${uiState.availableUpdate?.latestVersion})"
                  } else {
                    "Sicherheit, Erinnerung & Updates"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = if (hasUpdate) FlameGold else TextSecondary,
                )
              }
            }
            Icon(
              imageVector = Icons.Rounded.ChevronRight,
              contentDescription = null,
              tint = TextMuted,
              modifier = Modifier.size(19.dp),
            )
          }
        }
      }

      item {
        HorizontalDivider(color = SurfaceHairline)
      }

      // All Days Overview Header
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Alle Tage",
            style = MaterialTheme.typography.titleSmall,
            color = TextSecondary,
          )
          Text(
            text = "${uiState.overviewDays.size}",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
          )
        }
      }

      // All Days List with Mood Level 1–5
      items(uiState.overviewDays, key = { it.date.toString() }) { item ->
        DayOverviewRow(
          item = item,
          isSelected = item.date == uiState.selectedDate,
          onClick = { onSelectDate(item.date) },
        )
      }

      item {
        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }
}

@Composable
private fun DayOverviewRow(
  item: DayOverviewItem,
  isSelected: Boolean,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = if (isSelected) SurfaceElevated else SurfaceCard,
    border = BorderStroke(1.dp, if (isSelected) FlameBorder else SurfaceHairline),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 13.dp, vertical = 11.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "Tag ${item.dayNumber}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
          )
          Text(
            text = "· ${JournalLogic.formatShortWeekday(item.date)}, ${JournalLogic.formatShortGermanDate(item.date)}",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
          )
          if (item.isToday) {
            Box(
              modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(FlameOrange),
            )
          }
        }

        Text(
          text = item.previewText.ifEmpty {
            if (item.isToday) "Noch kein Text..." else "Kein Text"
          },
          style = MaterialTheme.typography.bodyMedium,
          color = if (item.previewText.isNotEmpty()) TextSecondary else TextMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )

        if (item.totalTasksCount > 0 || item.imageCount > 0) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (item.totalTasksCount > 0) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  tint = if (item.completedTasksCount == item.totalTasksCount) SuccessGreen else TextMuted,
                  modifier = Modifier.size(12.dp),
                )
                Text(
                  text = "${item.completedTasksCount}/${item.totalTasksCount} Tasks",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (item.completedTasksCount == item.totalTasksCount) SuccessGreen else TextMuted,
                )
              }
            }
            if (item.imageCount > 0) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Image,
                  contentDescription = null,
                  tint = TextMuted,
                  modifier = Modifier.size(12.dp),
                )
                Text(
                  text = "${item.imageCount}",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextMuted,
                )
              }
            }
          }
        }
      }

      MoodLevelBadge(level = item.moodLevel)
    }
  }
}

@Composable
private fun MoodLevelBadge(level: Int?) {
  val accent = moodColor(level)
  Box(
    modifier = Modifier
      .size(36.dp)
      .clip(RoundedCornerShape(11.dp))
      .background(if (level != null) accent.copy(alpha = 0.18f) else SurfaceElevated)
      .border(1.dp, if (level != null) accent.copy(alpha = 0.65f) else SurfaceHairline, RoundedCornerShape(11.dp)),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = level?.toString() ?: "–",
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = if (level != null) accent else TextMuted,
    )
  }
}
