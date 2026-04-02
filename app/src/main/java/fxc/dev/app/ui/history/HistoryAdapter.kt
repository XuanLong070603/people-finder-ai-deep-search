package fxc.dev.app.ui.history

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.PopupWindow
import android.widget.TextView
import androidx.core.graphics.drawable.toDrawable
import androidx.recyclerview.widget.DiffUtil
import com.google.android.material.divider.MaterialDivider
import fxc.dev.app.R
import fxc.dev.app.databinding.ItemCoinBinding
import fxc.dev.app.extensions.dpToPx
import fxc.dev.app.extensions.gone
import fxc.dev.app.extensions.loadCircleImage
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.visible
import fxc.dev.app.ui.base.BaseMergedListAdapter
import fxc.dev.app.ui.base.ItemVH
import fxc.dev.core.domain.model.coin.CollectionCoin
import fxc.dev.fox_ads.nativeAd.ItemOrAd

class HistoryAdapter(
    private val context: Context,
    private val onItemClick: (CollectionCoin) -> Unit,
    private val onDeleteClick: (CollectionCoin) -> Unit,
) :
    BaseMergedListAdapter<ItemOrAd<CollectionCoin>>(
        context, HistoryCallback,
        Margin(bottom = 16.dpToPx(context))
    ) {
    override fun onCreateVH(parent: ViewGroup, viewType: Int): ItemVH =
        ItemCoinBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            .let(::ItemVH)

    override fun onBindVH(holder: ItemVH, position: Int) {
        val binding = holder.binding as ItemCoinBinding
        val item = getDataItem(position) as CollectionCoin

        binding.ivCoin.run {
            if (item.detail.images.isNotEmpty()) {
                val firstImage = item.detail.images.first()
                loadCircleImage(firstImage)
            }
        }

        binding.tvName.text = item.title

        binding.tvPrice.text = item.pricingReference

        binding.btnMore.visible()

        binding.btnMore.safeClickListener {
            showPopupWindow(binding, item)
        }

        binding.root.safeClickListener {
            onItemClick.invoke(item)
        }
    }

    private fun showPopupWindow(binding: ItemCoinBinding, collectionCoin: CollectionCoin) {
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

        popupView.findViewById<TextView>(R.id.tvEdit).gone()

        popupView.findViewById<MaterialDivider>(R.id.dividerPopup).gone()

        popupView.findViewById<TextView>(R.id.tvDelete).apply {
            text = context.getString(R.string.delete_this_coin)
            setOnClickListener {
                popupWindow.dismiss()
                onDeleteClick.invoke(collectionCoin)
            }
        }

        popupWindow.showAsDropDown(binding.btnMore, -350, -50)
    }

    object HistoryCallback : DiffUtil.ItemCallback<ItemOrAd<CollectionCoin>>() {
        override fun areItemsTheSame(
            oldItem: ItemOrAd<CollectionCoin>,
            newItem: ItemOrAd<CollectionCoin>,
        ): Boolean {
            if (oldItem is ItemOrAd.Item && newItem is ItemOrAd.Item) {
                return oldItem.item.id == newItem.item.id
            }

            if (oldItem is ItemOrAd.Ad && newItem is ItemOrAd.Ad) {
                return oldItem.nativeAd == newItem.nativeAd
            }

            return false
        }

        override fun areContentsTheSame(
            oldItem: ItemOrAd<CollectionCoin>,
            newItem: ItemOrAd<CollectionCoin>,
        ): Boolean {
            if (oldItem is ItemOrAd.Item && newItem is ItemOrAd.Item) {
                return oldItem.item == newItem.item
            }

            if (oldItem is ItemOrAd.Ad && newItem is ItemOrAd.Ad) {
                return oldItem.nativeAd.headline == newItem.nativeAd.headline
            }

            return false
        }
    }
}
