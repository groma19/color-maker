package app.colormaker.engine.mixing

import kotlin.math.sqrt

internal object KubelkaMunk {
    /** K/S of an opaque layer with body reflectance [reflectance]. */
    fun absorptionOverScattering(reflectance: Double): Double = (1 - reflectance).let { it * it } / (2 * reflectance)

    /** Body reflectance of an opaque layer with the given K/S. */
    fun reflectance(absorptionOverScattering: Double): Double {
        val q = absorptionOverScattering
        return 1 + q - sqrt(q * q + 2 * q)
    }
}

/**
 * Saunderson correction without the specular term (the camera sees diffuse light only):
 * converts between reflectance seen from outside the paint and reflectance of the paint body.
 */
internal class SurfaceReflection(private val internal: Double) {
    fun toBody(seen: Double): Double = seen / (1 - internal + internal * seen)

    fun toSeen(body: Double): Double = (1 - internal) * body / (1 - internal * body)
}
