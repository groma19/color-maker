package app.colormaker.engine.color

import kotlin.test.Test
import kotlin.test.assertEquals

/** Reference pairs from Sharma, Wu and Dalal (2005), "The CIEDE2000 Color-Difference Formula". */
class DeltaE2000Test {

    private val pairs = listOf(
        Triple(Lab(50.0, 2.6772, -79.7751), Lab(50.0, 0.0, -82.7485), 2.0425),
        Triple(Lab(50.0, 3.1571, -77.2803), Lab(50.0, 0.0, -82.7485), 2.8615),
        Triple(Lab(50.0, 2.8361, -74.0200), Lab(50.0, 0.0, -82.7485), 3.4412),
        Triple(Lab(50.0, -1.3802, -84.2814), Lab(50.0, 0.0, -82.7485), 1.0000),
        Triple(Lab(50.0, 0.0, 0.0), Lab(50.0, -1.0, 2.0), 2.3669),
        Triple(Lab(50.0, 2.49, -0.001), Lab(50.0, -2.49, 0.0009), 7.1792),
        Triple(Lab(50.0, 2.49, -0.001), Lab(50.0, -2.49, 0.0011), 7.2195),
        Triple(Lab(50.0, -0.001, 2.49), Lab(50.0, 0.0009, -2.49), 4.8045),
        Triple(Lab(50.0, 2.5, 0.0), Lab(73.0, 25.0, -18.0), 27.1492),
        Triple(Lab(50.0, 2.5, 0.0), Lab(61.0, -5.0, 29.0), 22.8977),
        Triple(Lab(50.0, 2.5, 0.0), Lab(56.0, -27.0, -3.0), 31.9030),
        Triple(Lab(50.0, 2.5, 0.0), Lab(58.0, 24.0, 15.0), 19.4535),
        Triple(Lab(50.0, 2.5, 0.0), Lab(50.0, 3.1736, 0.5854), 1.0000),
        Triple(Lab(60.2574, -34.0099, 36.2677), Lab(60.4626, -34.1751, 39.4387), 1.2644),
        Triple(Lab(63.0109, -31.0961, -5.8663), Lab(62.8187, -29.7946, -4.0864), 1.2630),
        Triple(Lab(61.2901, 3.7196, -5.3901), Lab(61.4292, 2.2480, -4.9620), 1.8731),
        Triple(Lab(35.0831, -44.1164, 3.7933), Lab(35.0232, -40.0716, 1.5901), 1.8645),
        Triple(Lab(22.7233, 20.0904, -46.6940), Lab(23.0331, 14.9730, -42.5619), 2.0373),
        Triple(Lab(36.4612, 47.8580, 18.3852), Lab(36.2715, 50.5065, 21.2231), 1.4146),
        Triple(Lab(90.8027, -2.0831, 1.4410), Lab(91.1528, -1.6435, 0.0447), 1.4441),
        Triple(Lab(90.9257, -0.5406, -0.9208), Lab(88.6381, -0.8985, -0.7239), 1.5381),
        Triple(Lab(6.7747, -0.2908, -2.4247), Lab(5.8714, -0.0985, -2.2286), 0.6377),
        Triple(Lab(2.0776, 0.0795, -1.1350), Lab(0.9033, -0.0636, -0.5514), 0.9082),
    )

    @Test
    fun `matches published reference values`() {
        for ((first, second, expected) in pairs) {
            assertEquals(expected, first.deltaE2000(second), 1e-4, "$first vs $second")
        }
    }

    @Test
    fun `is symmetric`() {
        for ((first, second, _) in pairs) {
            assertEquals(first.deltaE2000(second), second.deltaE2000(first), 1e-9)
        }
    }
}
