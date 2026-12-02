package app.colormaker.engine.mixing

enum class Accuracy {
    /** Only the masstone is known, so tinting strength is estimated. */
    BASIC,

    /** Masstone and tint are known, so tinting strength is measured. */
    CALIBRATED,

    /** A tint sample was given but was inconsistent with the masstone, so it was ignored. */
    CALIBRATION_FAILED,
}

/** Per-wavelength absorption (K) and scattering (S) of a paint, relative to the palette's white. */
internal class OpticalPaint(
    val absorption: DoubleArray,
    val scattering: DoubleArray,
    val accuracy: Accuracy,
)
