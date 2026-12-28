package com.northfield.winde6b.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.northfield.winde6b.R
import com.northfield.winde6b.domain.AviationMath
import com.northfield.winde6b.domain.CrosswindAdvisory
import com.northfield.winde6b.domain.CrosswindResult
import com.northfield.winde6b.ui.theme.AvionicsAmberGlow
import com.northfield.winde6b.ui.theme.CautionAmber
import com.northfield.winde6b.ui.theme.JetBrainsMonoFamily
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun RunwayCompassCanvas(
    result: CrosswindResult,
    windDirDeg: Double,
    onRotateWindDirection: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val textMeasurer = rememberTextMeasurer()
    var lastDetent by remember { mutableIntStateOf(windDirDeg.roundToInt() / 5) }

    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
    val ringColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val outlineColor = MaterialTheme.colorScheme.outline
    val onSurface = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val cardinalColor = MaterialTheme.colorScheme.primary
    val aircraftColor = MaterialTheme.colorScheme.secondary
    val statusColor = when (result.advisory) {
        CrosswindAdvisory.SAFE -> MaterialTheme.colorScheme.tertiary
        CrosswindAdvisory.CAUTION -> CautionAmber
        CrosswindAdvisory.LIMIT -> MaterialTheme.colorScheme.error
    }
    val a11yDescription = stringResource(
        R.string.a11y_runway_canvas,
        result.runwayNumber,
        abs(result.crosswindKt).roundToInt(),
        abs(result.headwindKt).roundToInt(),
    )

    Box(
        modifier = modifier
            .size(236.dp)
            .testTag("canvas_runway_compass")
            .semantics { contentDescription = a11yDescription },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = change.position.x - cx
                        val dy = change.position.y - cy
                        val dist = kotlin.math.hypot(dx.toDouble(), dy.toDouble())
                        val outerRadius = min(size.width, size.height) / 2f
                        if (dist in (outerRadius * 0.32)..(outerRadius * 1.05)) {
                            change.consume()
                            val angleRad = atan2(dy.toDouble(), dx.toDouble())
                            val bearing = ((angleRad * 180.0 / PI) + 90.0 + 360.0) % 360.0
                            val rounded = AviationMath.normalizeHeading(bearing)
                            val detent = rounded / 5
                            if (detent != lastDetent) {
                                lastDetent = detent
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onRotateWindDirection(rounded.toDouble())
                        }
                    }
                },
        ) {
            val radius = min(size.width, size.height) / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = radius * 0.96f
            val innerR = radius * 0.78f

            drawCircle(color = ringColor, radius = outerR, center = center)
            drawCircle(color = surfaceColor, radius = innerR, center = center)
            drawCircle(
                color = statusColor.copy(alpha = 0.7f),
                radius = innerR,
                center = center,
                style = Stroke(width = 2.dp.toPx()),
            )
            drawCircle(
                color = outlineColor,
                radius = outerR,
                center = center,
                style = Stroke(width = 1.5.dp.toPx()),
            )

            // 360 compass ticks (North up)
            for (deg in 0 until 360 step 10) {
                val rad = Math.toRadians((deg - 90).toDouble())
                val isCardinal = deg % 90 == 0
                val isMajor = deg % 30 == 0
                val tickIn = if (isMajor) innerR + 3f else outerR - (outerR - innerR) * 0.42f
                drawLine(
                    color = if (isCardinal) cardinalColor else mutedColor.copy(alpha = 0.65f),
                    start = Offset(center.x + tickIn * cos(rad).toFloat(), center.y + tickIn * sin(rad).toFloat()),
                    end = Offset(
                        center.x + (outerR - 2f) * cos(rad).toFloat(),
                        center.y + (outerR - 2f) * sin(rad).toFloat(),
                    ),
                    strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                )
                if (isMajor) {
                    val lbl = when (deg) {
                        0 -> "N"
                        90 -> "E"
                        180 -> "S"
                        270 -> "W"
                        else -> (deg / 10).toString()
                    }
                    val layout = textMeasurer.measure(
                        text = lbl,
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            fontFeatureSettings = "tnum",
                            color = if (isCardinal) cardinalColor else onSurface,
                        ),
                    )
                    val lr = (innerR + outerR) * 0.5f
                    drawText(
                        layout,
                        topLeft = Offset(
                            center.x + lr * cos(rad).toFloat() - layout.size.width / 2f,
                            center.y + lr * sin(rad).toFloat() - layout.size.height / 2f,
                        ),
                    )
                }
            }

            // Runway strip oriented to runwayHeadingDeg
            rotate(degrees = result.runwayHeadingDeg.toFloat(), pivot = center) {
                val rwyW = 34.dp.toPx()
                val rwyH = innerR * 1.48f
                drawRoundRect(
                    color = Color(0xFF232C3B),
                    topLeft = Offset(center.x - rwyW / 2f, center.y - rwyH / 2f),
                    size = Size(rwyW, rwyH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                )
                // Centerline dashes
                var dashY = center.y - rwyH / 2f + 24.dp.toPx()
                while (dashY < center.y + rwyH / 2f - 28.dp.toPx()) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.75f),
                        start = Offset(center.x, dashY),
                        end = Offset(center.x, dashY + 8.dp.toPx()),
                        strokeWidth = 2.dp.toPx(),
                    )
                    dashY += 14.dp.toPx()
                }
                // Runway threshold numbers
                val rwyLabel = result.runwayNumber.toString().padStart(2, '0')
                val recipLabel = result.reciprocalRunwayNumber.toString().padStart(2, '0')
                val topNum = textMeasurer.measure(
                    text = recipLabel,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        fontFeatureSettings = "tnum",
                        color = Color.White,
                    ),
                )
                val botNum = textMeasurer.measure(
                    text = rwyLabel,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        fontFeatureSettings = "tnum",
                        color = AvionicsAmberGlow,
                    ),
                )
                drawText(
                    topNum,
                    topLeft = Offset(
                        center.x - topNum.size.width / 2f,
                        center.y - rwyH / 2f + 6.dp.toPx(),
                    ),
                )
                drawText(
                    botNum,
                    topLeft = Offset(
                        center.x - botNum.size.width / 2f,
                        center.y + rwyH / 2f - botNum.size.height - 6.dp.toPx(),
                    ),
                )

                // Aircraft landing silhouette pointing UP along runway heading
                val plane = Path().apply {
                    moveTo(center.x, center.y - 12.dp.toPx())
                    lineTo(center.x + 3.dp.toPx(), center.y - 2.dp.toPx())
                    lineTo(center.x + 13.dp.toPx(), center.y + 4.dp.toPx())
                    lineTo(center.x + 13.dp.toPx(), center.y + 7.dp.toPx())
                    lineTo(center.x + 3.dp.toPx(), center.y + 4.dp.toPx())
                    lineTo(center.x + 2.dp.toPx(), center.y + 11.dp.toPx())
                    lineTo(center.x + 6.dp.toPx(), center.y + 14.dp.toPx())
                    lineTo(center.x - 6.dp.toPx(), center.y + 14.dp.toPx())
                    lineTo(center.x - 2.dp.toPx(), center.y + 11.dp.toPx())
                    lineTo(center.x - 3.dp.toPx(), center.y + 4.dp.toPx())
                    lineTo(center.x - 13.dp.toPx(), center.y + 7.dp.toPx())
                    lineTo(center.x - 13.dp.toPx(), center.y + 4.dp.toPx())
                    lineTo(center.x - 3.dp.toPx(), center.y - 2.dp.toPx())
                    close()
                }
                drawPath(path = plane, color = aircraftColor)
            }

            // Wind arrow pointing FROM windDirDeg toward center
            val wRad = Math.toRadians(windDirDeg - 90.0)
            val wStart = Offset(
                center.x + (innerR * 0.92f) * cos(wRad).toFloat(),
                center.y + (innerR * 0.92f) * sin(wRad).toFloat(),
            )
            val wEnd = Offset(
                center.x + (innerR * 0.34f) * cos(wRad).toFloat(),
                center.y + (innerR * 0.34f) * sin(wRad).toFloat(),
            )
            drawVectorArrow(
                start = wStart,
                end = wEnd,
                color = statusColor,
                strokePx = 3.dp.toPx(),
            )
        }
    }
}
