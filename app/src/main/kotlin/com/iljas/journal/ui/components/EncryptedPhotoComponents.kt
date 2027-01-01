package com.iljas.journal.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.iljas.journal.ui.theme.DangerRed
import com.iljas.journal.ui.theme.SurfaceCard
import com.iljas.journal.ui.theme.SurfaceElevated
import com.iljas.journal.ui.theme.SurfaceHairline
import com.iljas.journal.ui.theme.TextMuted
import com.iljas.journal.ui.theme.TextPrimary

@Composable
fun EncryptedPhotoThumbnail(
  imageId: String,
  loadBitmap: suspend (String) -> Bitmap?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 12.dp,
) {
  var bitmap by remember(imageId) { mutableStateOf<Bitmap?>(null) }

  LaunchedEffect(imageId) {
    bitmap = loadBitmap(imageId)
  }

  val shape = RoundedCornerShape(cornerRadius)
  Box(
    modifier = modifier
      .clip(shape)
      .background(SurfaceElevated)
      .border(1.dp, SurfaceHairline, shape)
      .clickable { onClick() },
    contentAlignment = Alignment.Center,
  ) {
    val bmp = bitmap
    if (bmp != null) {
      Image(
        bitmap = bmp.asImageBitmap(),
        contentDescription = "Foto",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Icon(
        imageVector = Icons.Rounded.Image,
        contentDescription = null,
        tint = TextMuted,
        modifier = Modifier.size(22.dp),
      )
    }
  }
}

@Composable
fun FullScreenPhotoDialog(
  imageId: String,
  loadBitmap: suspend (String) -> Bitmap?,
  onDismiss: () -> Unit,
  onDelete: (() -> Unit)? = null,
) {
  var bitmap by remember(imageId) { mutableStateOf<Bitmap?>(null) }

  LaunchedEffect(imageId) {
    bitmap = loadBitmap(imageId)
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.95f))
        .clickable { onDismiss() },
    ) {
      val bmp = bitmap
      if (bmp != null) {
        Image(
          bitmap = bmp.asImageBitmap(),
          contentDescription = "Foto Vollbild",
          contentScale = ContentScale.Fit,
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 64.dp),
        )
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .statusBarsPadding()
          .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .clip(CircleShape)
            .background(SurfaceCard.copy(alpha = 0.85f)),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Schließen",
            tint = TextPrimary,
          )
        }

        if (onDelete != null) {
          IconButton(
            onClick = {
              onDelete()
              onDismiss()
            },
            modifier = Modifier
              .clip(CircleShape)
              .background(SurfaceCard.copy(alpha = 0.85f)),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = "Bild löschen",
              tint = DangerRed,
            )
          }
        }
      }
    }
  }
}
