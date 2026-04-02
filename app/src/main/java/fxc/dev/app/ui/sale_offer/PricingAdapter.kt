package fxc.dev.app.ui.sale_offer

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.AsyncDifferConfig
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import fxc.dev.app.databinding.ItemPriceSaleOfferBinding
import fxc.dev.app.extensions.loadCircleImage
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.core.domain.model.coin.Pricing
import java.util.concurrent.Executors
import kotlin.run

class PricingAdapter(private val onClick: (Pricing) -> Unit) :
    ListAdapter<Pricing, PricingAdapter.VH>(
        AsyncDifferConfig.Builder(PricingItemCallback)
            .setBackgroundThreadExecutor(Executors.newSingleThreadExecutor())
            .build(),
    ) {

    object PricingItemCallback : DiffUtil.ItemCallback<Pricing>() {
        override fun areItemsTheSame(oldItem: Pricing, newItem: Pricing): Boolean {
            return oldItem.image == newItem.image
        }

        override fun areContentsTheSame(oldItem: Pricing, newItem: Pricing): Boolean {
            return oldItem == newItem
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): VH {
        return VH(
            ItemPriceSaleOfferBinding.inflate(LayoutInflater.from(parent.context), parent, false),
        )
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.onBind(getItem(position))
    }

    inner class VH(val binding: ItemPriceSaleOfferBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun onBind(item: Pricing) {
            binding.run {
                item.run {
                    tvTitle.text = title
                    btnPrice.text = price
                    imgPrice.loadCircleImage(image)
                    root.safeClickListener {
                        onClick(item)
                    }
                }
            }
        }
    }
}
