package fxc.dev.app.ui.chat

data class ChatItem(
    var message: String = "",
    var date: String = System.currentTimeMillis().toString(),
    var isSentByUser: Boolean = false,
    var isLoading: Boolean = false,
)
