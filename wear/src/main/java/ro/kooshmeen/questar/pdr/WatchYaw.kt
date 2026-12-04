package ro.kooshmeen.questar.pdr

import kotlin.math.atan2
import kotlin.math.hypot

private const val MIN_HORIZONTAL = 0.3

// yaw of the watch's 12 o'clock axis, world frame; null when it's near vertical => yaw is noise
internal fun watchYaw(rotationMatrix: FloatArray): Double? {
    val east = rotationMatrix[1].toDouble()
    val north = rotationMatrix[4].toDouble()
    if (hypot(east, north) < MIN_HORIZONTAL) return null
    return atan2(east, north)
}
