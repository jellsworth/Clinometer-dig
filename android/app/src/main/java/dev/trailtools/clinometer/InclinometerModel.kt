// PARITY: twin of ios/Clinometer/InclinometerModel.swift
package dev.trailtools.clinometer

import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import kotlin.math.pow

/**
 * Reads the motion sensors and publishes the sighting angle.
 *
 * - Smoothing: a light low-pass filter on the gravity vector for the live display.
 * - Steadiness: standard deviation of the unfiltered angle over the last ~0.5 s.
 * - Hold: freezes the reading as the average of that 0.5 s window.
 * - Zero offset: corrects camera/sensor misalignment in this particular phone.
 *
 * Android delivers sensor events at a device-dependent rate, so smoothing and
 * the window are scaled by real elapsed time to behave like iOS at 60 Hz.
 *
 * It's a ViewModel so a HOLD survives Activity recreation (dark-mode switch,
 * fold/unfold, etc.); on iOS the @State model survives those on its own.
 */
class InclinometerModel(application: Application) : AndroidViewModel(application), SensorEventListener {

    object Tuning {
        // PARITY: must match shared/design-tokens.json
        const val sampleRate: Double = 60.0
        const val smoothing: Double = 0.12          // low-pass factor per 1/60 s
        const val windowSize = 30                   // 0.5 s at 60 Hz
        const val steadyThreshold: Double = 0.15    // degrees
    }

    private val sensorManager = application.getSystemService(SensorManager::class.java)
    private val sensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
        ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val prefs = application.getSharedPreferences("clinometer", Context.MODE_PRIVATE)

    // Published state
    var isAvailable by mutableStateOf(sensor != null); private set
    /** Filtered elevation in degrees, before the zero offset is applied. */
    var rawElevation by mutableDoubleStateOf(0.0); private set
    var roll by mutableDoubleStateOf(0.0); private set
    /** Standard deviation (degrees) of recent samples. Lower is steadier. */
    var jitter by mutableDoubleStateOf(1.0); private set
    /** Held reading in degrees (zero offset applied), or null when live. */
    var heldElevation by mutableStateOf<Double?>(null); private set
    var zeroOffset by mutableDoubleStateOf(
        java.lang.Double.longBitsToDouble(prefs.getLong(OFFSET_KEY, 0L))
    ); private set
    /** Tracked explicitly (not inferred from zeroOffset != 0) so a zero taken at exactly 0° still counts as set. */
    var isZeroed by mutableStateOf(
        // Installs from before the flag existed: a non-zero stored offset means zeroed.
        if (prefs.contains(ZEROED_KEY)) prefs.getBoolean(ZEROED_KEY, false) else zeroOffset != 0.0
    ); private set

    // Derived
    val elevation: Double get() = heldElevation ?: (rawElevation - zeroOffset)
    val grade: Double get() = GradeMath.percentGrade(elevation)
    val isHeld: Boolean get() = heldElevation != null
    val isSteady: Boolean get() = jitter < Tuning.steadyThreshold

    // Internals
    private var filtered: DoubleArray? = null
    private var lastTimestampNs = 0L
    private val window = ArrayDeque<Pair<Long, Double>>()   // (timestampNs, elevation)

    fun start() {
        val s = sensor ?: return
        val periodUs = (1_000_000 / Tuning.sampleRate).toInt()
        sensorManager?.registerListener(this, s, periodUs)
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
        filtered = null
        lastTimestampNs = 0L
    }

    fun toggleHold() {
        heldElevation = if (heldElevation != null) null else windowMean() - zeroOffset
    }

    /** Call while sighting a mark known to be level with the lens. */
    fun setZeroFromCurrentSight() {
        zeroOffset = windowMean()
        isZeroed = true
        saveOffset()
        heldElevation = null
    }

    /** One-tap ZERO button: clears an active zero, otherwise sets it from the current sight. */
    fun toggleZero() {
        if (isZeroed) clearZero() else setZeroFromCurrentSight()
    }

    fun clearZero() {
        zeroOffset = 0.0
        isZeroed = false
        saveOffset()
    }

    private fun windowMean() = GradeMath.mean(window.map { it.second })

    private fun saveOffset() {
        prefs.edit {
            putLong(OFFSET_KEY, java.lang.Double.doubleToRawLongBits(zeroOffset))
            putBoolean(ZEROED_KEY, isZeroed)
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        val g = GradeMath.downFromAndroidGravity(event.values[0], event.values[1], event.values[2])
        val t = event.timestamp

        // Time-scaled low-pass: equals `smoothing` per sample at exactly 60 Hz.
        val prev = filtered
        val f = if (prev == null || lastTimestampNs == 0L) {
            g
        } else {
            val dtSamples = (t - lastTimestampNs) / 1e9 * Tuning.sampleRate
            val alpha = 1 - (1 - Tuning.smoothing).pow(dtSamples.coerceIn(0.0, 10.0))
            DoubleArray(3) { i -> prev[i] + (g[i] - prev[i]) * alpha }
        }
        filtered = f
        lastTimestampNs = t

        val instant = GradeMath.elevationDegrees(g[0], g[1], g[2])
        window.addLast(t to instant)
        val windowNs = (Tuning.windowSize / Tuning.sampleRate * 1e9).toLong()
        while (window.isNotEmpty() && t - window.first().first > windowNs) window.removeFirst()

        rawElevation = GradeMath.elevationDegrees(f[0], f[1], f[2])
        roll = GradeMath.rollDegrees(f[0], f[1])
        jitter = GradeMath.standardDeviation(window.map { it.second })
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onCleared() {
        stop()
    }

    private companion object {
        const val OFFSET_KEY = "zeroOffsetDegrees"
        const val ZEROED_KEY = "zeroIsSet"
    }
}
