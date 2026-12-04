package ro.kooshmeen.questar.pdr

import kotlin.math.sqrt

/** Counts steps as peaks in the accelerometer magnitude, so it doesn't care how the wrist is turned. */
class StepDetector {

    private var baseline = GRAVITY
    private var smoothed = 0f
    private var lastSampleNs = 0L
    private var lastStepNs = 0L
    private var inPeak = false

    fun reset() {
        baseline = GRAVITY
        smoothed = 0f
        lastSampleNs = 0L
        lastStepNs = 0L
        inPeak = false
    }

    /** True on the sample that closes a step's peak. */
    fun onAccelerometer(timestampNs: Long, x: Float, y: Float, z: Float): Boolean {
        // time-based filters => same behaviour whatever rate the watch actually delivers
        val dt = if (lastSampleNs == 0L) 0.02f else ((timestampNs - lastSampleNs) / 1e9f).coerceIn(0.001f, 0.1f)
        lastSampleNs = timestampNs

        val magnitude = sqrt(x * x + y * y + z * z)
        // slow average follows gravity + sensor bias, fast one strips hand jitter
        baseline += dt / (BASELINE_TAU_S + dt) * (magnitude - baseline)
        smoothed += dt / (SMOOTH_TAU_S + dt) * ((magnitude - baseline) - smoothed)

        if (!inPeak) {
            if (smoothed > PEAK_THRESHOLD) inPeak = true
            return false
        }
        if (smoothed > 0f) return false
        inPeak = false
        // heel strike + rebound can give two peaks => anything closer is the same step
        if (timestampNs - lastStepNs < MIN_STEP_INTERVAL_NS) return false
        lastStepNs = timestampNs
        return true
    }

    private companion object {
        const val GRAVITY = 9.81f
        const val BASELINE_TAU_S = 1.0f
        const val SMOOTH_TAU_S = 0.05f
        const val PEAK_THRESHOLD = 1.0f // m/s^2 above baseline
        const val MIN_STEP_INTERVAL_NS = 300_000_000L
    }
}
