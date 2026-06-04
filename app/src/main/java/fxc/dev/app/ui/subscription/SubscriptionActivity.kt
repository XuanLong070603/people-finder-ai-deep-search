package fxc.dev.app.ui.subscription

import android.content.Intent
import android.graphics.Paint
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.widget.EditText
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.core.graphics.Insets
import androidx.core.graphics.toColorInt
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import com.android.billingclient.api.Purchase
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivitySubscriptionBinding
import fxc.dev.app.extensions.GradientDirection
import fxc.dev.app.extensions.openWebPage
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.setTextColorGradient
import fxc.dev.app.extensions.showShortToast
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.utils.AppKonfig
import fxc.dev.common.Fox
import fxc.dev.common.premium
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
class SubscriptionActivity : BaseActivity<ActivitySubscriptionBinding, SubscriptionVM>(),
    BillingClientListener,
    SubscriptionServiceListener {

    override val viewModel: SubscriptionVM by viewModels()

    private val billingManager by lazy { Fox.billing }
    private val isBillingClientConnectedFlow = MutableStateFlow(billingManager.isConnected())
    private val pricedProductsFlow = MutableStateFlow(billingManager.getPricedProducts())
    private val productAdapter by lazy {
        SubscriptionAdapter(
            this
        ) { _, index ->
            selectedIndexFlow.tryEmit(index)
        }
    }
    private var selectedProduct: IAPProduct? = null
    private val selectedIndexFlow = MutableStateFlow(0)
    private var isOpenFunction = true

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivitySubscriptionBinding.inflate(inflater)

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

    override fun applyInsets(insets: Insets) {
        super.applyInsets(insets)
        binding.root.setPadding(insets.left, 0, insets.right, insets.bottom)
    }

    private fun initView() {
        binding.tvTitle.setTextColorGradient(
            startColor = "#FAAF18".toColorInt(),
            endColor = "#FCCD6D".toColorInt(),
            direction = GradientDirection.HORIZONTAL
        )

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
            finishActivityResult(PurchaseType.NONE)
        }
        binding.btnContinue.safeClickListener {
            if (!binding.layoutLoading.isVisible) {
                selectedProduct?.let {
                    billingManager.buyBasePlan(
                        this@SubscriptionActivity,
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

        binding.tvTitle.setOnLongClickListener {
            showDialogInputBackDoorCode()
            true
        }

        binding.ivClose.safeClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun finishActivityResult(type: PurchaseType) {
        setResult(
            if (type == PurchaseType.SUB) RESULT_OK else RESULT_CANCELED,
            Intent().putExtra(
                PURCHASE_TYPE,
                type.name
            )
        )
        finish()
    }

    private fun bindVM() {}

    private fun listenBillingManager() {
        isOpenFunction = intent.getBooleanExtra(IS_OPEN_FUNCTION, true)
        billingManager.addBillingClientListener(this)
        billingManager.addSubscriptionListener(this)

        val displayProductIds = buildList {
            if (AppKonfig.isShowYear) {
                add(resources.getString(R.string.billing_sub_year))
            }

            if (isOpenFunction || viewModel.isSubscribedAds) {
                if (AppKonfig.isShowWeek) {
                    add(resources.getString(R.string.billing_sub_week))
                }
            } else {
                if (AppKonfig.isShowMiniPack) {
                    add(resources.getString(R.string.billing_sub_mini_scan_pack))
                }
            }
        }

        val iapProductsFlow = pricedProductsFlow
            .map { products ->
                products
                    .filter { displayProductIds.contains(it.productId) }
                    .sortedWith(
                        compareByDescending<IAPProduct> { it.hasFreeTrial }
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
                binding.btnContinue.text = if (isConnected) getString(R.string.continue_str) else ""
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
                val purchaseType = detectPurchaseType(products)
                showUpgradeSuccessfullyDialog(purchaseType)
            }
    }


    private fun detectPurchaseType(purchases: List<Purchase>): PurchaseType {
        val allProductIds = purchases.flatMap { it.products }

        return when {
            // SUBS
            allProductIds.any {
                it == getString(R.string.billing_sub_week) ||
                        it == getString(R.string.billing_sub_year)
            } -> PurchaseType.SUB

            // ADS ONLY (mini pack)
            allProductIds.any {
                it == getString(R.string.billing_sub_mini_scan_pack)
            } -> PurchaseType.ADS

            else -> PurchaseType.NONE
        }
    }

    private fun showUpgradeSuccessfullyDialog(type: PurchaseType) {
        MaterialAlertDialogBuilder(this)
            .setTitle(resources.getString(R.string.congratulations))
            .setMessage(resources.getString(R.string.upgrade_premium_successfully_message))
            .setPositiveButton(resources.getString(R.string.ok)) { _, _ ->
                finishActivityResult(type)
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

    override fun onSubscriptionRestored(purchaseInfo: PurchaseInfo) {
    }

    override fun onSubscriptionPurchased(purchaseInfo: PurchaseInfo) {
    }

    override fun onSubscriptionPurchasePending(purchaseInfo: PurchaseInfo) {}

    private fun showDialogInputBackDoorCode() {
        val builder: AlertDialog.Builder = AlertDialog.Builder(this)
        builder.setTitle("Input backdoor code:")
        val input = EditText(this)
        input.inputType = InputType.TYPE_CLASS_NUMBER
        builder.setView(input)

        builder.setPositiveButton(
            "OK",
        ) { _, _ ->
            val text = input.text.toString()
            when (text) {
                "987698" -> {
                    Fox.premium.updateUnlockByCodeState(isUnlocked = true)
                    showShortToast("Active Backdoor Code Successful!")
                    finishActivityResult(PurchaseType.SUB)
                }
            }
        }
        builder.setNegativeButton(
            "Cancel",
        ) { dialog, _ -> dialog.cancel() }

        builder.show()
    }


    companion object {
        const val PURCHASE_TYPE = "PURCHASE_TYPE"
        const val IS_OPEN_FUNCTION = "IS_OPEN_FUNCTION"
    }
}
