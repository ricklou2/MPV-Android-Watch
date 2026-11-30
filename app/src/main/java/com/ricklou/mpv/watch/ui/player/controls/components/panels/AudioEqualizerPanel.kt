@file:Suppress("ktlint:standard:no-wildcard-imports")

package com.ricklou.mpv.watch.ui.player.controls.components.panels

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import com.ricklou.mpv.watch.preferences.preference.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ricklou.mpv.watch.R
import com.ricklou.mpv.watch.preferences.AudioPreferences
import com.ricklou.mpv.watch.preferences.BUILTIN_EQUALIZER_PRESETS
import com.ricklou.mpv.watch.preferences.EQUALIZER_FREQUENCIES
import com.ricklou.mpv.watch.preferences.EqualizerPreferences
import com.ricklou.mpv.watch.ui.theme.spacing
import com.ricklou.mpv.watch.utils.audio.AudioFilters
import kotlin.math.roundToInt
import org.koin.compose.koinInject

private const val MIN_DB = -12
private const val MAX_DB = 12

@Composable
fun AudioEqualizerPanel(
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val equalizerPreferences = koinInject<EqualizerPreferences>()
  val audioPreferences = koinInject<AudioPreferences>()

  val enabled by equalizerPreferences.enabled.collectAsState()
  val levels by equalizerPreferences.levels.collectAsState()
  val customPresets by equalizerPreferences.customPresets.collectAsState()
  val selectedPreset by equalizerPreferences.selectedPreset.collectAsState()
  val preamp by equalizerPreferences.preamp.collectAsState()
  // Apply to mpv whenever enabled state, levels or preamp change.
  LaunchedEffect(enabled, levels, preamp) {
    AudioFilters.apply(audioPreferences.audioChannels.get(), enabled, levels, preamp)
  }

  DraggablePanel(
    modifier = modifier,
    header = {
      AudioEqualizerCardTitle(onClose = onDismissRequest)
    },
  ) {
    AudioEqualizerContent(
      enabled = enabled,
      onEnabledChange = { equalizerPreferences.enabled.set(it) },
      levels = levels,
      onLevelsChange = { equalizerPreferences.levels.set(it) },
      customPresets = customPresets,
      onCustomPresetsChange = { equalizerPreferences.customPresets.set(it) },
      selectedPreset = selectedPreset,
      onSelectedPresetChange = { equalizerPreferences.selectedPreset.set(it) },
      preamp = preamp,
      onPreampChange = { equalizerPreferences.preamp.set(it) },
    )
  }
}

@Composable
fun AudioEqualizerCardTitle(
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = MaterialTheme.spacing.medium)
      .padding(top = MaterialTheme.spacing.small),
  ) {
    Text(
      stringResource(R.string.player_audio_equalizer_title),
      style = MaterialTheme.typography.titleLarge,
    )
    Spacer(Modifier.weight(1f))
    IconButton(onClick = onClose) {
      Icon(Icons.Default.Close, null, modifier = Modifier.size(32.dp))
    }
  }
}

