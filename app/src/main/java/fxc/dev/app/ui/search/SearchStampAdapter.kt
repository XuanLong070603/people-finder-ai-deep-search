package fxc.dev.app.ui.search

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import fxc.dev.app.databinding.ItemStampBinding
import fxc.dev.app.extensions.dpToPx
import fxc.dev.app.extensions.loadImageStamp
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.base.BaseMergedListAdapter
import fxc.dev.app.ui.base.ItemVH
import fxc.dev.core.domain.model.stamp.Stamp
import fxc.dev.fox_ads.nativeAd.ItemOrAd

class SearchStampAdapter(
    private val context: Context,
    private val onClick: ((Stamp) -> Unit),
) :
    BaseMergedListAdapter<ItemOrAd<Stamp>>(
        context, SearchStampCallback, adsMargin =
            Margin(
                top = 16.dpToPx(context)
            )
    ) {

    override fun onCreateVH(parent: ViewGroup, viewType: Int): ItemVH =
        ItemStampBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            .let(::ItemVH)

    override fun onBindVH(holder: ItemVH, position: Int) {
        val binding = holder.binding as ItemStampBinding
        val stamp = getDataItem(position) as? Stamp
        binding.run {
            stamp?.run {
                ivStamp.run {
                    loadImageStamp(image)
                }
                tvName.text = stamp.title
                tvYear.text = stamp.issuedOn.split("-")[0]
                holder.itemView.safeClickListener {
                    onClick.invoke(stamp)
                }
            }
        }
    }

    object SearchStampCallback : DiffUtil.ItemCallback<ItemOrAd<Stamp>>() {
        override fun areItemsTheSame(
            oldItem: ItemOrAd<Stamp>,
            newItem: ItemOrAd<Stamp>,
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
            oldItem: ItemOrAd<Stamp>,
            newItem: ItemOrAd<Stamp>,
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
