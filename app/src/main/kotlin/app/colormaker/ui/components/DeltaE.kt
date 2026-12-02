package app.colormaker.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.colormaker.R

enum class DeltaETier(@param:StringRes val label: Int) {
    INDISTINGUISHABLE(R.string.delta_indistinguishable),
    VERY_CLOSE(R.string.delta_very_close),
    CLOSE(R.string.delta_close),
    NOTICEABLE(R.string.delta_noticeable),
    DIFFERENT(R.string.delta_different);

    companion object {
        fun of(deltaE: Double) = when {
            deltaE < 1 -> INDISTINGUISHABLE
            deltaE < 2 -> VERY_CLOSE
            deltaE < 5 -> CLOSE
            deltaE < 10 -> NOTICEABLE
            else -> DIFFERENT
        }
    }
}

@Composable
fun DeltaELabel(deltaE: Double, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.End) {
        Text(stringResource(DeltaETier.of(deltaE).label), style = MaterialTheme.typography.labelLarge)
        Text(
            stringResource(R.string.delta_e_value, deltaE),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun DeltaELine(deltaE: Double, modifier: Modifier = Modifier) {
    Text(
        "${stringResource(DeltaETier.of(deltaE).label)} · ${stringResource(R.string.delta_e_value, deltaE)}",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}
