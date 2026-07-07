package fxc.dev.app.ui.history

import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.ViewGroup
import android.view.ViewConfiguration
import android.view.animation.DecelerateInterpolator
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import fxc.dev.app.R
import fxc.dev.app.databinding.ItemHistoryBinding
import fxc.dev.app.extensions.safeClickListener

class HistoryAdapter(
    private val onFavoriteClick: (HistoryItem) -> Unit,
    private val onDeleteClick: (HistoryItem) -> Unit,
) : ListAdapter<HistoryItem, HistoryAdapter.VH>(HistoryDiffCallback) {

    private var openItemId: Long? = null

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        holder.bind(
            item = item,
            isOpen = openItemId == item.id,
            onFavoriteClick = onFavoriteClick,
            onDeleteClick = { history ->
                closeOpenItem()
                onDeleteClick(history)
            },
            onSwipeOpened = { itemId, _ ->
                val previousOpenItemId = openItemId
                openItemId = itemId
                previousOpenItemId?.let(::notifyItemById)
            },
            onSwipeClosed = { itemId ->
                if (openItemId == itemId) {
                    openItemId = null
                }
            },
        )
    }

    fun closeOpenItem() {
        val itemId = openItemId ?: return
        openItemId = null
        notifyItemById(itemId)
    }

    private fun notifyItemById(itemId: Long) {
        val position = currentList.indexOfFirst { it.id == itemId }
        if (position != -1) {
            notifyItemChanged(position)
        }
    }

    class VH(private val binding: ItemHistoryBinding) : RecyclerView.ViewHolder(binding.root) {

        private val touchSlop = ViewConfiguration
            .get(binding.root.context)
            .scaledTouchSlop
        private val revealGap = binding.root.resources.getDimensionPixelSize(R.dimen.dimen_4).toFloat()
        private val swipeInterpolator = DecelerateInterpolator()
        private var downX = 0f
        private var downY = 0f
        private var startTranslationX = 0f
        private var isDragging = false

        fun bind(
            item: HistoryItem,
            isOpen: Boolean,
            onFavoriteClick: (HistoryItem) -> Unit,
            onDeleteClick: (HistoryItem) -> Unit,
            onSwipeOpened: (Long, Int) -> Unit,
            onSwipeClosed: (Long) -> Unit,
        ) {
            binding.tvName.text = item.title
            binding.tvDescription.text = item.description
            binding.btnFavorite.setImageResource(
                if (item.isFavorite) R.drawable.ic_history_star_filled else R.drawable.ic_setting_star
            )
            binding.btnFavorite.contentDescription = binding.root.context.getString(
                if (item.isFavorite) R.string.history_remove_favorite else R.string.history_mark_favorite
            )

            val avatarViews = listOf(binding.ivAvatar1, binding.ivAvatar2, binding.ivAvatar3)
            avatarViews.forEachIndexed { index, imageView ->
                val avatarRes = item.avatarRes.getOrNull(index)
                imageView.isVisible = avatarRes != null
                avatarRes?.let(imageView::setImageResource)
            }
            binding.layoutAvatars.isVisible = item.avatarRes.isNotEmpty()

            val revealDistance = getRevealDistance()
            binding.layoutContent.translationX = if (isOpen) -revealDistance else 0f
            binding.layoutDelete.isVisible = isOpen
            binding.layoutDelete.contentDescription = binding.root.context.getString(R.string.history_delete)

            binding.btnFavorite.safeClickListener {
                onFavoriteClick(item)
            }
            binding.layoutDelete.safeClickListener {
                onDeleteClick(item)
            }
            binding.layoutContent.setOnTouchListener { _, event ->
                handleSwipeTouch(
                    event = event,
                    item = item,
                    onSwipeOpened = onSwipeOpened,
                    onSwipeClosed = onSwipeClosed,
                )
            }
        }

        private fun handleSwipeTouch(
            event: MotionEvent,
            item: HistoryItem,
            onSwipeOpened: (Long, Int) -> Unit,
            onSwipeClosed: (Long) -> Unit,
        ): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    binding.layoutContent.animate().cancel()
                    downX = event.rawX
                    downY = event.rawY
                    startTranslationX = binding.layoutContent.translationX
                    isDragging = false
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY
                    if (!isDragging && kotlin.math.abs(dx) > touchSlop && kotlin.math.abs(dx) > kotlin.math.abs(dy)) {
                        isDragging = true
                        binding.root.parent?.requestDisallowInterceptTouchEvent(true)
                        binding.layoutDelete.isVisible = true
                    }
                    if (isDragging) {
                        binding.layoutContent.translationX =
                            (startTranslationX + dx).coerceIn(-getRevealDistance(), 0f)
                        return true
                    }
                }

                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL -> {
                    if (isDragging) {
                        val shouldOpen = binding.layoutContent.translationX <= -getRevealDistance() * OPEN_THRESHOLD
                        animateSwipe(
                            isOpen = shouldOpen,
                            itemId = item.id,
                            onSwipeOpened = onSwipeOpened,
                            onSwipeClosed = onSwipeClosed,
                        )
                        binding.root.parent?.requestDisallowInterceptTouchEvent(false)
                        isDragging = false
                        return true
                    }
                }
            }
            return false
        }

        private fun animateSwipe(
            isOpen: Boolean,
            itemId: Long,
            onSwipeOpened: (Long, Int) -> Unit,
            onSwipeClosed: (Long) -> Unit,
        ) {
            val targetTranslationX = if (isOpen) -getRevealDistance() else 0f
            if (isOpen) {
                binding.layoutDelete.isVisible = true
                onSwipeOpened(itemId, bindingAdapterPosition)
            } else {
                onSwipeClosed(itemId)
            }
            binding.layoutContent.animate()
                .translationX(targetTranslationX)
                .setDuration(SWIPE_ANIMATION_DURATION_MS)
                .setInterpolator(swipeInterpolator)
                .withEndAction {
                    binding.layoutDelete.isVisible = isOpen
                }
                .start()
        }

        private fun getRevealDistance(): Float {
            val deleteWidth = if (binding.layoutDelete.width > 0) {
                binding.layoutDelete.width.toFloat()
            } else {
                binding.root.resources.getDimensionPixelSize(R.dimen.dimen_44).toFloat()
            }
            return deleteWidth + revealGap
        }

        companion object {
            private const val OPEN_THRESHOLD = 0.45f
            private const val SWIPE_ANIMATION_DURATION_MS = 180L
        }
    }

    object HistoryDiffCallback : DiffUtil.ItemCallback<HistoryItem>() {
        override fun areItemsTheSame(oldItem: HistoryItem, newItem: HistoryItem): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: HistoryItem, newItem: HistoryItem): Boolean {
            return oldItem == newItem
        }
    }
}
