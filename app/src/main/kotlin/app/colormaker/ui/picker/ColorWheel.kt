package app.colormaker.ui.picker

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import app.colormaker.R
import app.colormaker.ui.components.colourName
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private val hueStops = listOf(
    Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red,
)

/** HSV wheel: angle is hue (degrees, clockwise from the right), distance from centre is saturation. */
@Composable
fun ColorWheel(
    hue: Float,
    saturation: Float,
    brightness: Float,
    onHueSaturationChange: (hue: Float, saturation: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val onChange by rememberUpdatedState(onHueSaturationChange)
    val description = stringResource(R.string.wheel_description)
    val state = colourName(hsvToSrgb(hue, saturation, brightness))
    val actions = listOf(
        stringResource(R.string.wheel_hue_forward) to { onChange((hue + HUE_STEP) % 360f, saturation) },
        stringResource(R.string.wheel_hue_back) to { onChange((hue - HUE_STEP + 360f) % 360f, saturation) },
        stringResource(R.string.wheel_more_saturated) to { onChange(hue, (saturation + SATURATION_STEP).coerceAtMost(1f)) },
        stringResource(R.string.wheel_less_saturated) to { onChange(hue, (saturation - SATURATION_STEP).coerceAtLeast(0f)) },
    )

    Canvas(
        modifier
            .aspectRatio(1f)
            .semantics {
                contentDescription = description
                stateDescription = state
                customActions = actions.map { (label, action) -> CustomAccessibilityAction(label) { action(); true } }
            }
            .pointerInput(Unit) {
                fun select(position: Offset) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = minOf(size.width, size.height) / 2f
                    val delta = position - center
                    val angle = Math.toDegrees(atan2(delta.y, delta.x).toDouble()).toFloat()
                    onChange((angle + 360f) % 360f, (hypot(delta.x, delta.y) / radius).coerceIn(0f, 1f))
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    select(down.position)
                    drag(down.id) { change ->
                        select(change.position)
                        change.consume()
                    }
                }
            },
    ) {
        val radius = size.minDimension / 2f
        drawCircle(Brush.sweepGradient(hueStops), radius)
        drawCircle(Brush.radialGradient(listOf(Color.White, Color.Transparent), center, radius), radius)
        drawCircle(Color.Black.copy(alpha = 1f - brightness), radius)

        val angle = Math.toRadians(hue.toDouble())
        val marker = center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * (saturation * radius)
        drawCircle(Color.White, radius = 12.dp.toPx(), center = marker, style = Stroke(3.dp.toPx()))
        drawCircle(Color.Black, radius = 14.dp.toPx(), center = marker, style = Stroke(1.dp.toPx()))
    }
}

private const val HUE_STEP = 15f
private const val SATURATION_STEP = 0.1f
