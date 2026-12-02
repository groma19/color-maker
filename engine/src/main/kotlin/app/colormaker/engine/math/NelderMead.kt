package app.colormaker.engine.math

internal class Minimum(val point: DoubleArray, val value: Double)

/** Derivative-free minimisation of [objective], starting from [start]. */
internal fun nelderMead(
    start: DoubleArray,
    initialStep: Double = 0.5,
    maxEvaluations: Int = 400,
    tolerance: Double = 1e-6,
    objective: (DoubleArray) -> Double,
): Minimum {
    val dimension = start.size
    if (dimension == 0) return Minimum(start, objective(start))

    val vertices = Array(dimension + 1) { index ->
        start.copyOf().also { if (index > 0) it[index - 1] += initialStep }
    }
    val values = DoubleArray(dimension + 1) { objective(vertices[it]) }
    var evaluations = dimension + 1

    fun pointAlong(centroid: DoubleArray, from: DoubleArray, factor: Double) =
        DoubleArray(dimension) { centroid[it] + factor * (from[it] - centroid[it]) }

    while (evaluations < maxEvaluations) {
        val order = values.indices.sortedBy { values[it] }
        val best = order.first()
        val worst = order.last()
        val secondWorst = order[order.size - 2]
        if (values[worst] - values[best] < tolerance) break

        val centroid = DoubleArray(dimension) { axis ->
            order.dropLast(1).sumOf { vertices[it][axis] } / dimension
        }

        val reflected = pointAlong(centroid, vertices[worst], -1.0)
        val reflectedValue = objective(reflected).also { evaluations++ }

        when {
            reflectedValue < values[best] -> {
                val expanded = pointAlong(centroid, vertices[worst], -2.0)
                val expandedValue = objective(expanded).also { evaluations++ }
                if (expandedValue < reflectedValue) {
                    vertices[worst] = expanded; values[worst] = expandedValue
                } else {
                    vertices[worst] = reflected; values[worst] = reflectedValue
                }
            }
            reflectedValue < values[secondWorst] -> {
                vertices[worst] = reflected; values[worst] = reflectedValue
            }
            else -> {
                val contracted = pointAlong(centroid, vertices[worst], 0.5)
                val contractedValue = objective(contracted).also { evaluations++ }
                if (contractedValue < values[worst]) {
                    vertices[worst] = contracted; values[worst] = contractedValue
                } else {
                    for (index in vertices.indices) {
                        if (index == best) continue
                        vertices[index] = pointAlong(vertices[best], vertices[index], 0.5)
                        values[index] = objective(vertices[index])
                        evaluations++
                    }
                }
            }
        }
    }
    val best = values.indices.minBy { values[it] }
    return Minimum(vertices[best], values[best])
}
