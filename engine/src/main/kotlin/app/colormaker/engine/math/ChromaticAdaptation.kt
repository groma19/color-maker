package app.colormaker.engine.math

private val BRADFORD: Matrix = arrayOf(
    doubleArrayOf(0.8951, 0.2664, -0.1614),
    doubleArrayOf(-0.7502, 1.7135, 0.0367),
    doubleArrayOf(0.0389, -0.0685, 1.0296),
)

/** Maps XYZ colours seen under the white [from] to how they look under the white [to] (von Kries in Bradford cone space). */
internal fun bradfordAdaptation(from: DoubleArray, to: DoubleArray): Matrix {
    val coneFrom = BRADFORD * from
    val coneTo = BRADFORD * to
    val scale = diagonal(DoubleArray(3) { coneTo[it] / coneFrom[it] })
    return BRADFORD.inverse3x3() * scale * BRADFORD
}
