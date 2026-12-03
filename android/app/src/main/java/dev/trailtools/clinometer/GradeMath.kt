// PARITY: twin of ios/Clinometer/GradeMath.swift
package dev.trailtools.clinometer

import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Pure math for turning the gravity vector into sighting angles.
 * PARITY: mirrors ios/Clinometer/GradeMath.swift and is checked against
 * shared/test-vectors/grade-math.csv by the unit tests on both platforms.
 *
 * Device axes (same on iOS and Android, phone in portrait):
 *   +x → right edge, +y → top edge, +z → out of the screen toward the user.
 * The back camera looks along −z.
 *
 * These functions take the gravity vector pointing DOWN (iOS convention).
 * Android's TYPE_GRAVITY sensor reports the opposite direction, so use
 * [downFromAndroidGravity] first.
 */
object GradeMath {

    /** Android sensors report +9.81 "up" when at rest; flip to point down. */
    fun downFromAndroidGravity(x: Float, y: Float, z: Float): DoubleArray =
        doubleArrayOf(-x.toDouble(), -y.toDouble(), -z.toDouble())

    /** Elevation of the camera's line of sight above the horizon, degrees. Positive = uphill. */
    fun elevationDegrees(gx: Double, gy: Double, gz: Double): Double {
        val horizontal = sqrt(gx * gx + gy * gy)
        return Math.toDegrees(atan2(gz, horizontal))
    }

    /** Sideways tilt in degrees. 0 = plumb; positive when the right edge is lower. */
    fun rollDegrees(gx: Double, gy: Double): Double = Math.toDegrees(atan2(gx, -gy))

    fun percentGrade(fromDegrees: Double): Double = tan(Math.toRadians(fromDegrees)) * 100

    fun degrees(fromPercent: Double): Double = Math.toDegrees(atan(fromPercent / 100))

    fun mean(values: List<Double>): Double = if (values.isEmpty()) 0.0 else values.sum() / values.size

    fun standardDeviation(values: List<Double>): Double {
        if (values.size < 2) return 0.0
        val m = mean(values)
        val variance = values.sumOf { (it - m) * (it - m) } / (values.size - 1)
        return sqrt(variance)
    }
}
