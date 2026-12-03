// PARITY: twin of ios/ClinometerTests/GradeMathTests.swift
package dev.trailtools.clinometer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.max

/**
 * Checks the Kotlin math against shared/test-vectors/grade-math.csv — the same
 * vectors the iOS tests use — so both platforms are proven to compute
 * identical readings.
 */
class GradeMathTest {

    private data class Vector(
        val name: String, val gx: Double, val gy: Double, val gz: Double,
        val elevation: Double, val roll: Double, val grade: Double,
    )

    private fun loadVectors(): List<Vector> {
        val stream = javaClass.classLoader!!.getResourceAsStream("grade-math.csv")
            ?: error("grade-math.csv not on the test classpath")
        return stream.bufferedReader().readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .drop(1) // header
            .map { line ->
                val f = line.split(",")
                Vector(f[0], f[1].toDouble(), f[2].toDouble(), f[3].toDouble(),
                    f[4].toDouble(), f[5].toDouble(), f[6].toDouble())
            }
    }

    @Test
    fun sharedVectorsMatch() {
        val vectors = loadVectors()
        assertTrue("expected test vectors", vectors.size >= 10)
        for (v in vectors) {
            // Feed them through the Android path: sensors report the opposite direction.
            val g = GradeMath.downFromAndroidGravity((-v.gx).toFloat(), (-v.gy).toFloat(), (-v.gz).toFloat())
            val elevation = GradeMath.elevationDegrees(g[0], g[1], g[2])
            val roll = GradeMath.rollDegrees(g[0], g[1])
            val grade = GradeMath.percentGrade(elevation)
            // Float conversion of the sensor values limits precision to ~1e-5°.
            assertEquals("${v.name} elevation", v.elevation, elevation, 1e-4)
            assertEquals("${v.name} roll", v.roll, roll, 1e-4)
            assertEquals("${v.name} grade", v.grade, grade, max(1e-4, abs(v.grade) * 1e-5))
        }
    }

    @Test
    fun percentAndDegreesRoundTrip() {
        for (p in listOf(-50.0, -8.0, 0.0, 5.0, 12.5, 100.0)) {
            assertEquals(p, GradeMath.percentGrade(GradeMath.degrees(p)), 1e-9)
        }
    }

    @Test
    fun formatIsSignedAndFixedWidth() {
        assertEquals("+08.4", Format.signed(8.4))
        assertEquals("-12.0", Format.signed(-12.0))
        assertEquals("+00.0", Format.signed(-0.01))
    }
}
