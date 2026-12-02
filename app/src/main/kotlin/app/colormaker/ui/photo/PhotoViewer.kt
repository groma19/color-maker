package app.colormaker.ui.photo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.colormaker.ui.components.NeutralSurround
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Shows a photo that can be pinch-zoomed and panned with two fingers. One finger moves the sample
 * point, and a loupe in the top corner magnifies the pixels around it. [otherPoint] is a second,
 * inactive spot, drawn dashed.
 */
@Composable
fun PhotoViewer(
    image: ImageBitmap,
    point: SamplePoint?,
    radius: Int,
    onPointChange: (SamplePoint) -> Unit,
    modifier: Modifier = Modifier,
    otherPoint: SamplePoint? = null,
    otherRadius: Int = 0,
) {
    val onChange by rememberUpdatedState(onPointChange)
    var zoom by remember { mutableFloatStateOf(1f) }
    var translation by remember { mutableStateOf<Offset?>(null) }
    var viewSize by remember { mutableStateOf(Size.Zero) }

    fun fitScale(size: Size) = min(size.width / image.width, size.height / image.height)
    fun fitTranslation(size: Size) = Offset(
        (size.width - image.width * fitScale(size)) / 2,
        (size.height - image.height * fitScale(size)) / 2,
    )
    fun scale() = fitScale(viewSize) * zoom
    fun origin() = translation ?: fitTranslation(viewSize)
    fun toImage(screen: Offset): SamplePoint {
        val imagePosition = (screen - origin()) / scale()
        return SamplePoint(imagePosition.x.toInt(), imagePosition.y.toInt())
    }

    Canvas(
        modifier.pointerInput(image) {
            awaitEachGesture {
                val down = awaitFirstDown()
                var pinching = false
                onChange(toImage(down.position))
                do {
                    val event = awaitPointerEvent()
                    if (event.changes.count { it.pressed } >= 2) {
                        pinching = true
                        val centroid = event.calculateCentroid()
                        val zoomChange = event.calculateZoom()
                        val newZoom = (zoom * zoomChange).coerceIn(1f, MAX_ZOOM)
                        val applied = newZoom / zoom
                        translation = if (newZoom == 1f) null else centroid + (origin() - centroid) * applied + event.calculatePan()
                        zoom = newZoom
                    } else if (!pinching) {
                        event.changes.firstOrNull { it.pressed }?.let { onChange(toImage(it.position)) }
                    }
                    event.changes.forEach { it.consume() }
                } while (event.changes.any { it.pressed })
            }
        },
    ) {
        viewSize = size
        val scale = scale()
        val origin = origin()
        drawRect(NeutralSurround)
        drawImage(
            image = image,
            dstOffset = IntOffset(origin.x.roundToInt(), origin.y.roundToInt()),
            dstSize = IntSize((image.width * scale).roundToInt(), (image.height * scale).roundToInt()),
            filterQuality = if (scale > PIXELATED_SCALE) FilterQuality.None else FilterQuality.Low,
        )
        fun onScreen(spot: SamplePoint) = origin + Offset(spot.x + 0.5f, spot.y + 0.5f) * scale
        val other = otherPoint?.let(::onScreen)
        other?.let { drawInactiveMarker(it, max(otherRadius * scale, 6.dp.toPx())) }
        if (point == null) return@Canvas

        val marker = onScreen(point)
        drawMarker(marker, max(radius * scale, 6.dp.toPx()))
        drawLoupe(image, point, radius, loupeBounds(listOfNotNull(marker, other)))
    }
}

/** The loupe goes in a top corner that hides none of the markers, preferring the left one. */
private fun DrawScope.loupeBounds(markers: List<Offset>): Rect {
    val loupeSize = 132.dp.toPx()
    val margin = 12.dp.toPx()
    val corners = listOf(
        Rect(Offset(margin, margin), Size(loupeSize, loupeSize)),
        Rect(Offset(size.width - loupeSize - margin, margin), Size(loupeSize, loupeSize)),
    )
    val reach = 24.dp.toPx()
    return corners.firstOrNull { corner -> markers.none { corner.inflate(reach).contains(it) } }
        ?: corners.maxBy { corner -> (corner.center - markers.first()).getDistance() }
}

