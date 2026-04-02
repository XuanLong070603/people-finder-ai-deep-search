package fxc.dev.app.ui.result

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import fxc.dev.app.databinding.ItemStampBinding
import fxc.dev.app.extensions.dpToPx
import fxc.dev.app.extensions.loadImage
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.base.BaseMergedListAdapter
import fxc.dev.app.ui.base.ItemVH
import fxc.dev.core.domain.model.stamp.ScanStamp
import fxc.dev.fox_ads.nativeAd.ItemOrAd

class ResultStampAdapter(
    private val context: Context,
    private val onClick: (ScanStamp) -> Unit
) : BaseMergedListAdapter<ItemOrAd<ScanStamp>>(
    context,
    diffUtil = ScanStampDiffUtil,
    adsMargin = Margin(
        bottom = 16.dpToPx(context)
    )
) {

    override fun onCreateVH(parent: ViewGroup, viewType: Int): ItemVH {
        return ItemStampBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        ).let(::ItemVH)
    }

    override fun onBindVH(holder: ItemVH, position: Int) {
        val binding = holder.binding as ItemStampBinding
        val stamp = getDataItem(position) as? ScanStamp
        binding.run {
            stamp?.run {
                ivStamp.loadImage(image)
                tvName.text = stamp.title
                tvYear.text = stamp.issuedOn?.split("-")[0]
                holder.itemView.safeClickListener {
                    onClick.invoke(stamp)
                }
            }
        }
    }

    object ScanStampDiffUtil : DiffUtil.ItemCallback<ItemOrAd<ScanStamp>>() {
        override fun areItemsTheSame(
            oldItem: ItemOrAd<ScanStamp>,
            newItem: ItemOrAd<ScanStamp>,
        ) = when {
            oldItem is ItemOrAd.Item && newItem is ItemOrAd.Item
                -> oldItem.item.image == newItem.item.image

            oldItem is ItemOrAd.Ad && newItem is ItemOrAd.Ad
                -> oldItem.nativeAd == newItem.nativeAd

            else
                -> oldItem == newItem
        }

        override fun areContentsTheSame(
            oldItem: ItemOrAd<ScanStamp>,
            newItem: ItemOrAd<ScanStamp>,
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
