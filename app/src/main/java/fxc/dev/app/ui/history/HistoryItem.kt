package fxc.dev.app.ui.history

data class HistoryItem(
    val id: Long,
    val title: String,
    val description: String,
    val avatarRes: List<Int> = emptyList(),
    val isFavorite: Boolean = false,
)
