package ro.kooshmeen.questar.data.model

/** Sample of the watch's inertial baseline: cm from the start point, same frame as PdrStep,
 * +x = right, +y = forward, +z = up. */
data class InertialFix(
    val index: Int,
    val timestampMs: Long,
    val xCm: Int,
    val yCm: Int,
    val zCm: Int
) {
    companion object {
        // mirrors InertialFix.toPayload in the wear module
        fun fromPayload(payload: ByteArray): InertialFix? {
            val parts = String(payload).split(',')
            if (parts.size != 5) return null
            try {
                return InertialFix(parts[0].toInt(), parts[1].toLong(), parts[2].toInt(), parts[3].toInt(), parts[4].toInt())
            } catch (e: NumberFormatException) {
                return null
            }
        }
    }
}
