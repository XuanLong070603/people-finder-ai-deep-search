package fxc.dev.app.ui.subscription.adapter

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import fxc.dev.app.R
import fxc.dev.app.databinding.ItemPurchaseNewBinding
import fxc.dev.app.extensions.gone
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.visible
import fxc.dev.app.ui.subscription.ProductWithSelection
import fxc.dev.fox_billing.extensions.biggestPrice
import fxc.dev.fox_billing.extensions.biggestSubscriptionOfferDetailsToken
import fxc.dev.fox_billing.model.IAPProduct
import fxc.dev.fox_billing.model.IAPProductPeriods
import fxc.dev.fox_billing.model.periods

class IAPProductAdapter(
    private val context: Context,
    private val clickListener: (IAPProduct, Int) -> Unit
) : ListAdapter<ProductWithSelection, IAPProductAdapter.IAppProductViewHolder>(DataDifferentiator) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): IAppProductViewHolder =
        IAppProductViewHolder(
            ItemPurchaseNewBinding.inflate(LayoutInflater.from(parent.context), parent, false)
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
        private val binding: ItemPurchaseNewBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: ProductWithSelection, position: Int) {
            val (product, isSelected) = item

            binding.apply {
                if (product.isOneTime) {
                    tvNameProduct.text = context.getString(R.string.onetime)
                    tvMoney.text =
                        product.productDetails?.oneTimePurchaseOfferDetails?.formattedPrice
                    tvDescription.gone()
                } else {
                    tvNameProduct.text = getNamePeriodPage(product)
                    tvMoney.text = product.productDetails
                        ?.biggestSubscriptionOfferDetailsToken()
                        ?.biggestPrice()
                        ?.formattedPrice

                    if (product.freeTrialDays == 0) {
                        tvDescription.gone()
                    } else {
                        tvNameProduct.setPadding(0, 0, 0, 0)
                        tvDescription.visible()
                        tvDescription.text =
                            context.getString(
                                R.string.free_trial_name,
                                product.freeTrialDays.toString()
                            )
                    }
                }
                mcvAnnual.safeClickListener {
                    clickListener.invoke(product, position)
                }

                bindSelectedState(isSelected)
            }
        }

        fun bindSelectedState(isSelected: Boolean) {
            binding.mcvAnnual.run {
                if (isSelected) {
                    setCardBackgroundColor(Color.parseColor("#A6E58934"))
                    strokeWidth = 8
                } else {
                    setCardBackgroundColor(Color.parseColor("#BF222223"))
                    strokeWidth = 0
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
