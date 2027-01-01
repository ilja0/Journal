package com.iljas.journal.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.iljas.journal.ui.theme.FlameGold
import com.iljas.journal.ui.theme.FlameOrange
import com.iljas.journal.ui.theme.ObsidianBg
import com.iljas.journal.ui.theme.TextPrimary
import com.iljas.journal.ui.theme.TextSecondary

@Composable
fun BiometricLockScreen(
  onUnlockClick: () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(ObsidianBg)
      .padding(32.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier = Modifier
          .size(72.dp)
          .clip(CircleShape)
          .background(
            Brush.linearGradient(
              listOf(FlameOrange.copy(alpha = 0.25f), FlameGold.copy(alpha = 0.12f)),
            ),
          ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Lock,
          contentDescription = null,
          tint = FlameOrange,
          modifier = Modifier.size(34.dp),
        )
      }

      Text(
        text = "Journal gesperrt",
        style = MaterialTheme.typography.headlineMedium,
        color = TextPrimary,
      )

      Text(
        text = "Deine Einträge sind AES-256 verschlüsselt.",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )

      Spacer(modifier = Modifier.height(10.dp))

      Button(
        onClick = onUnlockClick,
        colors = ButtonDefaults.buttonColors(
          containerColor = FlameOrange,
          contentColor = ObsidianBg,
        ),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Fingerprint,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.size(8.dp))
        Text(
          text = "Entsperren",
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}
