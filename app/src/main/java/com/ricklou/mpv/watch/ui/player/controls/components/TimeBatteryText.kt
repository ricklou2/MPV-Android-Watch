package com.ricklou.mpv.watch.ui.player.controls.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Second line under the media title: current time (HH:mm) and battery percentage,
 * e.g. "14:32 · 85%". Updates every minute and on battery changes.
 */
@Composable
fun TimeBatteryText(
  color: Color,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var timeText by remember { mutableStateOf("") }
  var batteryText by remember { mutableStateOf("") }

  DisposableEffect(Unit) {
    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    fun update() {
      timeText = timeFormat.format(Date())
      val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
      val capacity = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
      batteryText = if (capacity != null && capacity >= 0) "$capacity%" else ""
    }

    val receiver =
      object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
          update()
        }
      }
    update()
    val filter =
      IntentFilter().apply {
        addAction(Intent.ACTION_TIME_TICK)
        addAction(Intent.ACTION_TIME_CHANGED)
        addAction(Intent.ACTION_TIMEZONE_CHANGED)
        addAction(Intent.ACTION_BATTERY_CHANGED)
      }
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
      context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
    } else {
      context.registerReceiver(receiver, filter)
    }
    onDispose { runCatching { context.unregisterReceiver(receiver) } }
  }

  Text(
    text = if (batteryText.isNotBlank()) "$timeText · $batteryText" else timeText,
    style = MaterialTheme.typography.labelSmall,
    maxLines = 1,
    overflow = TextOverflow.Clip,
    color = color,
    modifier = modifier,
  )
}
