package com.iljas.journal.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.iljas.journal.BuildConfig
import com.iljas.journal.security.BiometricHelper
import com.iljas.journal.ui.JournalUiState
import com.iljas.journal.ui.UpdateCheckStatus
import com.iljas.journal.ui.UpdateInstallState
import com.iljas.journal.ui.theme.AccentIndigo
import com.iljas.journal.ui.theme.AccentIndigoSoft
import com.iljas.journal.ui.theme.DangerRed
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
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  uiState: JournalUiState,
  onBack: () -> Unit,
  onToggleBiometric: (Boolean) -> Unit,
  onToggleReminder: (Boolean) -> Unit,
  onChangeReminderTime: (hour: Int, minute: Int) -> Unit,
  onCheckUpdates: () -> Unit,
  onStartUpdate: () -> Unit,
  onExternalPickerLaunching: () -> Unit,
) {
  val context = LocalContext.current
  val canUseBiometric = remember { BiometricHelper.canAuthenticate(context) }
  var showTimePicker by remember { mutableStateOf(false) }
  var notificationDeniedHint by remember { mutableStateOf(false) }

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      notificationDeniedHint = false
      onToggleReminder(true)
    } else {
      notificationDeniedHint = true
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(ObsidianBg)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    // Top bar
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
      Text(
        text = "Einstellungen",
        style = MaterialTheme.typography.titleLarge,
        color = TextPrimary,
      )
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Section: Sicherheit & Verschlüsselung
      SectionLabel("Sicherheit & Datenschutz")

      Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, SurfaceHairline),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          // Biometric Lock Toggle
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              IconBadge(Icons.Rounded.Fingerprint, FlameOrange, FlameSoftBg)
              Column {
                Text(
                  text = "Biometrie-Sperre",
                  style = MaterialTheme.typography.titleSmall,
                  color = TextPrimary,
                )
                Text(
                  text = if (canUseBiometric) {
                    "Fingerabdruck, Gesicht oder PIN beim Öffnen"
                  } else {
                    "Auf diesem Gerät nicht eingerichtet"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary,
                )
              }
            }
            Switch(
              checked = uiState.settings.biometricLockEnabled,
              enabled = canUseBiometric,
              onCheckedChange = onToggleBiometric,
              colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBg,
                checkedTrackColor = FlameOrange,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = SurfaceElevated,
              ),
            )
          }

          // Encryption Status Info
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(SurfaceElevated.copy(alpha = 0.55f))
              .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            IconBadge(Icons.Rounded.Shield, SuccessGreen, SuccessGreenSoft)
            Column {
              Text(
                text = "AES-256-GCM Verschlüsselung aktiv",
                style = MaterialTheme.typography.labelLarge,
                color = SuccessGreen,
              )
              Text(
                text = "Alle Einträge & Fotos sind lokal per Android Keystore verschlüsselt.",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
              )
            }
          }
        }
      }

      // Section: Tägliche Erinnerung
      SectionLabel("Erinnerung")

      Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, SurfaceHairline),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              IconBadge(Icons.Rounded.NotificationsActive, AccentIndigo, AccentIndigoSoft)
              Column {
                Text(
                  text = "Tägliche Erinnerung",
                  style = MaterialTheme.typography.titleSmall,
                  color = TextPrimary,
                )
                Text(
                  text = "Benachrichtigung für dein tägliches Journal",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary,
                )
              }
            }
            Switch(
              checked = uiState.settings.reminderEnabled,
              onCheckedChange = { wantEnabled ->
                if (!wantEnabled) {
                  onToggleReminder(false)
                } else if (
                  Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                  ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                  ) != PackageManager.PERMISSION_GRANTED
                ) {
                  onExternalPickerLaunching()
                  notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                  notificationDeniedHint = false
                  onToggleReminder(true)
                }
              },
              colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBg,
                checkedTrackColor = AccentIndigo,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = SurfaceElevated,
              ),
            )
          }

          if (notificationDeniedHint) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceElevated)
                .clickable {
                  onExternalPickerLaunching()
                  val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                  }
                  runCatching { context.startActivity(intent) }.onFailure {
                    val fallback = Intent(
                      Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                      Uri.parse("package:${context.packageName}"),
                    )
                    runCatching { context.startActivity(fallback) }
                  }
                }
                .padding(horizontal = 16.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Benachrichtigungen sind blockiert – tippen zum Freigeben",
                style = MaterialTheme.typography.labelSmall,
                color = FlameGold,
              )
            }
          }

          val timeFormatted = String.format(
            Locale.GERMAN,
            "%02d:%02d Uhr",
            uiState.settings.reminderHour,
            uiState.settings.reminderMinute,
          )

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { showTimePicker = true }
              .background(SurfaceElevated.copy(alpha = 0.55f))
              .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.AccessTime,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = "Uhrzeit einstellen",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
              )
            }
            Text(
              text = timeFormatted,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = if (uiState.settings.reminderEnabled) FlameGold else TextSecondary,
            )
          }
        }
      }

      // Section: App-Updates
      SectionLabel("Updates")

      Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, SurfaceHairline),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              IconBadge(Icons.Rounded.SystemUpdate, FlameGold, FlameSoftBg)
              Column {
                Text(
                  text = "Journal v${BuildConfig.VERSION_NAME}",
                  style = MaterialTheme.typography.titleSmall,
                  color = TextPrimary,
                )
                val statusText = when (val s = uiState.updateCheckStatus) {
                  UpdateCheckStatus.Idle -> "GitHub Releases (ilja0/Journal)"
                  UpdateCheckStatus.Checking -> "Suche nach Updates..."
                  UpdateCheckStatus.UpToDate -> "Du nutzt die neueste Version"
                  is UpdateCheckStatus.Available -> "Update verfügbar: ${s.info.latestVersion}"
                }
                Text(
                  text = statusText,
                  style = MaterialTheme.typography.labelSmall,
                  color = when (uiState.updateCheckStatus) {
                    is UpdateCheckStatus.Available -> FlameGold
                    UpdateCheckStatus.UpToDate -> SuccessGreen
                    else -> TextSecondary
                  },
                )
              }
            }
          }

          val update = uiState.availableUpdate
          val installState = uiState.updateInstallState
          if (update != null) {
            when (installState) {
              is UpdateInstallState.Downloading -> {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
              }

              is UpdateInstallState.NeedsInstallPermission -> {
                Text(
                  text = "Bitte erlaube „Aus dieser Quelle installieren“ und tippe danach auf Installieren.",
                  style = MaterialTheme.typography.labelSmall,
                  color = FlameGold,
                )
                Button(
                  onClick = onStartUpdate,
                  colors = ButtonDefaults.buttonColors(
                    containerColor = FlameOrange,
                    contentColor = ObsidianBg,
                  ),
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text("Installation jetzt starten", fontWeight = FontWeight.SemiBold)
                }
              }

              is UpdateInstallState.Error -> {
                Text(
                  text = installState.message,
                  style = MaterialTheme.typography.labelSmall,
                  color = DangerRed,
                )
                Button(
                  onClick = onStartUpdate,
                  colors = ButtonDefaults.buttonColors(
                    containerColor = FlameOrange,
                    contentColor = ObsidianBg,
                  ),
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text("Erneut versuchen", fontWeight = FontWeight.SemiBold)
                }
              }

              UpdateInstallState.Idle -> {
                Button(
                  onClick = onStartUpdate,
                  colors = ButtonDefaults.buttonColors(
                    containerColor = FlameOrange,
                    contentColor = ObsidianBg,
                  ),
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text = "Jetzt auf ${update.latestVersion} updaten",
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          } else {
            Surface(
              onClick = onCheckUpdates,
              shape = RoundedCornerShape(12.dp),
              color = SurfaceElevated,
              border = BorderStroke(1.dp, SurfaceHairline),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "Nach Updates suchen",
                  style = MaterialTheme.typography.labelLarge,
                  color = TextPrimary,
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))
    }
  }

  if (showTimePicker) {
    val timeState = rememberTimePickerState(
      initialHour = uiState.settings.reminderHour,
      initialMinute = uiState.settings.reminderMinute,
      is24Hour = true,
    )
    AlertDialog(
      onDismissRequest = { showTimePicker = false },
      containerColor = SurfaceCard,
      shape = RoundedCornerShape(24.dp),
      title = {
        Text(
          text = "Erinnerungszeit",
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary,
        )
      },
      text = {
        TimePicker(
          state = timeState,
          colors = TimePickerDefaults.colors(
            clockDialColor = SurfaceElevated,
            selectorColor = FlameOrange,
            containerColor = SurfaceCard,
            clockDialSelectedContentColor = ObsidianBg,
            clockDialUnselectedContentColor = TextPrimary,
            timeSelectorSelectedContainerColor = FlameSoftBg,
            timeSelectorUnselectedContainerColor = SurfaceElevated,
            timeSelectorSelectedContentColor = FlameGold,
            timeSelectorUnselectedContentColor = TextPrimary,
          ),
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onChangeReminderTime(timeState.hour, timeState.minute)
            showTimePicker = false
          },
        ) {
          Text("Speichern", color = FlameGold, fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showTimePicker = false }) {
          Text("Abbrechen", color = TextSecondary)
        }
      },
    )
  }
}

@Composable
private fun SectionLabel(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelLarge,
    color = TextMuted,
    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
  )
}

@Composable
private fun IconBadge(
  icon: ImageVector,
  tint: Color,
  background: Color,
) {
  Box(
    modifier = Modifier
      .size(36.dp)
      .clip(RoundedCornerShape(10.dp))
      .background(background),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = tint,
      modifier = Modifier.size(19.dp),
    )
  }
}
