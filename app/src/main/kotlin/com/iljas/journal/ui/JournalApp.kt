package com.iljas.journal.ui

import android.content.Intent
import android.net.Uri
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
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
import com.iljas.journal.ui.theme.FlameOrange
import com.iljas.journal.ui.theme.ObsidianBg
import com.iljas.journal.ui.theme.SurfaceCard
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

  var isLocked by remember { mutableStateOf(false) }
  var hasCheckedInitialLock by remember { mutableStateOf(false) }

  // Apply FLAG_SECURE when biometric lock is enabled (hides app switcher previews & screenshots)
  LaunchedEffect(uiState.settings.biometricLockEnabled) {
    val window = activity?.window
    if (uiState.settings.biometricLockEnabled) {
      window?.setFlags(
        WindowManager.LayoutParams.FLAG_SECURE,
        WindowManager.LayoutParams.FLAG_SECURE,
      )
      if (!hasCheckedInitialLock) {
        isLocked = true
        hasCheckedInitialLock = true
      }
    } else {
      window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
      isLocked = false
      hasCheckedInitialLock = true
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

  // Refresh calendar day on resume & re-lock when returning from background if biometric lock is on
  DisposableEffect(lifecycleOwner, uiState.settings.biometricLockEnabled) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> viewModel.refreshTodayIfNeeded()
        Lifecycle.Event.ON_STOP -> {
          if (uiState.settings.biometricLockEnabled) {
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

  fun openDownloadUrl(url: String) {
    runCatching {
      val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
      context.startActivity(intent)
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
                    hasCheckedInitialLock = true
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
            onDownloadUpdate = { url -> openDownloadUrl(url) },
          )
        }
      }
    }
  }

  // Non-intrusive In-App Update Notification Dialog when a newer GitHub Release exists
  val update = uiState.availableUpdate
  if (update != null && !uiState.updateDismissed) {
    AlertDialog(
      onDismissRequest = { viewModel.dismissUpdateDialog() },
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
        Column {
          Text(
            text = "Es gibt eine neue Version von Journal auf GitHub.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
          if (update.releaseNotes.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = update.releaseNotes.take(280),
              style = MaterialTheme.typography.bodyMedium,
              color = TextPrimary,
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.dismissUpdateDialog()
            openDownloadUrl(update.downloadUrl)
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = FlameOrange,
            contentColor = ObsidianBg,
          ),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text("Herunterladen", fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        TextButton(onClick = { viewModel.dismissUpdateDialog() }) {
          Text("Später", color = TextSecondary)
        }
      },
    )
  }
}
