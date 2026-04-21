package fxc.dev.app.ui.subscription_free_trial

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.graphics.toColorInt
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import fxc.dev.app.R
import fxc.dev.app.databinding.ItemPurchaseFreeTrialBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.subscription.ProductWithSelection
import fxc.dev.fox_billing.extensions.biggestPrice
import fxc.dev.fox_billing.extensions.biggestSubscriptionOfferDetailsToken
import fxc.dev.fox_billing.model.IAPProduct
import fxc.dev.fox_billing.model.IAPProductPeriods
import fxc.dev.fox_billing.model.periods

class SubscriptionFreeTrialAdapter(
    private val context: Context,
    private val clickListener: (IAPProduct, Int) -> Unit
) : ListAdapter<ProductWithSelection, SubscriptionFreeTrialAdapter.IAppProductViewHolder>(
    DataDifferentiator
) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): IAppProductViewHolder =
        IAppProductViewHolder(
            ItemPurchaseFreeTrialBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        )

    override fun onBindViewHolder(holder: IAppProductViewHolder, position: Int) {
        holder.bind(getItem(position), position)
    }

    override fun onBindViewHolder(
        holder: IAppProductViewHolder,
        position: Int,
        payloads: MutableList<Any>
    ) {
        if (payloads.isEmpty()) {
            super.onBindViewHolder(holder, position, payloads)
        } else {
            if (payloads[0] == true) {
                val item = getItem(position)
                holder.bindSelectedState(item.second)
            }
        }
    }

    inner class IAppProductViewHolder(
        private val binding: ItemPurchaseFreeTrialBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: ProductWithSelection, position: Int) {
            val (product, isSelected) = item
            binding.apply {
                if (product.introductoryPeriodDays > 0) {
                    tvNameProduct.text = context.getString(
                        R.string.free_trial_day_new,
                        product.introductoryPeriodDays.toString()
                    )
                    val introPrice = product.introductoryPrice
                    if (introPrice != null) {
                        tvPriceTrial.isVisible = true
                        tvPriceTrial.text = product.introductoryPrice
                    } else {
                        tvPriceTrial.isVisible = false
                    }
                } else {
                    tvPriceTrial.text = product.introductoryPrice
                    tvNameProduct.text = getNamePeriodPage(product)
                }

                val price = product.productDetails
                    ?.biggestSubscriptionOfferDetailsToken()
                    ?.biggestPrice()
                    ?.formattedPrice

                tvDescription.text =
                    context.getString(R.string.then_price_period, price, getTimePeriodPage(product))

                root.safeClickListener {
                    clickListener.invoke(product, position)
                }

                bindSelectedState(isSelected)
            }
        }

        fun bindSelectedState(isSelected: Boolean) {
            binding.mcvMain.run {
                if (isSelected) {
                    strokeWidth = resources.getDimensionPixelSize(R.dimen.dimen_2)
                    setCardBackgroundColor("#33FAAF18".toColorInt())
                } else {
                    strokeWidth = resources.getDimensionPixelSize(R.dimen.dimen_0)
                    setCardBackgroundColor("#1A1A1A".toColorInt())
                }
            }
        }
    }

    private fun getTimePeriodPage(product: IAPProduct): String = when (product.periods()) {
        IAPProductPeriods.Weekly -> context.getString(R.string.week)
        IAPProductPeriods.Monthly -> context.getString(R.string.month)
        IAPProductPeriods.Yearly -> context.getString(R.string.year)
        else -> ""
    }

    private fun getNamePeriodPage(product: IAPProduct): String = when (product.periods()) {
        IAPProductPeriods.Weekly -> context.getString(R.string.weekly)
        IAPProductPeriods.Monthly -> context.getString(R.string.monthly)
        IAPProductPeriods.Yearly -> context.getString(R.string.yearly)
        else -> ""
    }

    object DataDifferentiator : DiffUtil.ItemCallback<ProductWithSelection>() {
        override fun areItemsTheSame(oldItem: ProductWithSelection, newItem: ProductWithSelection) =
            oldItem.first.productId == newItem.first.productId

        override fun areContentsTheSame(
            oldItem: ProductWithSelection,
            newItem: ProductWithSelection
        ) = oldItem == newItem

        override fun getChangePayload(
            oldItem: ProductWithSelection,
            newItem: ProductWithSelection
        ) = oldItem.second != newItem.second
    }
}
