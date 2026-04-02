package fxc.dev.app.ui.search

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import fxc.dev.app.databinding.ItemCoinBinding
import fxc.dev.app.extensions.dpToPx
import fxc.dev.app.extensions.loadCircleImage
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.toggleImages
import fxc.dev.app.ui.base.BaseMergedListAdapter
import fxc.dev.app.ui.base.ItemVH
import fxc.dev.core.domain.model.coin.Coin
import fxc.dev.fox_ads.nativeAd.ItemOrAd

class SearchCoinAdapter(
    private val context: Context,
    private val onClick: ((Coin) -> Unit),
) :
    BaseMergedListAdapter<ItemOrAd<Coin>>(
        context, SearchCoinCallback, adsMargin =
            Margin(
                top = 16.dpToPx(context)
            )
    ) {

    override fun onCreateVH(parent: ViewGroup, viewType: Int): ItemVH =
        ItemCoinBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            .let(::ItemVH)

    override fun onBindVH(holder: ItemVH, position: Int) {
        val binding = holder.binding as ItemCoinBinding
        val coin = getDataItem(position) as? Coin
        binding.run {
            coin?.run {
                ivCoin.run {
                    loadCircleImage(images[0])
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

    object SearchCoinCallback : DiffUtil.ItemCallback<ItemOrAd<Coin>>() {
        override fun areItemsTheSame(
            oldItem: ItemOrAd<Coin>,
            newItem: ItemOrAd<Coin>,
        ): Boolean {
            return when {
                oldItem is ItemOrAd.Item && newItem is ItemOrAd.Item ->
                    oldItem.item.id == newItem.item.id

                oldItem is ItemOrAd.Ad && newItem is ItemOrAd.Ad ->
                    oldItem.nativeAd == newItem.nativeAd

                else -> oldItem == newItem
            }
        }

        override fun areContentsTheSame(
            oldItem: ItemOrAd<Coin>,
            newItem: ItemOrAd<Coin>,
        ): Boolean {
            return when {
                oldItem is ItemOrAd.Item && newItem is ItemOrAd.Item ->
                    oldItem.item == newItem.item

                oldItem is ItemOrAd.Ad && newItem is ItemOrAd.Ad ->
                    oldItem.nativeAd.headline == newItem.nativeAd.headline

                else -> oldItem == newItem
            }
        }
    }
}
