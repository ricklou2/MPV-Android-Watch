package com.ricklou.mpv.watch.ui.player.controls.components

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ricklou.mpv.watch.R
import com.ricklou.mpv.watch.ui.theme.spacing

/**
 * Dialog to jump to an absolute time position (hours/minutes/seconds).
 * Shown when tapping the position timer on the left of the seekbar.
 */
@Composable
fun SeekTimeDialog(
  onDismiss: () -> Unit,
  onSeek: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var hours by remember { mutableStateOf("") }
  var minutes by remember { mutableStateOf("") }
  var seconds by remember { mutableStateOf("") }

  fun confirm() {
    val h = hours.toIntOrNull() ?: 0
    val m = minutes.toIntOrNull() ?: 0
    val s = seconds.toIntOrNull() ?: 0
    val total = h * 3600 + m * 60 + s
    if (total > 0 || hours.isNotBlank() || minutes.isNotBlank() || seconds.isNotBlank()) {
      onSeek(total)
      onDismiss()
    } else {
      Toast.makeText(context, R.string.seek_dialog_invalid, Toast.LENGTH_SHORT).show()
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = modifier,
    title = { Text(stringResource(R.string.seek_dialog_title)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          OutlinedTextField(
            value = hours,
            onValueChange = { hours = it.filter(Char::isDigit).take(3) },
            label = { Text(stringResource(R.string.seek_dialog_hours)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
          Text(":")
          OutlinedTextField(
            value = minutes,
            onValueChange = { minutes = it.filter(Char::isDigit).take(2) },
            label = { Text(stringResource(R.string.seek_dialog_minutes)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
          Text(":")
          OutlinedTextField(
            value = seconds,
            onValueChange = { seconds = it.filter(Char::isDigit).take(2) },
            label = { Text(stringResource(R.string.seek_dialog_seconds)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
        }
      }
    },
    confirmButton = {
      TextButton(onClick = { confirm() }) {
        Text(stringResource(R.string.seek_dialog_go))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.generic_cancel))
      }
    },
  )
}
