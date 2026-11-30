package com.ricklou.mpv.watch.preferences

import com.ricklou.mpv.watch.preferences.preference.PreferenceStore
import com.ricklou.mpv.watch.preferences.preference.getEnum
import com.ricklou.mpv.watch.ui.player.Debanding

class DecoderPreferences(
  preferenceStore: PreferenceStore,
) {
  val profile = preferenceStore.getString("mpv_profile", "default")
  val tryHWDecoding = preferenceStore.getBoolean("try_hw_dec", true)

  /** Deinterlace interlaced sources (e.g. DVDs / TV captures); default on like VLC. */
  val deinterlace = preferenceStore.getBoolean("deinterlace", true)

  /** Resample video to match the display refresh rate (video-sync=display-resample). */
  val videoSyncDisplayResample = preferenceStore.getBoolean("video_sync_display_resample", false)
  val gpuNext = preferenceStore.getBoolean("gpu_next")
  val useVulkan = preferenceStore.getBoolean("use_vulkan", false)
  val useYUV420P = preferenceStore.getBoolean("use_yuv420p", false)

  val debanding = preferenceStore.getEnum("debanding", Debanding.None)
  val debandIterations = preferenceStore.getInt("deband_iterations", 1)
  val debandThreshold = preferenceStore.getInt("deband_threshold", 48)
  val debandRange = preferenceStore.getInt("deband_range", 16)
  val debandGrain = preferenceStore.getInt("deband_grain", 32)

  val brightnessFilter = preferenceStore.getInt("filter_brightness")
  val saturationFilter = preferenceStore.getInt("filter_saturation")
  val gammaFilter = preferenceStore.getInt("filter_gamma")
  val contrastFilter = preferenceStore.getInt("filter_contrast")
  val hueFilter = preferenceStore.getInt("filter_hue")
  val sharpnessFilter = preferenceStore.getInt("filter_sharpness")

  // Anime4K Preferences
  val enableAnime4K = preferenceStore.getBoolean("enable_anime4k", false)
  val anime4kMode = preferenceStore.getString("anime4k_mode", "OFF")
  val anime4kQuality = preferenceStore.getString("anime4k_quality", "FAST")
}
