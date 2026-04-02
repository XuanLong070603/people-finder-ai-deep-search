package fxc.dev.app.ui.result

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
import fxc.dev.core.domain.model.coin.ScanCoin
import fxc.dev.fox_ads.nativeAd.ItemOrAd

class ResultCoinAdapter(
    private val context: Context,
    private val onClick: (ScanCoin) -> Unit
) : BaseMergedListAdapter<ItemOrAd<ScanCoin>>(
    context,
    diffUtil = ScanCoinDiffUtil,
    adsMargin = Margin( bottom = 16.dpToPx(context)
    )
) {

    override fun onCreateVH(parent: ViewGroup, viewType: Int): ItemVH {
        return ItemCoinBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        ).let(::ItemVH)
    }

    override fun onBindVH(holder: ItemVH, position: Int) {
        val binding = holder.binding as ItemCoinBinding
        val coin = getDataItem(position) as? ScanCoin
        binding.run {
            coin?.run {
                ivCoin.run {
                    loadCircleImage(image.images[0])
                    if (image.images.size == 1) {
                        toggleImages(image.images[0], image.images[0])
                    } else {
                        toggleImages(image.images[0], image.images[1])
                    }
                }
                tvName.text = coin.subtitle
                tvPrice.text = coin.pricingReference
                holder.itemView.safeClickListener {
                    onClick.invoke(coin)
                }
            }
        }
    }

    object ScanCoinDiffUtil : DiffUtil.ItemCallback<ItemOrAd<ScanCoin>>() {
        override fun areItemsTheSame(
            oldItem: ItemOrAd<ScanCoin>,
            newItem: ItemOrAd<ScanCoin>,
        ) = when {
            oldItem is ItemOrAd.Item && newItem is ItemOrAd.Item
                -> oldItem.item.image == newItem.item.image

            oldItem is ItemOrAd.Ad && newItem is ItemOrAd.Ad
                -> oldItem.nativeAd == newItem.nativeAd

            else
                -> oldItem == newItem
        }

        override fun areContentsTheSame(
            oldItem: ItemOrAd<ScanCoin>,
            newItem: ItemOrAd<ScanCoin>,
        ) = when {
            oldItem is ItemOrAd.Item && newItem is ItemOrAd.Item
                -> oldItem.item == newItem.item

            oldItem is ItemOrAd.Ad && newItem is ItemOrAd.Ad
                -> oldItem.nativeAd.headline == newItem.nativeAd.headline

            else
                -> oldItem == newItem
        }
    }
}
