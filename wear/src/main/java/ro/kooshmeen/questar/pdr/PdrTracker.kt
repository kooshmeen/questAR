package ro.kooshmeen.questar.pdr

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pedestrian dead reckoning: each detected step moves the position one step length along the current heading.
 * Frame: origin = where tracking started, +y = the direction the watch faced then, +x = to the right.
 */
class PdrTracker(context: Context, private val onStep: (PdrStep) -> Unit) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val stepDetector = StepDetector()
    private val rotationMatrix = FloatArray(9)

    private var stepLength = 0.0
    private var startYaw: Double? = null
    private var lastHeading = 0.0
    // headings since the last step, summed as unit vectors => arm sway averages out and 359° + 1° doesn't give 180°
    private var headingSin = 0.0
    private var headingCos = 0.0
    private var x = 0.0
    private var y = 0.0
    private var stepCount = 0

    fun start(stepLengthMeters: Double) {
        stop()
        stepLength = stepLengthMeters
        startYaw = null
        lastHeading = 0.0
        headingSin = 0.0
        headingCos = 0.0
        x = 0.0
        y = 0.0
        stepCount = 0
        stepDetector.reset()

        // the game variant skips the magnetometer, which indoor steel and electronics throw off
        val rotation = sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (rotation == null || accelerometer == null) {
            Log.w(TAG, "Missing sensor: rotation=$rotation accelerometer=$accelerometer")
        }
        val handler = Handler(Looper.getMainLooper())
        if (rotation != null) {
            sensorManager.registerListener(this, rotation, SensorManager.SENSOR_DELAY_GAME, handler)
        }
        if (accelerometer != null) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME, handler)
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_GAME_ROTATION_VECTOR, Sensor.TYPE_ROTATION_VECTOR -> onRotation(event.values)
            Sensor.TYPE_ACCELEROMETER -> {
                val v = event.values
                if (stepDetector.onAccelerometer(event.timestamp, v[0], v[1], v[2])) onStepDetected()
            }
        }
    }

    private fun onRotation(values: FloatArray) {
        SensorManager.getRotationMatrixFromVector(rotationMatrix, values)
        // only the change since start is used => keep the arm posture from start
        val yaw = watchYaw(rotationMatrix) ?: return
        var reference = startYaw
        if (reference == null) {
            reference = yaw
            startYaw = yaw
        }
        val heading = yaw - reference
        lastHeading = heading
        headingSin += sin(heading)
        headingCos += cos(heading)
    }

    private fun onStepDetected() {
        val heading = if (headingSin == 0.0 && headingCos == 0.0) lastHeading else atan2(headingSin, headingCos)
        headingSin = 0.0
        headingCos = 0.0
        x += stepLength * sin(heading)
        y += stepLength * cos(heading)
        stepCount++
        val headingDeg = Math.toDegrees(atan2(sin(heading), cos(heading)))
        onStep(PdrStep(stepCount, System.currentTimeMillis(), x, y, headingDeg))
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private companion object {
        const val TAG = "PdrTracker"
    }
}
