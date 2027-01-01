package com.iljas.journal.ui

import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.iljas.journal.security.BiometricHelper
import com.iljas.journal.ui.screens.BiometricLockScreen
import com.iljas.journal.ui.screens.DailyJournalScreen
import com.iljas.journal.ui.screens.GoalsAndTasksScreen
import com.iljas.journal.ui.screens.JournalDrawerContent
import com.iljas.journal.ui.screens.SettingsScreen
import com.iljas.journal.ui.theme.DangerRed
import com.iljas.journal.ui.theme.FlameGold
import com.iljas.journal.ui.theme.FlameOrange
import com.iljas.journal.ui.theme.ObsidianBg
import com.iljas.journal.ui.theme.SurfaceCard
import com.iljas.journal.ui.theme.SurfaceElevated
import com.iljas.journal.ui.theme.TextPrimary
import com.iljas.journal.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun JournalApp(
  viewModel: JournalViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
  val scope = rememberCoroutineScope()
  val lifecycleOwner = LocalLifecycleOwner.current
  val context = LocalContext.current
  val activity = context as? FragmentActivity

  var isLocked by remember { mutableStateOf(viewModel.isBiometricLockEnabledInitially) }
  var suppressNextAutoLock by remember { mutableStateOf(false) }

  // Apply FLAG_SECURE when biometric lock is enabled (hides app switcher previews & screenshots)
  LaunchedEffect(uiState.settings.biometricLockEnabled) {
    val window = activity?.window
    if (uiState.settings.biometricLockEnabled) {
      window?.setFlags(
        WindowManager.LayoutParams.FLAG_SECURE,
        WindowManager.LayoutParams.FLAG_SECURE,
      )
    } else {
      window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
      isLocked = false
    }
  }

  // Trigger BiometricPrompt automatically when locked
  LaunchedEffect(isLocked) {
    if (isLocked && activity != null) {
      BiometricHelper.promptUnlock(
        activity = activity,
        onSuccess = { isLocked = false },
      )
    }
  }

  // Refresh calendar day on resume & re-lock when leaving the app (unless opening photo picker / permission dialog)
  DisposableEffect(lifecycleOwner, uiState.settings.biometricLockEnabled) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> {
          viewModel.refreshTodayIfNeeded()
          suppressNextAutoLock = false
        }
        Lifecycle.Event.ON_STOP -> {
          if (uiState.settings.biometricLockEnabled && !suppressNextAutoLock) {
            isLocked = true
          }
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  if (isLocked) {
    BiometricLockScreen(
      onUnlockClick = {
        activity?.let { act ->
          BiometricHelper.promptUnlock(
            activity = act,
            onSuccess = { isLocked = false },
          )
        }
      },
    )
    return
  }

  ModalNavigationDrawer(
    drawerState = drawerState,
    gesturesEnabled = uiState.activeScreen == AppScreen.DAILY,
    drawerContent = {
      JournalDrawerContent(
        uiState = uiState,
        onSelectDate = { date ->
          viewModel.selectDate(date)
          scope.launch { drawerState.close() }
        },
        onSelectMood = { viewModel.selectMood(it) },
        onToggleTask = { viewModel.toggleTask(it) },
        onOpenGoals = {
          viewModel.openGoalsScreen()
          scope.launch { drawerState.close() }
        },
        onOpenSettings = {
          viewModel.openSettingsScreen()
          scope.launch { drawerState.close() }
        },
      )
    },
  ) {
    AnimatedContent(
      targetState = uiState.activeScreen,
      transitionSpec = {
        if (targetState != AppScreen.DAILY) {
          (slideInHorizontally(tween(240)) { it / 5 } + fadeIn(tween(200))) togetherWith
            fadeOut(tween(160))
        } else {
          fadeIn(tween(200)) togetherWith
            (slideOutHorizontally(tween(220)) { it / 5 } + fadeOut(tween(160)))
        }
      },
      label = "screenTransition",
    ) { screen ->
      when (screen) {
        AppScreen.DAILY -> {
          DailyJournalScreen(
            uiState = uiState,
            onOpenDrawer = { scope.launch { drawerState.open() } },
            onJumpToToday = { viewModel.jumpToToday() },
            onContentChange = { viewModel.updateContent(it) },
            onAddPhoto = { viewModel.addEntryPhoto(it) },
            onRemovePhoto = { viewModel.removeEntryPhoto(it) },
            onExternalPickerLaunching = { suppressNextAutoLock = true },
            loadBitmap = { viewModel.loadDecryptedPhoto(it) },
          )
        }

        AppScreen.GOALS -> {
          GoalsAndTasksScreen(
            uiState = uiState,
            onBack = { viewModel.openDailyScreen() },
            onAddTask = { title, days, goalId, specificDate ->
              viewModel.addTask(title, days, goalId, specificDate)
            },
            onUpdateTask = { id, title, days, goalId, specificDate ->
              viewModel.updateTask(id, title, days, goalId, specificDate)
            },
            onDeleteTask = { viewModel.deleteTask(it) },
            onAddGoal = { title, description, deadline, imageId ->
              viewModel.addGoal(title, description, deadline, imageId)
            },
            onUpdateGoal = { id, title, description, deadline, imageId ->
              viewModel.updateGoal(id, title, description, deadline, imageId)
            },
            onToggleGoalCompleted = { viewModel.toggleGoalCompleted(it) },
            onDeleteGoal = { viewModel.deleteGoal(it) },
            saveEncryptedPhoto = { viewModel.saveEncryptedPhoto(it) },
            loadBitmap = { viewModel.loadDecryptedPhoto(it) },
            onExternalPickerLaunching = { suppressNextAutoLock = true },
          )
        }

        AppScreen.SETTINGS -> {
          SettingsScreen(
            uiState = uiState,
            onBack = { viewModel.openDailyScreen() },
            onToggleBiometric = { enabled ->
              if (enabled && activity != null) {
                BiometricHelper.promptUnlock(
                  activity = activity,
                  title = "Biometrie-Sperre aktivieren",
                  subtitle = "Bestätige einmalig zum Aktivieren",
                  onSuccess = {
                    viewModel.setBiometricLockEnabled(true)
                  },
                )
              } else {
                viewModel.setBiometricLockEnabled(false)
              }
            },
            onToggleReminder = { viewModel.setReminderEnabled(it) },
            onChangeReminderTime = { h, m -> viewModel.setReminderTime(h, m) },
            onCheckUpdates = { viewModel.checkForUpdatesManually() },
            onStartUpdate = { viewModel.startSelfUpdate() },
            onExternalPickerLaunching = { suppressNextAutoLock = true },
          )
        }
      }
    }
  }

  // In-App Self-Update Dialog when a newer GitHub Release exists
  val update = uiState.availableUpdate
  val installState = uiState.updateInstallState
  if (update != null && !uiState.updateDismissed) {
    val isDownloading = installState is UpdateInstallState.Downloading
    AlertDialog(
      onDismissRequest = { if (!isDownloading) viewModel.dismissUpdateDialog() },
      containerColor = SurfaceCard,
      shape = RoundedCornerShape(24.dp),
      title = {
        Text(
          text = "Update verfügbar (${update.latestVersion})",
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Eine neue Version von Journal kann direkt installiert werden.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
          if (update.releaseNotes.isNotBlank() && !isDownloading) {
            Text(
              text = update.releaseNotes.take(240),
              style = MaterialTheme.typography.bodyMedium,
              color = TextPrimary,
            )
          }
          when (installState) {
            is UpdateInstallState.Downloading -> {
              LinearProgressIndicator(
                progress = { installState.progress },
                color = FlameOrange,
                trackColor = SurfaceElevated,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(6.dp)
                  .clip(RoundedCornerShape(999.dp)),
              )
              Text(
                text = "Lade Update herunter... ${(installState.progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = FlameGold,
              )
            }
            is UpdateInstallState.NeedsInstallPermission -> {
              Text(
                text = "Erlaube in den Android-Einstellungen einmalig „Aus dieser Quelle installieren“ und tippe dann auf Installieren.",
                style = MaterialTheme.typography.labelSmall,
                color = FlameGold,
              )
            }
            is UpdateInstallState.Error -> {
              Text(
                text = installState.message,
                style = MaterialTheme.typography.labelSmall,
                color = DangerRed,
              )
            }
            UpdateInstallState.Idle -> Unit
          }
        }
      },
      confirmButton = {
        Button(
          onClick = { viewModel.startSelfUpdate() },
          enabled = !isDownloading,
          colors = ButtonDefaults.buttonColors(
            containerColor = FlameOrange,
            contentColor = ObsidianBg,
          ),
          shape = RoundedCornerShape(12.dp),
        ) {
          val label = when (installState) {
            is UpdateInstallState.Downloading -> "Lädt..."
            is UpdateInstallState.NeedsInstallPermission -> "Installieren"
            is UpdateInstallState.Error -> "Erneut versuchen"
            UpdateInstallState.Idle -> "Jetzt updaten"
          }
          Text(label, fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        if (!isDownloading) {
          TextButton(onClick = { viewModel.dismissUpdateDialog() }) {
            Text("Später", color = TextSecondary)
          }
        }
      },
    )
  }
}
