package fxc.dev.app.ui.chat

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import fxc.dev.app.R
import fxc.dev.app.databinding.ItemChatEverythingUserBinding
import fxc.dev.app.databinding.ItemChatEverythingAiBinding
import fxc.dev.app.extensions.gone
import fxc.dev.app.extensions.visible
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ChatAdapter(
    private val scope: CoroutineScope,
    private val onStart: (() -> Unit)? = null,
    private val onCompleteAnswer: ((Int) -> Unit)? = null,
) : ListAdapter<ChatItem, RecyclerView.ViewHolder>(ChatItemDiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_USER -> {
                val binding =
                    ItemChatEverythingUserBinding.inflate(inflater, parent, false)
                UserViewHolder(binding)
            }

            TYPE_AI -> {
                val binding = ItemChatEverythingAiBinding.inflate(inflater, parent, false)
                AiViewHolder(binding)
            }

            else -> error("Unknown viewType $viewType")
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val item = getItem(position)
        when (holder) {
            is UserViewHolder -> holder.bind(item)
            is AiViewHolder -> holder.bind(item)
        }
    }

    override fun getItemViewType(position: Int): Int {
        return if (getItem(position).isSentByUser) TYPE_USER else TYPE_AI
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        super.onViewRecycled(holder)
    }

    inner class UserViewHolder(private val binding: ItemChatEverythingUserBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(data: ChatItem) {
            binding.tvUser.text = data.message
        }
    }

    inner class AiViewHolder(val binding: ItemChatEverythingAiBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(data: ChatItem) = binding.run {
            if (data.isLoading) {
                tvMeasure.text = ""
                tvAI.gone()
                tvLoading.visible()
                tvLoading.startTypingDots(scope)
            } else {
                tvMeasure.text = data.message
                tvLoading.stopTypingDots()
                tvLoading.gone()
                tvAI.visible()
                onStart?.invoke()
                tvAI.text = data.message
                onCompleteAnswer?.invoke(bindingAdapterPosition)

//                if (data.isAnimated) {
//                } else {
//                    tvAI.startTyping(
//                        fullText = data.message,
//                        startIndex = data.animatedUntilCharIndex,
//                        scope = scope,
//                        onCharTyped = {
//                            onCharTyped?.invoke(bindingAdapterPosition, it)
//                        },
//                        onComplete = {
//                            onCompleteAnswer?.invoke(bindingAdapterPosition)
//                        }
//                    )
//                }
            }
        }
    }

    fun TextView.startTypingDots(scope: CoroutineScope) {
        val job = scope.launch {
            var dotCount = 0
            while (isActive) {
                text = ".".repeat(dotCount + 1)
                dotCount = (dotCount + 1) % 3
                delay(500L)
            }
        }
        setTag(R.id.tag_typing_dots_job, job)
    }

    fun TextView.stopTypingDots() {
        val job = getTag(R.id.tag_typing_dots_job) as? Job
        job?.cancel()
        setTag(R.id.tag_typing_dots_job, null)
    }

    object ChatItemDiffCallback : DiffUtil.ItemCallback<ChatItem>() {
        override fun areItemsTheSame(oldItem: ChatItem, newItem: ChatItem): Boolean {
            return oldItem.date == newItem.date
        }

        override fun areContentsTheSame(oldItem: ChatItem, newItem: ChatItem): Boolean {
            return oldItem == newItem
        }
    }

    companion object {
        private const val TYPE_USER = 0
        private const val TYPE_AI = 1
    }
}


