package fxc.dev.app.ui.search

import android.annotation.SuppressLint
import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import fxc.dev.app.databinding.ItemCoinBinding
import fxc.dev.app.extensions.dpToPx
import fxc.dev.app.extensions.loadImage
import fxc.dev.app.extensions.loadImageFlag
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.toggleImages
import fxc.dev.app.ui.base.BaseMergedListAdapter
import fxc.dev.app.ui.base.ItemVH
import fxc.dev.core.domain.model.Coin
import fxc.dev.fox_ads.nativeAd.ItemOrAd

private val diffUtil = object : DiffUtil.ItemCallback<ItemOrAd<Coin>>() {
    override fun areItemsTheSame(
        oldItem: ItemOrAd<Coin>,
        newItem: ItemOrAd<Coin>,
    ) = when (oldItem) {
        is ItemOrAd.Item if newItem is ItemOrAd.Item
            -> oldItem.item.id == newItem.item.id

        is ItemOrAd.Ad if newItem is ItemOrAd.Ad
            -> oldItem.nativeAd == newItem.nativeAd

        else -> oldItem == newItem
    }

    override fun areContentsTheSame(
        oldItem: ItemOrAd<Coin>,
        newItem: ItemOrAd<Coin>,
    ) = when (oldItem) {
        is ItemOrAd.Item if newItem is ItemOrAd.Item
            -> oldItem.item == newItem.item

        is ItemOrAd.Ad if newItem is ItemOrAd.Ad
            -> oldItem.nativeAd.headline == newItem.nativeAd.headline

        else -> oldItem == newItem
    }
}

class SearchAdapter(
    private val context: Context,
    private val onClick: ((Coin) -> Unit),
) :
    BaseMergedListAdapter<ItemOrAd<Coin>>(
        context, diffUtil, adsMargin =
            Margin(
                top = 16.dpToPx(context)
            )
    ) {

    override fun onCreateVH(parent: ViewGroup, viewType: Int): ItemVH =
        ItemCoinBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            .let(::ItemVH)

    @SuppressLint("SetTextI18n")
    override fun onBindVH(holder: ItemVH, position: Int) {
        val binding = holder.binding as ItemCoinBinding
        val coin = getDataItem(position) as? Coin
        binding.run {
            coin?.run {
                ivCoin.run {
                    loadImage(images[0])
                    if (images.size == 1) {
                        toggleImages(images[0], images[0])
                    } else {
                        toggleImages(images[0], images[1])
                    }
                }
                tvName.text = coin.title
                tvPrice.text = coin.pricingReference
                holder.itemView.safeClickListener {
                    onClick.invoke(coin)
                }
            }
        }
    }
}