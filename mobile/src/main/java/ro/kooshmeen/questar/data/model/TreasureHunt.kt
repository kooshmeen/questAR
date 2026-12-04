package ro.kooshmeen.questar.data.model

data class TreasureHunt(
    val id: String = "",
    val name: String = "",
    val isOrdered: Boolean = true,
    val hints: List<Hint> = emptyList()
)
