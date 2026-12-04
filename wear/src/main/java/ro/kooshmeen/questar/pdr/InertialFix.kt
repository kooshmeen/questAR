package ro.kooshmeen.questar.pdr

/** Position from integrating acceleration twice, cm from the start point, same frame as PdrStep (+z = up). */
data class InertialFix(
    val index: Int,
    val timestampMs: Long,
    val xCm: Int,
    val yCm: Int,
    val zCm: Int
) {
    // parsed in mobile module; format must match
    fun toPayload(): ByteArray = "$index,$timestampMs,$xCm,$yCm,$zCm".toByteArray()
}
