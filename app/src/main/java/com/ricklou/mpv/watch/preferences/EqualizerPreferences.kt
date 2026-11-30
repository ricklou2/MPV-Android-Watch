package com.ricklou.mpv.watch.preferences

import com.ricklou.mpv.watch.preferences.preference.PreferenceStore

/** Standard 10-band equalizer frequencies (Hz), matching the reference app. */
val EQUALIZER_FREQUENCIES = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)

/** Built-in presets (dB levels per band), extracted from the closed-source NeoPlayer APK. */
val BUILTIN_EQUALIZER_PRESETS: LinkedHashMap<String, List<Int>> = linkedMapOf(
  "flat" to listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0),
  "dialog" to listOf(-4, -3, -2, 0, 3, 5, 5, 3, 1, -1),
  "cinema" to listOf(4, 3, 2, 0, -1, 0, 1, 2, 3, 4),
  "night" to listOf(-6, -5, -3, 1, 4, 5, 3, 0, -2, -4),
  "bass_boost" to listOf(6, 5, 4, 2, 0, -1, -2, -2, -1, 0),
  "clear_voice" to listOf(-3, -2, 0, 3, 5, 6, 4, 2, 0, -1),
  "headphones" to listOf(2, 1, 0, 0, 1, 2, 3, 2, 1, 0),
  "sports" to listOf(3, 3, 2, 1, 3, 4, 3, 2, 1, 0),
)

private val FLAT_LEVELS = BUILTIN_EQUALIZER_PRESETS.getValue("flat")

private fun List<Int>.toCsv() = joinToString(",")

private fun String.fromCsv(): List<Int> {
  val parsed = split(",").mapNotNull { it.trim().toIntOrNull() }
  return if (parsed.size == EQUALIZER_FREQUENCIES.size) parsed else FLAT_LEVELS
}

class EqualizerPreferences(
  preferenceStore: PreferenceStore,
) {
  val enabled = preferenceStore.getBoolean("audio_equalizer_enabled", false)

  val levels =
    preferenceStore.getObject(
      key = "audio_equalizer_levels",
      defaultValue = FLAT_LEVELS,
      serializer = { it.toCsv() },
      deserializer = { it.fromCsv() },
    )

  /** Custom presets: name -> 10 dB levels. */
  val customPresets =
    preferenceStore.getObject(
      key = "audio_equalizer_custom_presets",
      defaultValue = emptyMap<String, List<Int>>(),
      serializer = { map ->
        map.entries.joinToString(";") { (k, v) -> "$k:${v.toCsv()}" }
      },
      deserializer = { raw ->
        if (raw.isBlank()) return@getObject emptyMap()
        raw.split(";").mapNotNull { entry ->
          val idx = entry.indexOf(':')
          if (idx <= 0) return@mapNotNull null
          val name = entry.substring(0, idx)
          val levels = entry.substring(idx + 1).fromCsv()
          name to levels
        }.toMap()
      },
    )

  val selectedPreset = preferenceStore.getString("audio_equalizer_selected_preset", "flat")

  /** Pre-amp (master gain) in dB, -12 ~ +12, independent of presets. */
  val preamp = preferenceStore.getInt("audio_equalizer_preamp", 0)

  /** Channel balance -1.0 (full left) .. 0 (center) .. +1.0 (full right). */
}
