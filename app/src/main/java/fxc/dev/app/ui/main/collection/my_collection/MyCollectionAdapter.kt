package fxc.dev.app.ui.main.collection.my_collection

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.PopupWindow
import android.widget.TextView
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import fxc.dev.app.R
import fxc.dev.app.databinding.ItemMyCollectionBinding
import fxc.dev.app.extensions.invisible
import fxc.dev.app.extensions.loadCircleImage
import fxc.dev.app.extensions.visible
import fxc.dev.core.domain.model.coin.Collection
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

typealias CollectionWithSelector = Pair<Collection, Boolean>

class MyCollectionAdapter(
    private val onItemClick: (CollectionWithSelector) -> Unit = {},
    private val onEditNameClick: (Collection) -> Unit = {},
    private val onDeleteClick: (Collection) -> Unit = {},
) : ListAdapter<CollectionWithSelector, MyCollectionAdapter.VHMy>(
    object : DiffUtil.ItemCallback<CollectionWithSelector>() {
        override fun areItemsTheSame(
            oldItem: CollectionWithSelector,
            newItem: CollectionWithSelector
        ): Boolean {
            return oldItem.first.id == newItem.first.id
        }

        override fun areContentsTheSame(
            oldItem: CollectionWithSelector,
            newItem: CollectionWithSelector
        ): Boolean {
            return oldItem == newItem
        }

        override fun getChangePayload(
            oldItem: CollectionWithSelector,
            newItem: CollectionWithSelector
        ): Boolean {
            return oldItem.second != newItem.second
        }
    }
) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VHMy {
        return VHMy(
            ItemMyCollectionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        )

    }

    override fun onBindViewHolder(holder: VHMy, position: Int) {
        holder.bind(getItem(position))
    }

    inner class VHMy(private val binding: ItemMyCollectionBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(item: CollectionWithSelector) = with(binding) {
            ivEmpty.isVisible = item.first.coins.isEmpty()
            tvName.text = item.first.name
            tvQuantity.text = root.context.getString(R.string.d_coins, item.first.coins.size)
            tvTotal.text = item.first.getTotalPrice()
            val formatted = Instant.ofEpochMilli(item.first.createdAt)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("MMMM dd, yyyy", Locale.ENGLISH))
            tvCreate.text = root.context.getString(R.string.update_at_s, formatted)

            val targets = listOf(ivCoin1, ivCoin2, ivCoin3, ivCoin4)
            val urls = item.first.coins.mapNotNull { it.detail.images.getOrNull(0) }

            targets.forEach { it.invisible(); it.setImageDrawable(null) }
            urls.take(4).forEachIndexed { index, url ->
                targets[index].apply {
                    visible()
                    loadCircleImage(url)
                }
            }

            root.setBackgroundResource(
                if (item.second) R.drawable.bg_card_25b
                else R.drawable.bg_card_25
            )

            ivSelected.isVisible = item.second

            btnMore.setOnClickListener {
                showPopupWindow(this, item.first)
            }

            root.setOnClickListener { onItemClick.invoke(item) }
        }
    }

    private fun showPopupWindow(binding: ItemMyCollectionBinding, collection: Collection) {
        val context = binding.root.context

        val popupView = LayoutInflater.from(context)
            .inflate(R.layout.layout_collection_options, binding.root, false)

        val popupWindow = PopupWindow(
            popupView,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            true
        )

        popupWindow.isOutsideTouchable = true
        popupWindow.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())


        popupView.findViewById<TextView>(R.id.tvEdit).setOnClickListener {
            popupWindow.dismiss()
            onEditNameClick.invoke(collection)
        }

        popupView.findViewById<TextView>(R.id.tvDelete).setOnClickListener {
            popupWindow.dismiss()
            onDeleteClick.invoke(collection)
        }

        popupWindow.showAsDropDown(binding.btnMore, -350, -50)
    }
}
