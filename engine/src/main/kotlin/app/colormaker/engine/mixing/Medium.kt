package app.colormaker.engine.mixing

/**
 * [internalReflectance] is the Saunderson k2 coefficient: the share of light reflected back into the
 * paint film at its surface. The values are literature defaults until tuned against real swatches.
 */
enum class Medium(val internalReflectance: Double) {
    ACRYLIC(0.6),
    OIL(0.6),
    EGG_TEMPERA(0.6),
}
