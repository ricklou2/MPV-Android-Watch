package com.ricklou.mpv.watch.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * App icons drawn as ImageVectors (Material style) so no extra icon dependency is required.
 */
object AppIcons {

  /**
   * Graphic equalizer icon matching the closed-source app: five rounded-top bars,
   * tallest in the middle, symmetric (waveform style), bottom-aligned.
   */
  val GraphicEq: ImageVector by lazy {
    ImageVector.Builder(
      name = "GraphicEq",
      defaultWidth = 24.dp,
      defaultHeight = 24.dp,
      viewportWidth = 24f,
      viewportHeight = 24f,
    ).apply {
      path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 2.8f,
        strokeLineCap = StrokeCap.Round,
      ) {
        // Bottom-aligned symmetric bars: heights 7 / 11 / 15 / 11 / 7
        moveTo(4f, 20f)
        lineTo(4f, 13f)
        moveTo(8f, 20f)
        lineTo(8f, 9f)
        moveTo(12f, 20f)
        lineTo(12f, 5f)
        moveTo(16f, 20f)
        lineTo(16f, 9f)
        moveTo(20f, 20f)
        lineTo(20f, 13f)
      }
    }.build()
  }

  /** Open-with icon: square with an arrow out (Material OpenInNew style). */
  val OpenInNew: ImageVector by lazy {
    ImageVector.Builder(
      name = "OpenInNew",
      defaultWidth = 24.dp,
      defaultHeight = 24.dp,
      viewportWidth = 24f,
      viewportHeight = 24f,
    ).apply {
      path(fill = SolidColor(Color.Black)) {
        moveTo(19f, 19f)
        horizontalLineTo(5f)
        verticalLineTo(5f)
        horizontalLineToRelative(7f)
        verticalLineTo(3f)
        horizontalLineTo(5f)
        curveToRelative(-1.11f, 0f, -2f, 0.9f, -2f, 2f)
        verticalLineToRelative(14f)
        curveToRelative(0f, 1.1f, 0.89f, 2f, 2f, 2f)
        horizontalLineToRelative(14f)
        curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
        verticalLineToRelative(-7f)
        horizontalLineToRelative(-2f)
        verticalLineTo(19f)
        close()
        moveTo(14f, 3f)
        verticalLineToRelative(2f)
        horizontalLineToRelative(3.59f)
        lineToRelative(-9.83f, 9.83f)
        lineToRelative(1.41f, 1.41f)
        lineTo(19f, 6.41f)
        verticalLineTo(10f)
        horizontalLineToRelative(2f)
        verticalLineTo(3f)
        horizontalLineTo(14f)
        close()
      }
    }.build()
  }
}
