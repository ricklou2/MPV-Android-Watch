package com.ricklou.mpv.watch.utils.audio

import `is`.xyz.mpv.MPVLib
import com.ricklou.mpv.watch.preferences.AudioChannels
import com.ricklou.mpv.watch.preferences.EQUALIZER_FREQUENCIES

/**
 * Central audio filter management.
 *
 * Channel panning (left/right/reversed) and the equalizer share mpv's `af` property, so they
 * must be combined into one filter chain. This mirrors how the reference app applies filters:
 * the equalizer uses a named lavfi chain `@mpvex_audio_equalizer:lavfi=[...]`.
 */
object AudioFilters {

  const val EQUALIZER_CHAIN_NAME = "mpvex_audio_equalizer"
  const val CHANNEL_CHAIN_NAME = "mpvex_audio_channel"

  /** Builds the named lavfi equalizer chain with optional pre-amp, e.g. @mpvex_audio_equalizer:lavfi=[volume=3dB,equalizer=f=31:t=q:w=1:g=0,...] */
  fun buildEqualizerChain(levels: List<Int>, preampDb: Int = 0): String {
    val filters = mutableListOf<String>()
    val preamp = preampDb.coerceIn(-12, 12)
    if (preamp != 0) {
      filters += "volume=${preamp}dB"
    }
    filters +=
      EQUALIZER_FREQUENCIES.mapIndexed { i, freq ->
        val gain = levels.getOrElse(i) { 0 }.coerceIn(-12, 12)
        "equalizer=f=$freq:t=q:w=1:g=$gain"
      }
    return "@$EQUALIZER_CHAIN_NAME:lavfi=[${filters.joinToString(",")}]"
  }

  /**
   * Applies the current channel mode and equalizer state to mpv.
   * `audio-channels` keeps its original semantics; `af` carries the combined pan + equalizer chain.
   */
  /**
   * Applies the current channel mode and equalizer state to mpv.
   * `audio-channels` keeps its original semantics; `af` carries the combined pan + equalizer chain.
   *
   * Pan syntax must be mpv-compatible: `pan=stereo:c0=...:c1=...` (no square brackets).
   * Coefficients are emitted as explicit decimals without parenthesised variables so the
   * expression always parses. Channel mode and balance are merged into a single pan chain.
   */
  fun apply(
    channel: AudioChannels,
    equalizerEnabled: Boolean = false,
    equalizerLevels: List<Int> = emptyList(),
    preampDb: Int = 0,
  ) {
    val channelsValue =
      when (channel) {
        AudioChannels.Auto -> "auto-safe"
        AudioChannels.AutoSafe -> "auto"
        AudioChannels.Mono -> "mono"
        AudioChannels.ReverseStereo -> "auto"
        else -> "stereo"
      }
    MPVLib.setPropertyString("audio-channels", channelsValue)

    // Build a 2x2 output matrix from channel mode, then overlay balance.
    var a00 = 1.0; var a01 = 0.0 // c0_out = a00*c0 + a01*c1
    var a10 = 0.0; var a11 = 1.0 // c1_out = a10*c0 + a11*c1
    when (channel) {
      AudioChannels.ReverseStereo -> {
        a00 = 0.0; a01 = 1.0; a10 = 1.0; a11 = 0.0
      }
      AudioChannels.LeftOnly -> {
        a00 = 1.0; a01 = 0.0; a10 = 1.0; a11 = 0.0
      }
      AudioChannels.RightOnly -> {
        a00 = 0.0; a01 = 1.0; a10 = 0.0; a11 = 1.0
      }
      else -> {}
    }

    val parts = mutableListOf<String>()
    val hasPan = a00 != 1.0 || a01 != 0.0 || a10 != 0.0 || a11 != 1.0
    if (hasPan) {
      // Use a named lavfi chain (same mechanism as the equalizer). The raw
      // `pan=stereo:c0=...` form is rejected by this mpv build and silently
      // keeps the old filter chain, which looked like "channel switch does
      // nothing". ffmpeg's pan filter uses `|` between channel maps.
      val c0 = "${fmt(a00)}*c0+${fmt(a01)}*c1"
      val c1 = "${fmt(a10)}*c0+${fmt(a11)}*c1"
      parts += "@$CHANNEL_CHAIN_NAME:lavfi=[pan=stereo|c0=$c0|c1=$c1]"
    }
    if (equalizerEnabled) {
      parts += buildEqualizerChain(equalizerLevels, preampDb)
    }
    MPVLib.setPropertyString("af", parts.joinToString(","))
  }

  private fun fmt(v: Double): String {
    val s = String.format(java.util.Locale.US, "%.4f", v)
    return s.trimEnd('0').trimEnd('.').ifEmpty { "0" }
  }
}
