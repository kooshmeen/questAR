package ro.kooshmeen.questar.data.model

/** One step from the watch's dead reckoning: meters from the start point, +y = forward, +x = right. */
data class PdrStep(
    val index: Int,
    val timestampMs: Long,
    val x: Double,
    val y: Double,
    val headingDeg: Double
) {
    companion object {
        // mirrors PdrStep.toPayload in the wear module
        fun fromPayload(payload: ByteArray): PdrStep? {
            val parts = String(payload).split(',')
            if (parts.size != 5) return null
            try {
                return PdrStep(parts[0].toInt(), parts[1].toLong(), parts[2].toDouble(), parts[3].toDouble(), parts[4].toDouble())
            } catch (e: NumberFormatException) {
                return null
            }
        }
    }
}
