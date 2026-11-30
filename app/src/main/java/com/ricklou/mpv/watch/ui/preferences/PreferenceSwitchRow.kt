package com.ricklou.mpv.watch.ui.preferences

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Plain Material3 switch row used inside folder screens.
 * Intentionally avoids zhanghai SwitchPreference (which requires its
 * preference container) to prevent blank-screen issues.
 */
@Composable
fun PreferenceSwitchRow(
  title: String,
  value: Boolean,
  onValueChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  summary: String? = null,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .clickable { onValueChange(!value) }
        .padding(vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(text = title, style = MaterialTheme.typography.bodyLarge)
      if (summary != null) {
        Text(
          text = summary,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.outline,
        )
      }
    }
    Spacer(modifier = Modifier.width(8.dp))
    Switch(checked = value, onCheckedChange = onValueChange)
  }
}