@Composable
private fun AudioEqualizerContent(
  enabled: Boolean,
  onEnabledChange: (Boolean) -> Unit,
  levels: List<Int>,
  onLevelsChange: (List<Int>) -> Unit,
  customPresets: Map<String, List<Int>>,
  onCustomPresetsChange: (Map<String, List<Int>>) -> Unit,
  selectedPreset: String,
  onSelectedPresetChange: (String) -> Unit,
  preamp: Int,
  onPreampChange: (Int) -> Unit,
) {
  var saveDialogShown by rememberSaveable { mutableStateOf(false) }
  var presetName by rememberSaveable { mutableStateOf("") }
  var deleteDialogShown by rememberSaveable { mutableStateOf(false) }
  var bandInputIndex by rememberSaveable { mutableStateOf(-1) }
  var bandInputText by rememberSaveable { mutableStateOf("") }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(MaterialTheme.spacing.medium),
    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
  ) {
    // ===== 启用开关 =====
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = MaterialTheme.spacing.small),
    ) {
      Text(
        text = stringResource(R.string.audio_equalizer_enabled),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.weight(1f),
      )
      Switch(checked = enabled, onCheckedChange = onEnabledChange)
    }

    // ===== 前置放大 =====
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(
        text = stringResource(R.string.audio_equalizer_preamp),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.weight(1f),
      )
      Slider(
        value = preamp.toFloat(),
        onValueChange = { onPreampChange(it.roundToInt().coerceIn(MIN_DB, MAX_DB)) },
        valueRange = MIN_DB.toFloat()..MAX_DB.toFloat(),
        steps = (MAX_DB - MIN_DB) * 2 - 1,
        modifier = Modifier.weight(2f),
      )
      TextButton(
        onClick = {
          bandInputIndex = -2 // sentinel: preamp input
          bandInputText = preamp.toString()
        },
      ) {
        Text(text = if (preamp > 0) "+$preamp" else preamp.toString())
      }
    }

    // ===== 内置预设 =====
    Text(
      text = stringResource(R.string.audio_equalizer_presets_title),
      style = MaterialTheme.typography.titleMedium,
      modifier = Modifier.padding(top = MaterialTheme.spacing.small),
    )
    Row(
      horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(vertical = MaterialTheme.spacing.small),
    ) {
      BUILTIN_EQUALIZER_PRESETS.keys.forEach { key ->
        val label =
          when (key) {
            "flat" -> stringResource(R.string.audio_equalizer_preset_flat)
            "dialog" -> stringResource(R.string.audio_equalizer_preset_dialog)
            "cinema" -> stringResource(R.string.audio_equalizer_preset_cinema)
            "night" -> stringResource(R.string.audio_equalizer_preset_night)
            "bass_boost" -> stringResource(R.string.audio_equalizer_preset_bass_boost)
            "clear_voice" -> stringResource(R.string.audio_equalizer_preset_clear_voice)
            "headphones" -> stringResource(R.string.audio_equalizer_preset_headphones)
            "sports" -> stringResource(R.string.audio_equalizer_preset_sports)
            else -> key
          }
        FilterChip(
          selected = selectedPreset == key,
          onClick = {
            onSelectedPresetChange(key)
            onLevelsChange(BUILTIN_EQUALIZER_PRESETS.getValue(key))
          },
          label = { Text(label) },
        )
      }
    }

    // ===== 自定义预设 =====
    Text(
      text = stringResource(R.string.audio_equalizer_custom_title),
      style = MaterialTheme.typography.titleMedium,
    )
    Row(
      horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(vertical = MaterialTheme.spacing.small),
    ) {
      customPresets.forEach { (name, presetLevels) ->
        FilterChip(
          selected = selectedPreset == name,
          onClick = {
            onSelectedPresetChange(name)
            onLevelsChange(presetLevels)
          },
          label = { Text(name) },
        )
      }
      if (customPresets.isEmpty()) {
        Text(
          text = stringResource(R.string.audio_equalizer_custom_empty),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = MaterialTheme.spacing.small),
        )
      }
    }

    // ===== 频段滑块 =====
    Text(
      text = stringResource(R.string.audio_equalizer_bands_title),
      style = MaterialTheme.typography.titleMedium,
      modifier = Modifier.padding(top = MaterialTheme.spacing.small),
    )
    EQUALIZER_FREQUENCIES.forEachIndexed { index, frequency ->
      val db = levels.getOrElse(index) { 0 }.coerceIn(MIN_DB, MAX_DB)
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = frequencyLabel(frequency),
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.width(56.dp),
        )
        Slider(
          value = db.toFloat(),
          onValueChange = { newDb ->
            val updated = levels.toMutableList()
            while (updated.size < EQUALIZER_FREQUENCIES.size) updated.add(0)
            updated[index] = newDb.roundToInt().coerceIn(MIN_DB, MAX_DB)
            onLevelsChange(updated)
          },
          valueRange = MIN_DB.toFloat()..MAX_DB.toFloat(),
          steps = (MAX_DB - MIN_DB) * 2 - 1,
          modifier = Modifier.weight(1f),
        )
        TextButton(
          onClick = {
            bandInputIndex = index
            bandInputText = db.toString()
          },
        ) {
          Text(text = if (db > 0) "+$db" else db.toString())
        }
      }
    }

    // ===== 底部操作 =====
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = MaterialTheme.spacing.medium),
    ) {
      Button(onClick = { saveDialogShown = true }) {
        Text(text = stringResource(R.string.audio_equalizer_save_current))
      }
      TextButton(onClick = { onLevelsChange(BUILTIN_EQUALIZER_PRESETS.getValue("flat")) }) {
        Text(text = stringResource(R.string.audio_equalizer_reset))
      }
      if (customPresets.containsKey(selectedPreset)) {
        TextButton(onClick = { deleteDialogShown = true }) {
          Text(text = stringResource(R.string.audio_equalizer_delete_preset))
        }
      }
    }
  }

  // ===== 保存自定义预设对话框 =====
  if (saveDialogShown) {
    AlertDialog(
      onDismissRequest = { saveDialogShown = false },
      title = { Text(stringResource(R.string.audio_equalizer_save_preset_title)) },
      text = {
        OutlinedTextField(
          value = presetName,
          onValueChange = { presetName = it },
          label = { Text(stringResource(R.string.audio_equalizer_preset_name_hint)) },
          singleLine = true,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            val name = presetName.trim()
            if (name.isNotEmpty()) {
              val updated = customPresets.toMutableMap()
              updated[name] = levels.toList()
              onCustomPresetsChange(updated)
              onSelectedPresetChange(name)
              presetName = ""
              saveDialogShown = false
            }
          },
        ) {
          Text(stringResource(R.string.audio_equalizer_save))
        }
      },
      dismissButton = {
        TextButton(onClick = { saveDialogShown = false }) {
          Text(stringResource(R.string.cancel))
        }
      },
    )
  }

  // ===== 删除自定义预设对话框 =====
  if (deleteDialogShown) {
    AlertDialog(
      onDismissRequest = { deleteDialogShown = false },
      title = { Text(stringResource(R.string.audio_equalizer_delete_preset_title)) },
      text = { Text(stringResource(R.string.audio_equalizer_delete_preset_message)) },
      confirmButton = {
        TextButton(
          onClick = {
            val updated = customPresets.toMutableMap()
            updated.remove(selectedPreset)
            onCustomPresetsChange(updated)
            onSelectedPresetChange("flat")
            onLevelsChange(BUILTIN_EQUALIZER_PRESETS.getValue("flat"))
            deleteDialogShown = false
          },
        ) {
          Text(stringResource(R.string.audio_equalizer_delete_preset))
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteDialogShown = false }) {
          Text(stringResource(R.string.cancel))
        }
      },
    )
  }

  // ===== 频段 dB 数值输入对话框（-2 为前置放大） =====
  if (bandInputIndex >= 0 || bandInputIndex == -2) {
    AlertDialog(
      onDismissRequest = { bandInputIndex = -1 },
      title = {
        if (bandInputIndex == -2) {
          Text(stringResource(R.string.audio_equalizer_preamp_input_title))
        } else {
          Text(
            stringResource(
              R.string.audio_equalizer_band_input_title,
              frequencyLabel(EQUALIZER_FREQUENCIES[bandInputIndex]),
            ),
          )
        }
      },
      text = {
        Column {
          OutlinedTextField(
            value = bandInputText,
            onValueChange = { bandInputText = it.filter { ch -> ch.isDigit() || ch == '-' } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            label = { Text(stringResource(R.string.audio_equalizer_band_input_range)) },
          )
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            val db = bandInputText.toIntOrNull()?.coerceIn(MIN_DB, MAX_DB)
            if (db != null) {
              if (bandInputIndex == -2) {
                onPreampChange(db)
              } else {
                val updated = levels.toMutableList()
                while (updated.size < EQUALIZER_FREQUENCIES.size) updated.add(0)
                updated[bandInputIndex] = db
                onLevelsChange(updated)
              }
            }
            bandInputIndex = -1
          },
        ) {
          Text(stringResource(R.string.audio_equalizer_save))
        }
      },
      dismissButton = {
        TextButton(onClick = { bandInputIndex = -1 }) {
          Text(stringResource(R.string.cancel))
        }
      },
    )
  }
}

@Composable
private fun frequencyLabel(frequency: Int): String {
  return if (frequency >= 1000) {
    val khz = frequency / 1000.0
    val formatted = if (khz == khz.toInt().toDouble()) khz.toInt().toString() else khz.toString()
    stringResource(R.string.audio_equalizer_band_format_khz, formatted)
  } else {
    stringResource(R.string.audio_equalizer_band_format_hz, frequency)
  }
}
