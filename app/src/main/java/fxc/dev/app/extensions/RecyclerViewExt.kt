package fxc.dev.app.extensions

import androidx.recyclerview.widget.RecyclerView


fun RecyclerView.scrollToBottom(isSmooth: Boolean = false) {
    post {
        val offset = computeVerticalScrollRange() - height
        if (offset > 0) {
            if (isSmooth) {
                smoothScrollBy(0, offset)
            } else {
                scrollBy(0, offset)
            }
        }
    }
}
