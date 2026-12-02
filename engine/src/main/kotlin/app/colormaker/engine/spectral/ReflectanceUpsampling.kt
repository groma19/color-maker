package app.colormaker.engine.spectral

import app.colormaker.engine.color.LinearRgb
import app.colormaker.engine.math.solveLinear
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Finds the smoothest reflectance curve, bounded to (0, 1), that has exactly the given colour.
 *
 * Implements Scott Burns' LHTSS method: reflectance is written as (tanh(z) + 1) / 2 and the slope of z
 * is minimised subject to the colour constraint, solved with Newton's method on the Lagrangian.
 */
internal object ReflectanceUpsampling {
    private const val N = SpectralSpace.BANDS
    private const val CHANNEL_MARGIN = 1e-4
    private const val TOLERANCE = 1e-10
    private const val MAX_ITERATIONS = 100

    private val curvePenalty = Array(N) { row ->
        DoubleArray(N) { col ->
            when {
                row == col && (row == 0 || row == N - 1) -> 2.0
                row == col -> 4.0
                row == col + 1 || col == row + 1 -> -2.0
                else -> 0.0
            }
        }
    }

    fun reflectanceOf(color: LinearRgb): DoubleArray {
        val target = doubleArrayOf(color.r, color.g, color.b)
            .map { it.coerceIn(CHANNEL_MARGIN, 1 - CHANNEL_MARGIN) }
            .toDoubleArray()

        var z = DoubleArray(N)
        var lambda = DoubleArray(3)
        var residual = residual(z, lambda, target)

        repeat(MAX_ITERATIONS) {
            if (norm(residual) < TOLERANCE) return reflectance(z)
            val step = solveLinear(jacobian(z, lambda), DoubleArray(N + 3) { -residual[it] }) ?: return reflectance(z)

            var scale = 1.0
            while (true) {
                val nextZ = DoubleArray(N) { z[it] + scale * step[it] }
                val nextLambda = DoubleArray(3) { lambda[it] + scale * step[N + it] }
                val nextResidual = residual(nextZ, nextLambda, target)
                if (norm(nextResidual) < norm(residual) || scale < 1e-4) {
                    z = nextZ; lambda = nextLambda; residual = nextResidual
                    break
                }
                scale /= 2
            }
        }
        return reflectance(z)
    }

    private fun reflectance(z: DoubleArray) = DoubleArray(N) { (tanh(z[it]) + 1) / 2 }

    private fun residual(z: DoubleArray, lambda: DoubleArray, target: DoubleArray): DoubleArray {
        val t = SpectralSpace.toLinearRgb
        val r = reflectance(z)
        val out = DoubleArray(N + 3)
        for (i in 0 until N) {
            var smoothness = 0.0
            for (j in 0 until N) smoothness += curvePenalty[i][j] * z[j]
            val slope = (1 - tanh(z[i]).let { it * it }) / 2
            out[i] = smoothness + slope * (t[0][i] * lambda[0] + t[1][i] * lambda[1] + t[2][i] * lambda[2])
        }
        for (c in 0 until 3) out[N + c] = (0 until N).sumOf { t[c][it] * r[it] } - target[c]
        return out
    }

    private fun jacobian(z: DoubleArray, lambda: DoubleArray): Array<DoubleArray> {
        val t = SpectralSpace.toLinearRgb
        val j = Array(N + 3) { DoubleArray(N + 3) }
        for (i in 0 until N) {
            val th = tanh(z[i])
            val sech2 = 1 - th * th
            val slope = sech2 / 2
            val curvature = -sech2 * th
            val weightedLambda = t[0][i] * lambda[0] + t[1][i] * lambda[1] + t[2][i] * lambda[2]
            for (k in 0 until N) j[i][k] = curvePenalty[i][k]
            j[i][i] += curvature * weightedLambda
            for (c in 0 until 3) {
                j[i][N + c] = slope * t[c][i]
                j[N + c][i] = t[c][i] * slope
            }
        }
        return j
    }

    private fun norm(v: DoubleArray) = sqrt(v.sumOf { it * it })
}
