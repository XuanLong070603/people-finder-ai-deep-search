package fxc.dev.app.ui.sale_offer

import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.viewModels
import androidx.core.content.IntentCompat
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.databinding.ActivitySaleOfferBinding
import fxc.dev.app.extensions.openWebPage
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.core.domain.model.coin.Pricing

@AndroidEntryPoint
class SaleOfferActivity : BaseActivity<ActivitySaleOfferBinding, SaleOfferVM>() {


    override val viewModel: SaleOfferVM by viewModels()
    private val pricingList by lazy {
        IntentCompat.getParcelableArrayListExtra(intent, PRICING_LIST, Pricing::class.java)
    }

    private val pricingAdapter by lazy {
        PricingAdapter(::goToPlatform)
    }


    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivitySaleOfferBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        initView()
        initListener()
        bindVM()
    }

    override fun onResume() {
        super.onResume()
        loadSingleNative(binding.viewNativeAd, NativeAdIdUtils.hasMediaId)
    }

    private fun initView() {
        binding.rvSeeAll.run {
            setHasFixedSize(true)
            itemAnimator = null
            adapter = pricingAdapter
        }
    }

    private fun initListener() {
        binding.btnBack.safeClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        pricingAdapter.submitList(pricingList)
    }

    private fun bindVM() {
        viewModel.hasPurchased.asLiveData().observe(this) {
            binding.viewNativeAd.isVisible = !it && !viewModel.isSubscribedAds
        }
    }

    private fun goToPlatform(pricing: Pricing) {
        pricing.platform?.let {
            showWarningLeaving {
                openWebPage(it)
            }
        }
    }

    companion object {
        const val PRICING_LIST = "pricing_list"
    }
}
