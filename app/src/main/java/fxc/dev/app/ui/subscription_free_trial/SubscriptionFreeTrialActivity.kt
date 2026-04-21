package fxc.dev.app.ui.subscription_free_trial

import android.content.Intent
import android.graphics.Paint
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.viewModels
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivitySubscriptionFreeTrialBinding
import fxc.dev.app.extensions.openWebPage
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.showShortToast
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.subscription.PurchaseType
import fxc.dev.app.ui.subscription.SubscriptionActivity
import fxc.dev.common.Fox
import fxc.dev.fox_billing.billing
import fxc.dev.fox_billing.listener.BillingClientListener
import fxc.dev.fox_billing.listener.SubscriptionServiceListener
import fxc.dev.fox_billing.model.IAPProduct
import fxc.dev.fox_billing.model.PurchaseInfo
import fxc.dev.fox_billing.model.priceAmountMicros
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map

@AndroidEntryPoint
class SubscriptionFreeTrialActivity :
    BaseActivity<ActivitySubscriptionFreeTrialBinding, SubscriptionFreeTrialVM>(),
    BillingClientListener,
    SubscriptionServiceListener {

    override val viewModel: SubscriptionFreeTrialVM by viewModels()

    private val billingManager by lazy { Fox.billing }
    private val isBillingClientConnectedFlow = MutableStateFlow(billingManager.isConnected())
    private val pricedProductsFlow = MutableStateFlow(billingManager.getPricedProducts())
    private val productAdapter by lazy {
        SubscriptionFreeTrialAdapter(
            this
        ) { _, index ->
            selectedIndexFlow.tryEmit(index)
        }
    }
    private var selectedProduct: IAPProduct? = null
    private val selectedIndexFlow = MutableStateFlow(0)

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivitySubscriptionFreeTrialBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        initView()
        initListener()
        bindVM()
        listenBillingManager()
    }

    override fun onDestroy() {
        billingManager.removeBillingClientListener(this)
        billingManager.removeSubscriptionListener(this)
        super.onDestroy()
    }

    private fun initView() {
        binding.tvPrivacy.paintFlags = Paint.UNDERLINE_TEXT_FLAG
        binding.tvTermsOfUse.paintFlags = Paint.UNDERLINE_TEXT_FLAG

        binding.rvProducts.run {
            setHasFixedSize(true)
            adapter = productAdapter
            isNestedScrollingEnabled = false
        }
    }

    private fun initListener() {
        onBackPressedDispatcher.addCallback(this) {
            finishActivityResult(false)
        }
        binding.btnContinue.safeClickListener {
            if (!binding.layoutLoading.isVisible) {
                selectedProduct?.let {
                    billingManager.buyBasePlan(
                        this@SubscriptionFreeTrialActivity,
                        it
                    )
                }
            }
        }

        binding.tvPrivacy.safeClickListener {
            openWebPage(getString(R.string.privacy_policy_url))
        }

        binding.tvTermsOfUse.safeClickListener {
            openWebPage(getString(R.string.term_of_use_url))
        }

        binding.tvContinue.safeClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.ivClose.safeClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun finishActivityResult(isPurchased: Boolean) {
        setResult(
            if (isPurchased) RESULT_OK else RESULT_CANCELED,
            Intent().putExtra(
                SubscriptionActivity.PURCHASE_TYPE,
                if (isPurchased) PurchaseType.SUB.name else PurchaseType.NONE.name
            )
        )
        finish()
    }

    private fun bindVM() {}

    private fun listenBillingManager() {
        billingManager.addBillingClientListener(this)
        billingManager.addSubscriptionListener(this)

        val displayProductIds = buildList {
            add(resources.getString(R.string.billing_sub_week_free_trial))
            add(resources.getString(R.string.billing_sub_month_free_trial))
        }

        val iapProductsFlow = pricedProductsFlow
            .map { products ->
                products
                    .filter { displayProductIds.contains(it.productId) }
                    .sortedWith(
                        compareByDescending<IAPProduct> { it.introductoryPeriodDays > 0 }
                            .thenByDescending { it.hasFreeTrial }
                            .thenByDescending { it.priceAmountMicros() }
                    )
            }

        selectedIndexFlow
            .combine(iapProductsFlow) { selectedIndex, items ->
                items.mapIndexed { index, iapProduct -> Pair(iapProduct, selectedIndex == index) }
            }.asLiveData()
            .observe(this) { products ->
                selectedProduct = products.firstOrNull { it.second }?.first
                productAdapter.submitList(products)
                binding.rvProducts.isVisible = products.isNotEmpty()
                binding.layoutLoading.isVisible = products.isEmpty()
            }

        isBillingClientConnectedFlow
            .asLiveData()
            .observe(this) { isConnected ->
                binding.layoutLoading.isVisible = !isConnected
                if (!isConnected) {
                    Toast.makeText(
                        this,
                        resources.getString(R.string.waiting_for_billing_connection),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

        billingManager.nonConsumePurchasesFlow
            .filter { it.isNotEmpty() }
            .asLiveData()
            .observe(this) { products ->
                showUpgradeSuccessfullyDialog()
            }
    }

    private fun showUpgradeSuccessfullyDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle(resources.getString(R.string.congratulations))
            .setMessage(resources.getString(R.string.upgrade_premium_successfully_message))
            .setPositiveButton(resources.getString(R.string.ok)) { _, _ ->
                finishActivityResult(true)
            }.show()
    }

    override fun onConnected(isConnected: Boolean, responseCode: Int) {
        isBillingClientConnectedFlow.tryEmit(isConnected)
    }

    override fun onQueryProductDetailComplete(products: List<IAPProduct>) {
        pricedProductsFlow.tryEmit(products)
    }

    override fun onLaunchPurchaseComplete(isSuccess: Boolean) {
        if (!isSuccess)
            showShortToast(resources.getString(R.string.general_failure_message))
    }

    override fun onSubscriptionRestored(purchaseInfo: PurchaseInfo) {}
    override fun onSubscriptionPurchased(purchaseInfo: PurchaseInfo) {}
    override fun onSubscriptionPurchasePending(purchaseInfo: PurchaseInfo) {}
}
