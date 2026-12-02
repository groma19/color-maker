package app.colormaker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.colormaker.R
import app.colormaker.engine.color.Srgb

/** Swatches sit on a neutral grey surround so the surrounding UI colours don't bias how they look. */
val NeutralSurround = Color(0xFF777777)

fun Srgb.toComposeColor() = Color(toArgb())

@Composable
fun SplitSwatch(left: Srgb, right: Srgb, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.split_swatch_description, swatchDescription(left), swatchDescription(right))
    Box(
        modifier
            .semantics { contentDescription = description }
            .clip(RoundedCornerShape(12.dp))
            .background(NeutralSurround)
            .padding(6.dp),
    ) {
        Row(Modifier.clip(RoundedCornerShape(8.dp))) {
            Box(Modifier.weight(1f).fillMaxHeight().background(left.toComposeColor()))
            Box(Modifier.weight(1f).fillMaxHeight().background(right.toComposeColor()))
        }
    }
}

@Composable
fun Swatch(color: Srgb, modifier: Modifier = Modifier) {
    val description = swatchDescription(color)
    Box(
        modifier
            .semantics { contentDescription = description }
            .clip(RoundedCornerShape(12.dp))
            .background(NeutralSurround)
            .padding(6.dp),
    ) {
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(color.toComposeColor()))
    }
}

@Composable
private fun swatchDescription(color: Srgb) = stringResource(R.string.swatch_description, colourName(color), color.toHex())

/** Decorative: always shown next to the paint's name. */
@Composable
fun PaintDot(color: Srgb, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(color.toComposeColor())
            .border(1.dp, NeutralSurround, CircleShape),
    )
}
