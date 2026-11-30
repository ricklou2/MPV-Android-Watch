package com.ricklou.mpv.watch.preferences

import com.ricklou.mpv.watch.BuildConfig
import com.ricklou.mpv.watch.preferences.preference.PreferenceStore

class AdvancedPreferences(
  preferenceStore: PreferenceStore,
) {
  val mpvConfStorageUri = preferenceStore.getString("mpv_conf_storage_location_uri")
  val mpvConf = preferenceStore.getString("mpv.conf")
  val inputConf = preferenceStore.getString("input.conf")

  val verboseLogging = preferenceStore.getBoolean("verbose_logging", BuildConfig.BUILD_TYPE != "release")

  val enabledStatisticsPage = preferenceStore.getInt("enabled_stats_page", 0)

  val enableRecentlyPlayed = preferenceStore.getBoolean("enable_recently_played", true)
  /** Automatically play the last played video when the app opens. */
  val autoplayLastVideo = preferenceStore.getBoolean("autoplay_last_video", false)

  /** Kill all logs (default on). */
  val disableAllLogging = preferenceStore.getBoolean("disable_all_logging", true)
}
