package com.ricklou.mpv.watch.ui.preferences

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.ricklou.mpv.watch.preferences.SeekbarStyle
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Slider
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.ricklou.mpv.watch.R
import com.ricklou.mpv.watch.preferences.PlayerPreferences
import com.ricklou.mpv.watch.preferences.preference.collectAsState
import com.ricklou.mpv.watch.presentation.Screen
import com.ricklou.mpv.watch.ui.player.PlayerOrientation
import com.ricklou.mpv.watch.ui.player.controls.components.sheets.toFixed
import com.ricklou.mpv.watch.ui.utils.LocalBackStack
import kotlinx.serialization.Serializable
import me.zhanghai.compose.preference.ListPreference
import me.zhanghai.compose.preference.ProvidePreferenceLocals
import me.zhanghai.compose.preference.SliderPreference
import me.zhanghai.compose.preference.TextFieldPreference
import me.zhanghai.compose.preference.SwitchPreference
import org.koin.compose.koinInject
import kotlin.math.roundToInt

@Serializable
object PlayerPreferencesScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val backstack = LocalBackStack.current
    val context = LocalContext.current
    val preferences = koinInject<PlayerPreferences>()
    Scaffold(
      topBar = {
        TopAppBar(
          title = { 
            Text(
              text = stringResource(id = R.string.pref_player),
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.primary,
            ) 
          },
          navigationIcon = {
            IconButton(onClick = backstack::removeLastOrNull) {
              Icon(
                Icons.AutoMirrored.Outlined.ArrowBack, 
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
              )
            }
          },
        )
      },
    ) { padding ->
      ProvidePreferenceLocals {
        LazyColumn(
          modifier =
            Modifier
              .fillMaxSize()
              .padding(padding),
        ) {
          // General Section
          item {
            PreferenceSectionHeader(title = stringResource(R.string.general))
          }
          
          item {
            PreferenceCard {
              val orientation by preferences.orientation.collectAsState()
              ListPreference(
                value = orientation,
                onValueChange = preferences.orientation::set,
                values = PlayerOrientation.entries,
                valueToText = { AnnotatedString(context.getString(it.titleRes)) },
                title = { Text(text = stringResource(id = R.string.pref_player_orientation)) },
                summary = { 
                  Text(
                    text = stringResource(id = orientation.titleRes),
                    color = MaterialTheme.colorScheme.outline,
                  ) 
                },
              )
              
              PreferenceDivider()
              
              val savePositionOnQuit by preferences.savePositionOnQuit.collectAsState()
              SwitchPreference(
                value = savePositionOnQuit,
                onValueChange = preferences.savePositionOnQuit::set,
                title = { Text(stringResource(R.string.pref_player_save_position_on_quit)) },
              )
              
              PreferenceDivider()
              
              val closeAfterEndOfVideo by preferences.closeAfterReachingEndOfVideo.collectAsState()
              SwitchPreference(
                value = closeAfterEndOfVideo,
                onValueChange = preferences.closeAfterReachingEndOfVideo::set,
                title = { Text(stringResource(id = R.string.pref_player_close_after_eof)) },
              )
              
              PreferenceDivider()
              
              val autoplayNextVideo by preferences.autoplayNextVideo.collectAsState()
              SwitchPreference(
                value = autoplayNextVideo,
                onValueChange = preferences.autoplayNextVideo::set,
                title = { Text(text = stringResource(R.string.pref_autoplay_next_video_title)) },
                summary = {
                  Text(
                    text = if (autoplayNextVideo)
                      stringResource(R.string.pref_autoplay_next_summary_on)
                    else
                      stringResource(R.string.pref_autoplay_next_summary_off),
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
              )
              
              PreferenceDivider()
              
              val playlistMode by preferences.playlistMode.collectAsState()
              SwitchPreference(
                value = playlistMode,
                onValueChange = preferences.playlistMode::set,
                title = { Text(text = stringResource(R.string.pref_autoplay_title)) },
                summary = {
                  Text(
                    text = if (playlistMode)
                      stringResource(R.string.pref_playlist_mode_summary_on)
                    else
                      stringResource(R.string.pref_playlist_mode_summary_off),
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
              )
              
              PreferenceDivider()

              val rememberBrightness by preferences.rememberBrightness.collectAsState()
              SwitchPreference(
                value = rememberBrightness,
                onValueChange = preferences.rememberBrightness::set,
                title = { Text(text = stringResource(R.string.pref_player_remember_brightness)) },
              )

              PreferenceDivider()

              val autoPiPOnNavigation by preferences.autoPiPOnNavigation.collectAsState()
              SwitchPreference(
                value = autoPiPOnNavigation,
                onValueChange = preferences.autoPiPOnNavigation::set,
                title = { Text(stringResource(R.string.auto_picture_in_picture)) },
                summary = {
                  Text(
                    text = stringResource(R.string.pref_auto_pip_summary),
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
              )

              PreferenceDivider()

              val keepScreenOnWhenPaused by preferences.keepScreenOnWhenPaused.collectAsState()
              SwitchPreference(
                value = keepScreenOnWhenPaused,
                onValueChange = preferences.keepScreenOnWhenPaused::set,
                title = { Text(stringResource(R.string.keep_screen_on)) },
                summary = {
                  Text(
                    text = if (keepScreenOnWhenPaused)
                      stringResource(R.string.pref_keep_screen_summary_on)
                    else
                      stringResource(R.string.pref_keep_screen_summary_off),
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
              )
              
              PreferenceDivider()
              
              val resumeAfterUnlock by preferences.resumeAfterUnlock.collectAsState()
              SwitchPreference(
                value = resumeAfterUnlock,
                onValueChange = preferences.resumeAfterUnlock::set,
                title = { Text(stringResource(R.string.pref_player_resume_after_unlock_title)) },
                summary = {
                  Text(
                    text = if (resumeAfterUnlock)
                      stringResource(R.string.pref_player_resume_after_unlock_on)
                    else
                      stringResource(R.string.pref_player_resume_after_unlock_off),
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
              )
            }
          }
          // Seeking Section
          item {
            PreferenceSectionHeader(title = stringResource(R.string.pref_player_seeking_title))
          }
          
          item {
            PreferenceCard {
              val showDoubleTapOvals by preferences.showDoubleTapOvals.collectAsState()
              SwitchPreference(
                value = showDoubleTapOvals,
                onValueChange = preferences.showDoubleTapOvals::set,
                title = { Text(stringResource(R.string.show_splash_ovals_on_double_tap_to_seek)) },
              )
              
              PreferenceDivider()
              
              val showSeekTimeWhileSeeking by preferences.showSeekTimeWhileSeeking.collectAsState()
              SwitchPreference(
                value = showSeekTimeWhileSeeking,
                onValueChange = preferences.showSeekTimeWhileSeeking::set,
                title = { Text(stringResource(R.string.show_time_on_double_tap_to_seek)) },
              )
              
              PreferenceDivider()
              
              val usePreciseSeeking by preferences.usePreciseSeeking.collectAsState()
              SwitchPreference(
                value = usePreciseSeeking,
                onValueChange = preferences.usePreciseSeeking::set,
                title = { Text(stringResource(R.string.pref_player_use_precise_seeking)) },
              )
              
              PreferenceDivider()
              
              val customSkipDuration by preferences.customSkipDuration.collectAsState()
              SliderPreference(
                value = customSkipDuration.toFloat(),
                onValueChange = { preferences.customSkipDuration.set(it.roundToInt()) },
                title = { Text(stringResource(R.string.pref_player_custom_skip_duration_title)) },
                valueRange = 5f..180f,
                summary = {
                   val summaryText = stringResource(R.string.pref_player_custom_skip_duration_summary)
                   Text(
                     "$summaryText ($customSkipDuration s)",
                     color = MaterialTheme.colorScheme.outline,
                   )
                },
                onSliderValueChange = { preferences.customSkipDuration.set(it.roundToInt()) },
                sliderValue = customSkipDuration.toFloat(),
              )
            }
          }
          // Display Section
          item {
            PreferenceSectionHeader(title = stringResource(R.string.pref_player_display))
          }
          
          item {
            PreferenceCard {
              val showSystemStatusBar by preferences.showSystemStatusBar.collectAsState()
              SwitchPreference(
                value = showSystemStatusBar,
                onValueChange = preferences.showSystemStatusBar::set,
                title = { Text(stringResource(R.string.pref_player_display_show_status_bar)) },
              )

              PreferenceDivider()

              val showSystemNavigationBar by preferences.showSystemNavigationBar.collectAsState()
              SwitchPreference(
                value = showSystemNavigationBar,
                onValueChange = preferences.showSystemNavigationBar::set,
                title = { Text(stringResource(R.string.show_navigation_bar_with_controls)) },
              )
              
              PreferenceDivider()
              
              val reduceMotion by preferences.reduceMotion.collectAsState()
              SwitchPreference(
                value = reduceMotion,
                onValueChange = preferences.reduceMotion::set,
                title = { Text(stringResource(R.string.pref_player_display_reduce_player_animation)) },
              )

            }
          }

          // Cache Section (closed-source parity)
          item {
            PreferenceSectionHeader(title = stringResource(R.string.pref_player_cache_title))
          }

          item {
            PreferenceCard {
              val cacheEnabled by preferences.cacheEnabled.collectAsState()
              SwitchPreference(
                value = cacheEnabled,
                onValueChange = preferences.cacheEnabled::set,
                title = { Text(stringResource(R.string.pref_player_cache_title)) },
                summary = {
                  Text(
                    stringResource(R.string.pref_player_cache_summary),
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
              )

              if (cacheEnabled) {
                PreferenceDivider()

                // Cache size — closed-source fixed tiers (default 300MB).
                val cacheSizeOptions = listOf(64, 128, 300, 500, 1024, 1536, 2048, 3072, 4096, 6144, 8192, 12288, 16384, 20480)
                val cacheSize by preferences.cacheSize.collectAsState()
                ListPreference(
                  value = cacheSize,
                  onValueChange = { preferences.cacheSize.set(it) },
                  values = cacheSizeOptions,
                  valueToText = {
                    AnnotatedString(
                      if (it >= 1024) "%.1fGB".format(java.util.Locale.US, it / 1024f)
                      else "${it}MB",
                    )
                  },
                  title = { Text(stringResource(R.string.pref_player_cache_size_title)) },
                  summary = {
                    Text(
                      stringResource(
                        R.string.pref_player_cache_size_summary,
                        if (cacheSize >= 1024) "%.1fGB".format(java.util.Locale.US, cacheSize / 1024f)
                        else "${cacheSize}MB",
                      ),
                      color = MaterialTheme.colorScheme.outline,
                    )
                  },
                )

                PreferenceDivider()

                // Cache duration — closed-source fixed tiers (0 = auto, default 5 min).
                val cacheDurationOptions = listOf(0, 2, 5, 10, 15, 30, 60, 120, 300, 600, 1800, 3600)
                val cacheDuration by preferences.cacheDuration.collectAsState()
                ListPreference(
                  value = cacheDuration,
                  onValueChange = { preferences.cacheDuration.set(it) },
                  values = cacheDurationOptions,
                  valueToText = {
                    val s =
                      when {
                        it <= 0 -> stringResource(R.string.pref_player_cache_duration_auto)
                        it < 60 -> stringResource(R.string.pref_player_cache_duration_value_sec, it)
                        it % 3600 == 0 -> stringResource(R.string.pref_player_cache_duration_value_hr, it / 3600)
                        it % 60 == 0 -> stringResource(R.string.pref_player_cache_duration_value_min, it / 60)
                        else -> stringResource(R.string.pref_player_cache_duration_value_sec, it)
                      }
                    AnnotatedString(s)
                  },
                  title = { Text(stringResource(R.string.pref_player_cache_duration_title)) },
                  summary = {
                    val durationText =
                      when {
                        cacheDuration <= 0 -> stringResource(R.string.pref_player_cache_duration_auto)
                        cacheDuration < 60 -> stringResource(R.string.pref_player_cache_duration_value_sec, cacheDuration)
                        cacheDuration % 3600 == 0 -> stringResource(R.string.pref_player_cache_duration_value_hr, cacheDuration / 3600)
                        cacheDuration % 60 == 0 -> stringResource(R.string.pref_player_cache_duration_value_min, cacheDuration / 60)
                        else -> stringResource(R.string.pref_player_cache_duration_value_sec, cacheDuration)
                      }
                    Text(
                      stringResource(R.string.pref_player_cache_duration_summary, durationText),
                      color = MaterialTheme.colorScheme.outline,
                    )
                  },
                )
              }
            }
          }
        }
      }
    }
  }
}
