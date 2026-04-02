package fxc.dev.app.widgets

import android.content.Context
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatTextView
import kotlinx.coroutines.*
import kotlinx.coroutines.launch
import kotlin.ranges.until
import kotlin.text.substring

class TypingTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : AppCompatTextView(context, attrs) {

    private var typingJob: Job? = null
    private var currentIndex: Int = 0

    fun startTyping(
        fullText: String,
        delayMillis: Long = 20L,
        scope: CoroutineScope,
        startIndex: Int = 0,
        onCharTyped: ((index: Int) -> Unit)? = null,
        onComplete: (() -> Unit)? = null
    ) {
        typingJob?.cancel()
        currentIndex = startIndex

        typingJob = scope.launch {
            text = if (startIndex > 0) {
                fullText.substring(0, startIndex)
            } else {
                ""
            }

            for (i in startIndex until fullText.length) {
                text = fullText.substring(0, i + 1)
                currentIndex = i + 1
                onCharTyped?.invoke(currentIndex)
                delay(delayMillis)
            }

            onComplete?.invoke()
        }
    }

    fun stopTyping() {
        typingJob?.cancel()
        typingJob = null
    }

    fun isTyping(): Boolean = typingJob?.isActive == true

}
