package com.ricklou.mpv.watch.ui.preferences

import android.media.MediaCodecList
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ricklou.mpv.watch.R

/**
 * Lists the device's hardware / software decoders (closed-source parity:
 * overview card + format chips + filter tabs + codec list with max resolution).
 */
class CodecInfoActivity : ComponentActivity() {
  @OptIn(ExperimentalMaterial3Api::class)
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val decoders = remember { collectDecoders() }
      var filter by remember { mutableIntStateOf(0) } // 0 all, 1 video, 2 audio, 3 hw only
      val filtered =
        decoders.filter { d ->
          when (filter) {
            1 -> d.mime.startsWith("video/")
            2 -> d.mime.startsWith("audio/")
            3 -> d.isHardware
            else -> true
          }
        }

      Scaffold(
        topBar = {
          TopAppBar(
            title = {
              Text(
                text = stringResource(R.string.codec_page_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
              )
            },
            navigationIcon = {
              IconButton(onClick = { finish() }) {
                Icon(
                  Icons.AutoMirrored.Default.ArrowBack,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.secondary,
                )
              }
            },
          )
        },
      ) { padding ->
        LazyColumn(
          modifier = Modifier.fillMaxSize().padding(padding),
        ) {
          item {
            // Overview card
            Surface(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              tonalElevation = 2.dp,
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Text(
                  text = stringResource(R.string.codec_overview_title),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = stringResource(
                    R.string.codec_overview_count,
                    decoders.size,
                    decoders.count { it.isHardware },
                    decoders.count { !it.isHardware },
                  ),
                  style = MaterialTheme.typography.bodyMedium,
                  modifier = Modifier.padding(top = 4.dp),
                )
                val codecFormats = listOf("H.264/AVC", "H.265/HEVC", "AV1", "VP9", "AAC", "Opus")
                codecFormats.chunked(3).forEach { row ->
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    row.forEach { fmt ->
                      val supported =
                        decoders.any { d ->
                          d.mime.contains(
                            when (fmt) {
                              "H.264/AVC" -> "avc"
                              "H.265/HEVC" -> "hevc"
                              "AV1" -> "av01"
                              "VP9" -> "vp9"
                              "AAC" -> "mp4a"
                              else -> "opus"
                            },
                            ignoreCase = true,
                          )
                        }
                      val hw =
                        decoders.any { d ->
                          d.isHardware &&
                            d.mime.contains(
                              when (fmt) {
                                "H.264/AVC" -> "avc"
                                "H.265/HEVC" -> "hevc"
                                "AV1" -> "av01"
                                "VP9" -> "vp9"
                                "AAC" -> "mp4a"
                                else -> "opus"
                              },
                              ignoreCase = true,
                            )
                        }
                      Box(
                        modifier =
                          Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                              if (supported) {
                                if (hw) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.secondaryContainer
                              } else {
                                MaterialTheme.colorScheme.surfaceVariant
                              },
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                      ) {
                        Text(
                          text = if (hw) "$fmt HW" else if (supported) "$fmt SW" else fmt,
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = FontWeight.SemiBold,
                          modifier = Modifier.align(Alignment.Center),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
          item {
            // Filter tabs
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              listOf(
                R.string.codec_filter_all,
                R.string.codec_filter_video,
                R.string.codec_filter_audio,
                R.string.codec_filter_hw_only,
              ).forEachIndexed { index, res ->
                val selected = filter == index
                FilterChip(
                  selected = selected,
                  onClick = { filter = index },
                  label = { Text(stringResource(res)) },
                  colors = FilterChipDefaults.filterChipColors(
                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    labelColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                  ),
                  border = BorderStroke(
                    width = if (selected) 0.dp else 1.dp,
                    color = if (selected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant,
                  ),
                )
              }
            }
          }
          item {
            Text(
              text = stringResource(R.string.codec_available, filtered.size),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
          }
          if (filtered.isEmpty()) {
            item {
              Text(
                stringResource(R.string.pref_decoder_device_codecs_none),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.outline,
              )
            }
          } else {
            items(filtered, key = { it.name }) { info ->
              CodecRow(info)
              HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
              )
            }
          }
        }
      }
    }
  }
}

private data class CodecInfo(
  val name: String,
  val mime: String,
  val isHardware: Boolean,
  val maxWidth: Int,
  val maxHeight: Int,
)

private fun collectDecoders(): List<CodecInfo> {
  val result = mutableListOf<CodecInfo>()
  try {
    val codecs = MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos
    for (codec in codecs) {
      if (codec.isEncoder) continue
      var mime = ""
      try {
        mime = codec.supportedTypes.firstOrNull().orEmpty()
      } catch (_: Exception) {}
      if (mime.isBlank()) continue
      var isHw = false
      try {
        isHw = codec.isHardwareAccelerated
      } catch (_: Exception) {}
      var maxW = 0
      var maxH = 0
      try {
        if (mime.startsWith("video/")) {
          val caps = codec.getCapabilitiesForType(mime)
          val videoCaps = caps.videoCapabilities
          maxW = videoCaps.supportedWidths.upper
          maxH = videoCaps.supportedHeights.upper
        }
      } catch (_: Exception) {}
      result.add(CodecInfo(codec.name, mime, isHw, maxW, maxH))
    }
  } catch (_: Exception) {}
  result.sortBy { it.name.lowercase() }
  return result
}

@Composable
private fun CodecRow(info: CodecInfo) {
  Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
    Row(modifier = Modifier.fillMaxWidth()) {
      Text(
        text = info.name,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.weight(1f),
      )
      if (info.isHardware) {
        Text(
          text = stringResource(R.string.codec_hardware),
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
    Row(modifier = Modifier.fillMaxWidth()) {
      Text(
        text = info.mime,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.outline,
        modifier = Modifier.weight(1f),
      )
      if (info.maxWidth > 0) {
        Text(
          text = stringResource(R.string.codec_max_resolution, info.maxWidth, info.maxHeight),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.outline,
        )
      }
    }
  }
}
