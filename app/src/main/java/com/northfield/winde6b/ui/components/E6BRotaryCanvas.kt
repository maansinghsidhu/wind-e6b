package com.northfield.winde6b.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.northfield.winde6b.R
import com.northfield.winde6b.domain.AviationMath
import com.northfield.winde6b.domain.WindTriangleResult
import com.northfield.winde6b.ui.theme.AvionicsAmberGlow
import com.northfield.winde6b.ui.theme.AvionicsCyanVector
import com.northfield.winde6b.ui.theme.JetBrainsMonoFamily
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun E6BRotaryCanvas(
    result: WindTriangleResult,
    onRotateTrueCourse: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val textMeasurer = rememberTextMeasurer()
    var lastDetent by remember { mutableIntStateOf(result.trueCourseDeg / 5) }

    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
    val bezelRingColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val outlineColor = MaterialTheme.colorScheme.outline
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val onSurface = MaterialTheme.colorScheme.onSurface
    val errorColor = MaterialTheme.colorScheme.error
    val primaryColor = AvionicsAmberGlow
    val secondaryColor = AvionicsCyanVector
    val a11yDescription = stringResource(
        R.string.a11y_e6b_canvas,
        result.trueCourseDeg,
        result.trueHeadingDeg,
        result.groundspeedKt.roundToInt(),
    )

    Box(
        modifier = modifier
            .size(248.dp)
            .testTag("canvas_e6b_bezel")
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
                        if (dist in (outerRadius * 0.38)..(outerRadius * 1.05)) {
                            change.consume()
                            val angleRad = atan2(dy.toDouble(), dx.toDouble())
                            val bearing = ((angleRad * 180.0 / PI) + 90.0 + 360.0) % 360.0
                            val rounded = AviationMath.normalizeHeading(bearing)
                            val detent = rounded / 5
                            if (detent != lastDetent) {
                                lastDetent = detent
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onRotateTrueCourse(rounded.toDouble())
                        }
                    }
                },
        ) {
            val radius = min(size.width, size.height) / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val bezelOuter = radius * 0.96f
            val bezelInner = radius * 0.76f
            val gridOuter = bezelInner - 6f

            // Outer E6B rotary bezel ring
            drawCircle(
                color = bezelRingColor,
                radius = bezelOuter,
                center = center,
            )
            drawCircle(
                color = surfaceColor,
                radius = bezelInner,
                center = center,
            )
            drawCircle(
                color = outlineColor,
                radius = bezelOuter,
                center = center,
                style = Stroke(width = 2.dp.toPx()),
            )
            drawCircle(
                color = primaryColor.copy(alpha = 0.65f),
                radius = bezelInner,
                center = center,
                style = Stroke(width = 1.5.dp.toPx()),
            )

            // Concentric speed rings inside E6B face
            listOf(0.28f, 0.50f, 0.72f).forEach { frac ->
                drawCircle(
                    color = outlineColor.copy(alpha = 0.35f),
                    radius = gridOuter * frac,
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }

            // Degree ticks rotated relative to True Course at 12 o'clock lubber mark
            val tcOffset = -result.trueCourseDeg.toFloat()
            for (deg in 0 until 360 step 5) {
                val screenAngleRad = Math.toRadians((deg + tcOffset - 90f).toDouble())
                val isMajor = deg % 30 == 0
                val isMid = deg % 10 == 0
                val tickInner = when {
                    isMajor -> bezelInner + 2f
                    isMid -> bezelOuter - (bezelOuter - bezelInner) * 0.55f
                    else -> bezelOuter - (bezelOuter - bezelInner) * 0.32f
                }
                val start = Offset(
                    center.x + tickInner * cos(screenAngleRad).toFloat(),
                    center.y + tickInner * sin(screenAngleRad).toFloat(),
                )
                val end = Offset(
                    center.x + (bezelOuter - 2f) * cos(screenAngleRad).toFloat(),
                    center.y + (bezelOuter - 2f) * sin(screenAngleRad).toFloat(),
                )
                drawLine(
                    color = if (isMajor) primaryColor else labelColor.copy(alpha = 0.65f),
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                )
                if (isMajor) {
                    val labelRadius = (bezelInner + bezelOuter) * 0.5f
                    val txt = (if (deg == 0) 36 else deg / 10).toString().padStart(2, '0')
                    drawCompassLabel(
                        textMeasurer = textMeasurer,
                        label = txt,
                        center = center,
                        radius = labelRadius,
                        angleRad = screenAngleRad,
                        color = onSurface,
                    )
                }
            }

            // Fixed top lubber triangle indicating True Course
            val lubberPath = Path().apply {
                moveTo(center.x, center.y - bezelInner + 4.dp.toPx())
                lineTo(center.x - 6.dp.toPx(), center.y - bezelInner - 6.dp.toPx())
                lineTo(center.x + 6.dp.toPx(), center.y - bezelInner - 6.dp.toPx())
                close()
            }
            drawPath(path = lubberPath, color = primaryColor)

            // Wind triangle vector geometry in screen space (True Course points straight UP)
            val maxSpeed = maxOf(result.trueAirspeedKt, result.groundspeedKt, 60.0).toFloat()
            val scale = (gridOuter * 0.84f) / maxSpeed

            // True Course / Groundspeed vector (points straight UP along 12 o'clock)
            val gsLen = (result.groundspeedKt.toFloat() * scale).coerceAtMost(gridOuter * 0.9f)
            val gsEnd = Offset(center.x, center.y - gsLen)

            // True Heading vector (rotated by WCA relative to TC)
            val thScreenRad = Math.toRadians(result.windCorrectionAngleDeg - 90.0)
            val tasLen = (result.trueAirspeedKt.toFloat() * scale).coerceAtMost(gridOuter * 0.9f)
            val tasEnd = Offset(
                center.x + tasLen * cos(thScreenRad).toFloat(),
                center.y + tasLen * sin(thScreenRad).toFloat(),
            )

            // Wind vector connects TAS tip to GS tip (wind blowing FROM windDir -> pushes airmass)
            drawVectorArrow(
                start = center,
                end = gsEnd,
                color = secondaryColor,
                strokePx = 2.5.dp.toPx(),
            )
            drawVectorArrow(
                start = center,
                end = tasEnd,
                color = primaryColor,
                strokePx = 2.5.dp.toPx(),
            )
            drawVectorArrow(
                start = tasEnd,
                end = gsEnd,
                color = if (result.isWindExceedingTas) errorColor else onSurface.copy(alpha = 0.88f),
                strokePx = 2.dp.toPx(),
            )

            // Center grommet pivot
            drawCircle(color = primaryColor, radius = 4.dp.toPx(), center = center)
        }

        Column(
            modifier = Modifier.align(Alignment.BottomCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.e6b_drag_bezel_hint),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun DrawScope.drawCompassLabel(
    textMeasurer: TextMeasurer,
    label: String,
    center: Offset,
    radius: Float,
    angleRad: Double,
    color: Color,
) {
    val result = textMeasurer.measure(
        text = label,
        style = TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = color,
        ),
    )
    val x = center.x + radius * cos(angleRad).toFloat() - result.size.width / 2f
    val y = center.y + radius * sin(angleRad).toFloat() - result.size.height / 2f
    drawText(result, topLeft = Offset(x, y))
}

internal fun DrawScope.drawVectorArrow(
    start: Offset,
    end: Offset,
    color: Color,
    strokePx: Float,
) {
    drawLine(
        color = color,
        start = start,
        end = end,
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
    )
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = kotlin.math.hypot(dx.toDouble(), dy.toDouble())
    if (len < 6.0) return
    val angle = atan2(dy.toDouble(), dx.toDouble())
    val headLen = 9.dp.toPx()
    val p1 = Offset(
        end.x - headLen * cos(angle - 0.45).toFloat(),
        end.y - headLen * sin(angle - 0.45).toFloat(),
    )
    val p2 = Offset(
        end.x - headLen * cos(angle + 0.45).toFloat(),
        end.y - headLen * sin(angle + 0.45).toFloat(),
    )
    drawLine(color = color, start = end, end = p1, strokeWidth = strokePx, cap = StrokeCap.Round)
    drawLine(color = color, start = end, end = p2, strokeWidth = strokePx, cap = StrokeCap.Round)
}
