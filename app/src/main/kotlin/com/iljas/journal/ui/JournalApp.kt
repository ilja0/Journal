package com.iljas.journal.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.iljas.journal.ui.screens.DailyJournalScreen
import com.iljas.journal.ui.screens.GoalsAndTasksScreen
import com.iljas.journal.ui.screens.JournalDrawerContent
import kotlinx.coroutines.launch

@Composable
fun JournalApp(
  viewModel: JournalViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
  val scope = rememberCoroutineScope()
  val lifecycleOwner = LocalLifecycleOwner.current

  // Automatically advance to the next day ("Tag 2", etc.) when returning on a new calendar day
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshTodayIfNeeded()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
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
      )
    },
  ) {
    AnimatedContent(
      targetState = uiState.activeScreen,
      transitionSpec = {
        if (targetState == AppScreen.GOALS) {
          (slideInHorizontally(tween(260)) { it / 5 } + fadeIn(tween(220))) togetherWith
            fadeOut(tween(180))
        } else {
          fadeIn(tween(220)) togetherWith
            (slideOutHorizontally(tween(240)) { it / 5 } + fadeOut(tween(180)))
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
            onAddGoal = { title, description, deadline ->
              viewModel.addGoal(title, description, deadline)
            },
            onUpdateGoal = { id, title, description, deadline ->
              viewModel.updateGoal(id, title, description, deadline)
            },
            onToggleGoalCompleted = { viewModel.toggleGoalCompleted(it) },
            onDeleteGoal = { viewModel.deleteGoal(it) },
          )
        }
      }
    }
  }
}