private fun DrawScope.drawInactiveMarker(center: Offset, radius: Float) {
    val dashes = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
    drawCircle(Color.Black, radius + 1.5.dp.toPx(), center, style = Stroke(1.dp.toPx(), pathEffect = dashes))
    drawCircle(Color.White, radius, center, style = Stroke(1.5.dp.toPx(), pathEffect = dashes))
}

private fun DrawScope.drawMarker(center: Offset, radius: Float) {
    drawCircle(Color.Black, radius + 1.5.dp.toPx(), center, style = Stroke(1.dp.toPx()))
    drawCircle(Color.White, radius, center, style = Stroke(2.dp.toPx()))
}

/** Magnifies the pixels around [point] inside [bounds]. */
private fun DrawScope.drawLoupe(image: ImageBitmap, point: SamplePoint, radius: Int, bounds: Rect) {
    val loupeSize = bounds.width
    val span = max(MIN_LOUPE_PIXELS, radius * 2 + 1 + radius)
    val cell = loupeSize / span
    val first = IntOffset(point.x - span / 2, point.y - span / 2)

    val circle = Path().apply { addOval(bounds) }
    clipPath(circle) {
        drawRect(NeutralSurround, bounds.topLeft, bounds.size)
        val visibleLeft = max(first.x, 0)
        val visibleTop = max(first.y, 0)
        val visibleRight = min(first.x + span, image.width)
        val visibleBottom = min(first.y + span, image.height)
        if (visibleRight > visibleLeft && visibleBottom > visibleTop) {
            drawImage(
                image = image,
                srcOffset = IntOffset(visibleLeft, visibleTop),
                srcSize = IntSize(visibleRight - visibleLeft, visibleBottom - visibleTop),
                dstOffset = IntOffset(
                    (bounds.left + (visibleLeft - first.x) * cell).roundToInt(),
                    (bounds.top + (visibleTop - first.y) * cell).roundToInt(),
                ),
                dstSize = IntSize(
                    ((visibleRight - visibleLeft) * cell).roundToInt(),
                    ((visibleBottom - visibleTop) * cell).roundToInt(),
                ),
                filterQuality = FilterQuality.None,
            )
        }
        if (cell >= MIN_GRID_CELL_PX) {
            for (line in 0..span) {
                val offset = line * cell
                val gridColor = Color.Black.copy(alpha = 0.25f)
                drawLine(gridColor, Offset(bounds.left + offset, bounds.top), Offset(bounds.left + offset, bounds.bottom))
                drawLine(gridColor, Offset(bounds.left, bounds.top + offset), Offset(bounds.right, bounds.top + offset))
            }
        }
        val centerCell = Offset(bounds.left + (point.x - first.x) * cell, bounds.top + (point.y - first.y) * cell)
        if (radius == 0) {
            drawRect(Color.White, centerCell, Size(cell, cell), style = Stroke(2.dp.toPx()))
        } else {
            drawCircle(Color.White, (radius + 0.5f) * cell, centerCell + Offset(cell / 2, cell / 2), style = Stroke(2.dp.toPx()))
        }
    }
    drawCircle(Color.White, loupeSize / 2, bounds.center, style = Stroke(3.dp.toPx()))
    drawCircle(Color.Black, loupeSize / 2 + 1.5.dp.toPx(), bounds.center, style = Stroke(1.dp.toPx()))
}

private const val MAX_ZOOM = 40f
private const val PIXELATED_SCALE = 3f
private const val MIN_LOUPE_PIXELS = 15
private const val MIN_GRID_CELL_PX = 6f
