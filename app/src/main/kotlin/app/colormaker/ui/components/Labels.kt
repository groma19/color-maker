package app.colormaker.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.colormaker.R
import app.colormaker.engine.mixing.Medium

@Composable
fun mediumLabel(medium: Medium): String = stringResource(
    when (medium) {
        Medium.ACRYLIC -> R.string.medium_acrylic
        Medium.OIL -> R.string.medium_oil
        Medium.EGG_TEMPERA -> R.string.medium_egg_tempera
    },
)
