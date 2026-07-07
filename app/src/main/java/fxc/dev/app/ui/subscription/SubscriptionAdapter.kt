package fxc.dev.app.ui.subscription

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import fxc.dev.app.R
import fxc.dev.app.databinding.ItemPurchaseNewBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.fox_billing.extensions.biggestPrice
import fxc.dev.fox_billing.extensions.biggestSubscriptionOfferDetailsToken
import fxc.dev.fox_billing.model.IAPProduct
import fxc.dev.fox_billing.model.IAPProductPeriods
import fxc.dev.fox_billing.model.periods

typealias ProductWithSelection = Pair<IAPProduct, Boolean>

class SubscriptionAdapter(
    private val context: Context,
    private val clickListener: (IAPProduct, Int) -> Unit
) : ListAdapter<ProductWithSelection, SubscriptionAdapter.IAppProductViewHolder>(DataDifferentiator) {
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
                holder.bindSelectedState(item)
            }
        }
    }

    inner class IAppProductViewHolder(
        private val binding: ItemPurchaseNewBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: ProductWithSelection, position: Int) {
            val (product, isSelected) = item
            binding.apply {
                if (product.isConsumable) {
                    tvNameProduct.text = context.getString(R.string.mini_scan_pack)
                    tvDescription.isVisible = true
                    tvDescription.text = context.getString(R.string.remove_all_ads_for_1_day)
                    tvMoney.text =
                        product.productDetails?.oneTimePurchaseOfferDetails?.formattedPrice
                    binding.tvPer.text =
                        context.getString(R.string.per_time, "Day")
                } else if (product.isOneTime) {
                    tvNameProduct.text = context.getString(R.string.onetime)
                    tvMoney.text =
                        product.productDetails?.oneTimePurchaseOfferDetails?.formattedPrice
                    tvDescription.isVisible = false
                } else {
                    if (product.hasFreeTrial) {
                        tvBest.text = context.getString(
                            R.string.subscription_free_trial_tag,
                            product.freeTrialDays.toString()
                        )
                    }
                    tvDescription.isVisible = true
                    tvNameProduct.text = getNamePeriodPage(product)
                    tvDescription.text = context.getString(R.string.subscription_auto_renewable)
                    tvMoney.text = product.productDetails
                        ?.biggestSubscriptionOfferDetailsToken()
                        ?.biggestPrice()
                        ?.formattedPrice
                    binding.tvPer.text =
                        context.getString(R.string.per_time, getTimePeriodPage(product))
                }
                root.safeClickListener {
                    clickListener.invoke(product, position)
                }

                bindSelectedState(item)
            }
        }

        fun bindSelectedState(item: ProductWithSelection) {
            val (product, isSelected) = item
            val textColor = if (isSelected) {
                context.getColor(R.color.pf_text_color_4)
            } else {
                context.getColor(R.color.subscription_text_dark)
            }

            binding.mcvAnnual.run {
                if (isSelected) {
                    strokeWidth = resources.getDimensionPixelSize(R.dimen.dimen_0)
                } else {
                    strokeWidth = resources.getDimensionPixelSize(R.dimen.dimen_1)
                }
                strokeColor = context.getColor(R.color.pf_neutral_color_1)
                setCardBackgroundColor(Color.TRANSPARENT)
            }

            binding.layoutPlanCard.setBackgroundResource(
                if (isSelected) {
                    R.drawable.bg_subscription_plan_selected
                } else {
                    R.drawable.bg_subscription_plan_normal
                }
            )

            listOf(
                binding.tvNameProduct,
                binding.tvDescription,
                binding.tvMoney,
                binding.tvPer
            ).forEach {
                it.setTextColor(textColor)
            }

            binding.ivCheck.run {
                if (isSelected) {
                    setImageResource(R.drawable.ic_subscription_radio_checked)
                } else {
                    setImageResource(R.drawable.ic_subscription_radio_unchecked)
                }
            }

            binding.tvBest.isVisible = product.hasFreeTrial && isSelected
        }
    }

    private fun getTimePeriodPage(product: IAPProduct): String = when (product.periods()) {
        IAPProductPeriods.Weekly -> context.getString(R.string.week)
        IAPProductPeriods.Monthly -> context.getString(R.string.month)
        IAPProductPeriods.Yearly -> context.getString(R.string.year)
        else -> ""
    }

    private fun getNamePeriodPage(product: IAPProduct): String = when (product.periods()) {
        IAPProductPeriods.Weekly -> context.getString(
            R.string.subscription_plan_format,
            context.getString(R.string.weekly)
        )
        IAPProductPeriods.Monthly -> context.getString(
            R.string.subscription_plan_format,
            context.getString(R.string.monthly)
        )
        IAPProductPeriods.Yearly -> context.getString(
            R.string.subscription_plan_format,
            context.getString(R.string.yearly)
        )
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
