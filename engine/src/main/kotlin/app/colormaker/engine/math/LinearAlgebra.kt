package app.colormaker.engine.math

import kotlin.math.abs

internal typealias Matrix = Array<DoubleArray>

internal operator fun Matrix.times(other: Matrix): Matrix =
    Array(size) { row -> DoubleArray(other[0].size) { col -> other.indices.sumOf { k -> this[row][k] * other[k][col] } } }

internal operator fun Matrix.times(vector: DoubleArray): DoubleArray =
    DoubleArray(size) { row -> vector.indices.sumOf { k -> this[row][k] * vector[k] } }

internal fun diagonal(values: DoubleArray): Matrix =
    Array(values.size) { row -> DoubleArray(values.size) { col -> if (row == col) values[row] else 0.0 } }

internal fun Matrix.inverse3x3(): Matrix {
    val (a, b, c) = this[0].let { Triple(it[0], it[1], it[2]) }
    val (d, e, f) = this[1].let { Triple(it[0], it[1], it[2]) }
    val (g, h, i) = this[2].let { Triple(it[0], it[1], it[2]) }
    val det = a * (e * i - f * h) - b * (d * i - f * g) + c * (d * h - e * g)
    return arrayOf(
        doubleArrayOf(e * i - f * h, c * h - b * i, b * f - c * e),
        doubleArrayOf(f * g - d * i, a * i - c * g, c * d - a * f),
        doubleArrayOf(d * h - e * g, b * g - a * h, a * e - b * d),
    ).map { row -> DoubleArray(3) { row[it] / det } }.toTypedArray()
}

/** Solves `matrix · x = rhs` by Gaussian elimination with partial pivoting. Returns null if singular. */
internal fun solveLinear(matrix: Matrix, rhs: DoubleArray): DoubleArray? {
    val n = rhs.size
    val a = Array(n) { matrix[it].copyOf() }
    val x = rhs.copyOf()
    for (col in 0 until n) {
        val pivot = (col until n).maxBy { abs(a[it][col]) }
        if (abs(a[pivot][col]) < 1e-14) return null
        a[col] = a[pivot].also { a[pivot] = a[col] }
        x[col] = x[pivot].also { x[pivot] = x[col] }
        for (row in col + 1 until n) {
            val factor = a[row][col] / a[col][col]
            if (factor == 0.0) continue
            for (k in col until n) a[row][k] -= factor * a[col][k]
            x[row] -= factor * x[col]
        }
    }
    for (row in n - 1 downTo 0) {
        var sum = x[row]
        for (k in row + 1 until n) sum -= a[row][k] * x[k]
        x[row] = sum / a[row][row]
    }
    return x
}
