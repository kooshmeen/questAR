package ro.kooshmeen.questar.pdr

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Naive inertial navigation, the baseline for PDR: acceleration integrated twice, deliberately no drift
 * correction. Same frame as PdrTracker, plus +z = up.
 */
class InertialTracker(context: Context, private val onFix: (InertialFix) -> Unit) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationMatrix = FloatArray(9)

    private var hasStartFrame = false
    private var startCos = 1.0
    private var startSin = 0.0
    private val accel = DoubleArray(3)
    private val lastAccel = DoubleArray(3)
    private val velocity = DoubleArray(3)
    private val position = DoubleArray(3)
    private var lastSampleNs = 0L
    private var lastFixNs = 0L
    private var fixCount = 0

    fun start() {
        stop()
        hasStartFrame = false
        lastAccel.fill(0.0)
        velocity.fill(0.0)
        position.fill(0.0)
        lastSampleNs = 0L
        lastFixNs = 0L
        fixCount = 0

        val rotation = sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val linear = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
        if (rotation == null || linear == null) {
            Log.w(TAG, "Missing sensor: rotation=$rotation linearAcceleration=$linear")
        }
        val handler = Handler(Looper.getMainLooper())
        if (rotation != null) {
            sensorManager.registerListener(this, rotation, SensorManager.SENSOR_DELAY_GAME, handler)
        }
        // integration error grows with the time step => sampled faster than for PDR
        if (linear != null) {
            sensorManager.registerListener(this, linear, SAMPLING_PERIOD_US, handler)
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_GAME_ROTATION_VECTOR, Sensor.TYPE_ROTATION_VECTOR -> onRotation(event.values)
            Sensor.TYPE_LINEAR_ACCELERATION -> onLinearAcceleration(event.timestamp, event.values)
        }
    }

    private fun onRotation(values: FloatArray) {
        SensorManager.getRotationMatrixFromVector(rotationMatrix, values)
        if (hasStartFrame) return
        // same reference as PdrTracker => both tracks share one frame
        val yaw = watchYaw(rotationMatrix) ?: return
        startCos = cos(yaw)
        startSin = sin(yaw)
        hasStartFrame = true
    }

    private fun onLinearAcceleration(timestampNs: Long, v: FloatArray) {
        if (!hasStartFrame) return
        val r = rotationMatrix
        val east = (r[0] * v[0] + r[1] * v[1] + r[2] * v[2]).toDouble()
        val north = (r[3] * v[0] + r[4] * v[1] + r[5] * v[2]).toDouble()
        accel[0] = east * startCos - north * startSin
        accel[1] = east * startSin + north * startCos
        accel[2] = (r[6] * v[0] + r[7] * v[1] + r[8] * v[2]).toDouble()

        if (lastSampleNs == 0L) {
            lastSampleNs = timestampNs
            lastFixNs = timestampNs
            accel.copyInto(lastAccel)
            return
        }
        val dt = (timestampNs - lastSampleNs) / 1e9
        lastSampleNs = timestampNs
        for (i in 0..2) {
            val newVelocity = velocity[i] + (lastAccel[i] + accel[i]) / 2 * dt
            position[i] += (velocity[i] + newVelocity) / 2 * dt
            velocity[i] = newVelocity
            lastAccel[i] = accel[i]
        }

        // a message per sample would flood the Data Layer
        if (timestampNs - lastFixNs < FIX_INTERVAL_NS) return
        lastFixNs = timestampNs
        fixCount++
        onFix(InertialFix(fixCount, System.currentTimeMillis(), cm(position[0]), cm(position[1]), cm(position[2])))
    }

    private fun cm(meters: Double) = (meters * 100).roundToInt()

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private companion object {
        const val TAG = "InertialTracker"
        const val SAMPLING_PERIOD_US = 10_000 // 100 Hz, below the 200 Hz cap that needs HIGH_SAMPLING_RATE_SENSORS
        const val FIX_INTERVAL_NS = 200_000_000L
    }
}
