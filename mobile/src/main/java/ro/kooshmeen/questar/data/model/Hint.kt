package ro.kooshmeen.questar.data.model

data class Hint(
    val id: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val text: String = "",
    val arAnchorId: String? = null
)
