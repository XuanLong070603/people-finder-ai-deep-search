package fxc.dev.app.ui.main.collection.stamp_collection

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
import fxc.dev.app.databinding.ItemStampBinding
import fxc.dev.app.extensions.gone
import fxc.dev.app.extensions.loadImage
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.visible
import fxc.dev.app.ui.base.BaseMergedListAdapter
import fxc.dev.app.ui.base.ItemVH
import fxc.dev.core.domain.model.stamp.Stamp
import fxc.dev.fox_ads.nativeAd.ItemOrAd

class StampCollectionAdapter(
    private val context: Context,
    private val onClick: ((Stamp) -> Unit),
    private val onDeleteClicked: ((Stamp) -> Unit),
) :
    BaseMergedListAdapter<ItemOrAd<Stamp>>(
        context, CollectionStampCallback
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
                    loadImage(image)
                }

                tvName.text = stamp.title

                tvYear.text = stamp.issuedOn.split("-")[0]

                binding.btnMore.visible()

                binding.btnMore.safeClickListener {
                    showPopupWindow(binding, stamp)
                }

                holder.itemView.safeClickListener {
                    onClick.invoke(stamp)
                }
            }
        }
    }

    private fun showPopupWindow(binding: ItemStampBinding, stamp: Stamp) {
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

        popupView.findViewById<TextView>(R.id.tvDelete).setOnClickListener {
            popupWindow.dismiss()
            onDeleteClicked.invoke(stamp)
        }

        popupWindow.showAsDropDown(binding.btnMore, -350, -50)
    }

    object CollectionStampCallback : DiffUtil.ItemCallback<ItemOrAd<Stamp>>() {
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
