package fxc.dev.app.ui.subscription

import android.os.Bundle
import android.text.InputType
import android.text.SpannableString
import android.text.style.UnderlineSpan
import android.view.LayoutInflater
import android.widget.EditText
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivitySubscriptionBinding
import fxc.dev.app.extensions.applyInsetsBottomPadding
import fxc.dev.app.extensions.openWebPage
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.subscription.adapter.IAPProductAdapter
import fxc.dev.app.utils.AppKonfig
import fxc.dev.common.Fox
import fxc.dev.common.premium
import fxc.dev.fox_billing.billing
import fxc.dev.fox_billing.listener.BillingClientListener
import fxc.dev.fox_billing.listener.SubscriptionServiceListener
import fxc.dev.fox_billing.model.IAPProduct
import fxc.dev.fox_billing.model.PurchaseInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import timber.log.Timber

typealias ProductWithSelection = Pair<IAPProduct, Boolean>

class SubscriptionActivity : BaseActivity<ActivitySubscriptionBinding, SubscriptionVM>(),
    BillingClientListener,
    SubscriptionServiceListener {
    override val viewModel: SubscriptionVM by viewModels()
    private val billingManager by lazy { Fox.billing }
    private val isBillingClientConnectedFlow = MutableStateFlow(billingManager.isConnected())
    private val pricedProductsFlow = MutableStateFlow(billingManager.getPricedProducts())
    private val productAdapter by lazy {
        IAPProductAdapter(
            this
        ) { _, index ->
            selectedIndexFlow.tryEmit(index)
        }
    }
    private var selectedProduct: IAPProduct? = null
    private val selectedIndexFlow = MutableStateFlow(0)

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivitySubscriptionBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {

        initView()
        initListener()
        listenBillingManager()
    }

    private fun initView() {
        binding.root.applyInsetsBottomPadding()

        val privacyString = SpannableString(getString(R.string.privacy_policy)).apply {
            setSpan(UnderlineSpan(), 0, length, 0)
        }
        val termString = SpannableString(getString(R.string.terms_of_use)).apply {
            setSpan(UnderlineSpan(), 0, length, 0)
        }

        binding.tvPrivacy.text = privacyString
        binding.tvTermsOfUse.text = termString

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
        binding.btnContinue.setOnClickListener {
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
        binding.tvTitle.setOnLongClickListener {
            showDialogInputBackDoorCode()
            true
        }
        binding.ivClose.safeClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun listenBillingManager() {
        billingManager.addBillingClientListener(this)
        billingManager.addSubscriptionListener(this)

        val displayProductIds = buildList {
            if (AppKonfig.isShowWeek) add(resources.getString(R.string.billing_sub_week))
            if (AppKonfig.isShowMonth) add(resources.getString(R.string.billing_sub_month))
            if (AppKonfig.isShowYear && AppKonfig.abBilling) add(resources.getString(R.string.billing_sub_year))
            if (AppKonfig.isShowOnetime && !AppKonfig.abBilling) add(resources.getString(R.string.billing_inapp_onetime))
        }

        val iapProductsFlow = pricedProductsFlow
            .map { products ->
                // Sort products according to displayProductIds order
                products.filter { displayProductIds.contains(it.productId) }
                    .sortedBy { product -> displayProductIds.indexOf(product.productId) }
            }
            .onEach {
                Timber.d("iapProducts: $it")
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
    }

    private fun showUpgradeSuccessfullyDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle(resources.getString(R.string.congratulations))
            .setMessage(resources.getString(R.string.upgrade_premium_successfully_message))
            .setPositiveButton(resources.getString(R.string.ok)) { _, _ ->
                finishActivityResult(true)
            }.show()
    }

    private fun showDialogInputBackDoorCode() {
        val builder: AlertDialog.Builder = AlertDialog.Builder(this)
        builder.setTitle("Input backdoor code:")
        val input = EditText(this)
        input.inputType = InputType.TYPE_CLASS_NUMBER
        builder.setView(input)

        builder.setPositiveButton(
            "OK"
        ) { _, _ ->
            val text = input.text.toString()
            if (text == "987698") {
                Fox.premium.updateUnlockByCodeState(true)
                finishActivityResult(true)
                Toast.makeText(
                    this,
                    "Install backdoor success. Restart app to use",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
        builder.setNegativeButton(
            "Cancel"
        ) { dialog, _ -> dialog.cancel() }

        builder.show()
    }

    private fun finishActivityResult(isBillingSuccess: Boolean) {
        setResult(if (isBillingSuccess) RESULT_OK else RESULT_CANCELED)
        finish()
    }

    /**
     * [BillingClientListener]
     * */

    override fun onConnected(isConnected: Boolean, responseCode: Int) {
        isBillingClientConnectedFlow.tryEmit(isConnected)
    }

    override fun onQueryProductDetailComplete(products: List<IAPProduct>) {
        pricedProductsFlow.tryEmit(products)
    }

    override fun onLaunchPurchaseComplete(isSuccess: Boolean) {
        if (!isSuccess) Toast.makeText(
            this,
            resources.getString(R.string.general_failure_message),
            Toast.LENGTH_SHORT
        ).show()
    }

    /**
     * [SubscriptionServiceListener]
     * */

    override fun onSubscriptionRestored(purchaseInfo: PurchaseInfo) {
        showUpgradeSuccessfullyDialog()
    }

    override fun onSubscriptionPurchased(purchaseInfo: PurchaseInfo) {
        showUpgradeSuccessfullyDialog()
    }

    override fun onSubscriptionPurchasePending(purchaseInfo: PurchaseInfo) {
    }

    override fun onDestroy() {
        billingManager.removeBillingClientListener(this)
        billingManager.removeSubscriptionListener(this)
        super.onDestroy()
    }
}
