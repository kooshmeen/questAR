package ro.kooshmeen.questar.pdr

/** Position after a step, meters from the start point; heading in degrees, clockwise from the start direction. */
data class PdrStep(
    val index: Int,
    val timestampMs: Long,
    val x: Double,
    val y: Double,
    val headingDeg: Double
) {
    // parsed by PdrStep.fromPayload in the mobile module
    fun toPayload(): ByteArray = "$index,$timestampMs,$x,$y,$headingDeg".toByteArray()
}
