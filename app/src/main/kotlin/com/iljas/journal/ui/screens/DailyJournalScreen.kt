package com.iljas.journal.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iljas.journal.data.JournalLogic
import com.iljas.journal.data.StreakInfo
import com.iljas.journal.ui.JournalUiState
import com.iljas.journal.ui.components.EncryptedPhotoThumbnail
import com.iljas.journal.ui.components.FullScreenPhotoDialog
import com.iljas.journal.ui.theme.AccentIndigo
import com.iljas.journal.ui.theme.FlameGold
import com.iljas.journal.ui.theme.FlameOrange
import com.iljas.journal.ui.theme.ObsidianBg
import com.iljas.journal.ui.theme.SuccessGreen
import com.iljas.journal.ui.theme.SurfaceCard
import com.iljas.journal.ui.theme.SurfaceElevated
import com.iljas.journal.ui.theme.TextMuted
import com.iljas.journal.ui.theme.TextPrimary
import com.iljas.journal.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun DailyJournalScreen(
  uiState: JournalUiState,
  onOpenDrawer: () -> Unit,
  onJumpToToday: () -> Unit,
  onContentChange: (String) -> Unit,
  onAddPhoto: (Uri) -> Unit,
  onRemovePhoto: (String) -> Unit,
  onExternalPickerLaunching: () -> Unit,
  loadBitmap: suspend (String) -> Bitmap?,
) {
  var showStreakDialog by remember { mutableStateOf(false) }
  var viewingPhotoId by remember { mutableStateOf<String?>(null) }
  val scrollState = rememberScrollState()
  val hasOpenTasks = uiState.scheduledTasks.any { it.id !in uiState.entry.completedTaskIds }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      onAddPhoto(uri)
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(ObsidianBg)
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding(),
  ) {
    // Ultra-clean top bar: menu icon on left, subtle photo button + flame on right
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Box {
        IconButton(onClick = onOpenDrawer) {
          Icon(
            imageVector = Icons.Rounded.Menu,
            contentDescription = "Menü öffnen",
            tint = TextPrimary,
            modifier = Modifier.size(24.dp),
          )
        }
        if (hasOpenTasks) {
          Box(
            modifier = Modifier
              .align(Alignment.TopEnd)
              .padding(top = 10.dp, end = 10.dp)
              .size(7.dp)
              .clip(CircleShape)
              .background(FlameOrange),
          )
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        AnimatedVisibility(
          visible = !uiState.isSelectedToday,
          enter = fadeIn(tween(150)),
          exit = fadeOut(tween(150)),
        ) {
          Text(
            text = "Heute",
            style = MaterialTheme.typography.labelLarge,
            color = FlameGold,
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .clickable { onJumpToToday() }
              .padding(horizontal = 8.dp, vertical = 6.dp),
          )
        }

        // Subtle icon to attach a photo to today's entry
        IconButton(
          onClick = {
            onExternalPickerLaunching()
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
          },
        ) {
          Icon(
            imageVector = Icons.Rounded.AddPhotoAlternate,
            contentDescription = "Bild hinzufügen",
            tint = TextSecondary,
            modifier = Modifier.size(21.dp),
          )
        }

        // Minimal borderless flame counter
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) { showStreakDialog = true }
            .padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          val isLit = uiState.streak.isActiveToday && uiState.streak.currentStreak > 0
          Icon(
            imageVector = Icons.Rounded.LocalFireDepartment,
            contentDescription = "Serie",
            tint = when {
              isLit -> FlameOrange
              uiState.streak.currentStreak > 0 -> FlameGold.copy(alpha = 0.65f)
              else -> TextMuted
            },
            modifier = Modifier.size(19.dp),
          )
          Text(
            text = "${uiState.streak.currentStreak}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (isLit) FlameGold else TextSecondary,
          )
        }
      }
    }

    // Minimal header + optional attached photos strip + pure full-screen borderless text canvas
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(scrollState)
        .padding(horizontal = 24.dp)
        .padding(top = 6.dp, bottom = 32.dp),
    ) {
      Text(
        text = "Tag ${uiState.dayNumber}",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = TextPrimary,
      )
      Text(
        text = JournalLogic.formatFullGermanDate(uiState.selectedDate),
        style = MaterialTheme.typography.bodyMedium,
        color = TextMuted,
        modifier = Modifier.padding(top = 2.dp),
      )

      // Only shown when the user actually attached photos to this day
      if (uiState.entry.imageIds.isNotEmpty()) {
        Spacer(modifier = Modifier.height(14.dp))
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(uiState.entry.imageIds, key = { it }) { imageId ->
            EncryptedPhotoThumbnail(
              imageId = imageId,
              loadBitmap = loadBitmap,
              onClick = { viewingPhotoId = imageId },
              modifier = Modifier.size(78.dp),
              cornerRadius = 14.dp,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f, fill = false),
      ) {
        if (uiState.entry.content.isEmpty()) {
          Text(
            text = "Schreib einfach los...",
            style = MaterialTheme.typography.bodyLarge.copy(
              fontSize = 17.sp,
              lineHeight = 27.sp,
            ),
            color = TextMuted.copy(alpha = 0.65f),
          )
        }

        BasicTextField(
          value = uiState.entry.content,
          onValueChange = onContentChange,
          textStyle = MaterialTheme.typography.bodyLarge.copy(
            fontSize = 17.sp,
            lineHeight = 27.sp,
            color = TextPrimary,
          ),
          cursorBrush = SolidColor(FlameOrange),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 520.dp),
        )
      }
    }
  }

  viewingPhotoId?.let { id ->
    FullScreenPhotoDialog(
      imageId = id,
      loadBitmap = loadBitmap,
      onDismiss = { viewingPhotoId = null },
      onDelete = { onRemovePhoto(id) },
    )
  }

  if (showStreakDialog) {
    StreakInfoDialog(
      streak = uiState.streak,
      onDismiss = { showStreakDialog = false },
    )
  }
}

@Composable
private fun StreakInfoDialog(
  streak: StreakInfo,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = SurfaceCard,
    shape = RoundedCornerShape(24.dp),
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(
              Brush.linearGradient(
                listOf(FlameOrange.copy(alpha = 0.25f), FlameGold.copy(alpha = 0.15f)),
              ),
            ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.LocalFireDepartment,
            contentDescription = null,
            tint = FlameOrange,
            modifier = Modifier.size(22.dp),
          )
        }
        Column {
          Text(
            text = "Deine Serie",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
          )
          Text(
            text = if (streak.isActiveToday) "Flamme heute aktiv" else "Heute noch offen",
            style = MaterialTheme.typography.labelMedium,
            color = if (streak.isActiveToday) FlameGold else TextSecondary,
          )
        }
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          StatTile("Aktuell", "${streak.currentStreak}", FlameOrange, Modifier.weight(1f))
          StatTile("Rekord", "${streak.longestStreak}", FlameGold, Modifier.weight(1f))
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          StatTile("Tage gesamt", "${streak.totalJournalDays}", AccentIndigo, Modifier.weight(1f))
          StatTile(
            "Ø Level",
            streak.averageMood?.let { String.format(Locale.GERMAN, "%.1f", it) } ?: "–",
            SuccessGreen,
            Modifier.weight(1f),
          )
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text("Schließen", color = FlameGold)
      }
    },
  )
}

@Composable
private fun StatTile(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = SurfaceElevated,
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.headlineMedium,
        color = accent,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
      )
    }
  }
}
