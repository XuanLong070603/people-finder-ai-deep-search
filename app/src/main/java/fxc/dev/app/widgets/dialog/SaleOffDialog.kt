package fxc.dev.app.widgets.dialog

import android.app.Dialog
import android.content.Context
import android.content.DialogInterface
import android.graphics.Color
import android.graphics.Paint
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.annotation.StyleRes
import androidx.core.graphics.drawable.toDrawable
import androidx.core.text.HtmlCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.asLiveData
import com.android.billingclient.api.ProductDetails
import fxc.dev.app.R
import fxc.dev.app.databinding.DialogSaleOffBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.showShortToast
import fxc.dev.app.extensions.visible
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.common.Fox
import fxc.dev.common.extension.flow.mapToUnit
import fxc.dev.fox_ads.ads
import fxc.dev.fox_billing.billing
import fxc.dev.fox_billing.extensions.biggestPrice
import fxc.dev.fox_billing.extensions.biggestSubscriptionOfferDetailsToken
import fxc.dev.fox_billing.model.IAPProduct
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

class SaleOffDialog(
    private val activity: ComponentActivity,
    @StyleRes themeResId: Int = R.style.Dialog_Fullscreen
) :
    Dialog(activity, themeResId) {
    private lateinit var binding: DialogSaleOffBinding

    private val billingManager by lazy { Fox.billing }

    private var selectedProduct: IAPProduct? = null

    private var countDownTimer: CountDownTimer? = null

    private var onSuccessPurchase: (() -> Unit)? = null

    private var onClickDismiss: (() -> Unit)? = null

    private var hasFailure = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DialogSaleOffBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setCanceledOnTouchOutside(false)
        setCancelable(false)
        Fox.ads.backgroundInterstitialAdUtils.setPendingShowAd(true)
        initView()
        initListener()
        bindVM()
    }

    override fun setOnDismissListener(listener: DialogInterface.OnDismissListener?) {
        super.setOnDismissListener(listener)
        if (!hasFailure && onClickDismiss == null) {
            (activity as? BaseActivity<*, *>)?.showInterstitialBackwardAd { }
        }
        Fox.ads.backgroundInterstitialAdUtils.setPendingShowAd(false)
        countDownTimer?.cancel()
        countDownTimer = null
    }

    private fun initView() {
        window?.let { window ->
            // Edge to edge
            WindowCompat.setDecorFitsSystemWindows(window, false)

            val decorView = window.decorView

            ViewCompat.setOnApplyWindowInsetsListener(decorView) { _, insets ->
                val systemBars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                )

                binding.root.setPadding(
                    systemBars.left,
                    0,
                    systemBars.right,
                    systemBars.bottom
                )

                insets
            }

            ViewCompat.requestApplyInsets(decorView)

            // Cutout support
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }

            // System bar icon appearance
            val controller = WindowInsetsControllerCompat(
                window,
                window.decorView
            )
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false

            // Fullscreen dialog
            window.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            window.setGravity(Gravity.CENTER)
            window.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
            window.decorView.setPadding(0, 0, 0, 0)
        }

        binding.tvPrice.paintFlags = Paint.STRIKE_THRU_TEXT_FLAG

        binding.tvMiss.paintFlags = Paint.UNDERLINE_TEXT_FLAG
    }

    private fun initListener() {
        binding.tvMiss.safeClickListener {
            onClickDismiss?.invoke()
            dismiss()
        }

        binding.btnTake.safeClickListener {
            if (selectedProduct != null) {
                billingManager.buyBasePlan(activity, selectedProduct!!)
            } else {
                activity.showShortToast(activity.resources.getString(R.string.no_product_selected))
            }
        }

        startCountdown()
    }

    private fun startCountdown() {
        countDownTimer?.cancel()
        val millisecondsInFuture = 24 * 60 * 60 * 1000L

        countDownTimer = object : CountDownTimer(millisecondsInFuture, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val seconds = (millisUntilFinished / 1000).toInt()
                val hours = seconds / 3600
                val minutes = (seconds % 3600) / 60
                val remainingSeconds = seconds % 60

                binding.tvHour.text = String.format(
                    Locale.getDefault(),
                    "%02d",
                    hours
                )

                binding.tvMin.text = String.format(
                    Locale.getDefault(),
                    "%02d",
                    minutes
                )

                binding.tvSec.text = String.format(
                    Locale.getDefault(),
                    "%02d",
                    remainingSeconds
                )
            }

            override fun onFinish() {
                startCountdown()
            }
        }

        countDownTimer?.start()
    }

    private fun bindVM() {
        billingManager.iapProductsFlow
            .map { products ->
                products.firstOrNull { it.productId == activity.getString(R.string.billing_sub_sale_off) }
            }
            .asLiveData().observe(activity) { product ->
                if (product == null) {
                    if (!hasFailure) {
                        hasFailure = true
                        activity.showShortToast(activity.getString(R.string.purchase_load_failed_please_try_again_later))
                        onClickDismiss?.invoke()
                    }
                    dismiss()
                }

                selectedProduct = product
                val pricePhase =
                    product?.productDetails?.biggestSubscriptionOfferDetailsToken()
                        ?.biggestPrice()

                pricePhase?.let { nonNullPricePhase ->
                    val realPrice = try {
                        getRealPrice(
                            nonNullPricePhase.priceCurrencyCode,
                            nonNullPricePhase.priceAmountMicros.toDouble()
                        )
                    } catch (_: Exception) {
                        ""
                    }

                    binding.tvPriceSale.text = HtmlCompat.fromHtml(
                        activity.getString(
                            R.string.price_per,
                            pricePhase.formattedPrice,
                            pricePhase.timePeriodPage(activity)
                        ),
                        HtmlCompat.FROM_HTML_MODE_LEGACY
                    )

                    binding.tvPrice.text = realPrice

                    binding.cstPrice.visible()

                    binding.tvDesc.visible()
                }
            }

        billingManager.nonConsumePurchasesFlow
            .filter { it.isNotEmpty() }
            .mapToUnit()
            .asLiveData().observe(activity) {
                onSuccessPurchase?.invoke()
                dismiss()
            }
    }

    private fun getRealPrice(
        currencyCode: String,
        priceAmountMicros: Double,
        discount: Int = 20
    ): String {
        val priceAmountMicrosOriginal = priceAmountMicros * 100.0 / (100 - discount)
        val price: Double = priceAmountMicrosOriginal / 1_000_000.0

        val currencyFormat: NumberFormat = NumberFormat.getCurrencyInstance(Locale.getDefault())
        currencyFormat.currency = Currency.getInstance(currencyCode)

        val fractionDigits = Currency.getInstance(currencyCode).defaultFractionDigits
        currencyFormat.minimumFractionDigits = fractionDigits
        currencyFormat.maximumFractionDigits = fractionDigits

        return currencyFormat.format(price)
    }

    private fun ProductDetails.PricingPhase?.timePeriodPage(context: Context): String =
        when (this?.billingPeriod) {
            "P1W" -> context.getString(R.string.week)
            "P1M" -> context.getString(R.string.month)
            "P1Y" -> context.getString(R.string.year)
            else -> ""
        }.lowercase()

    fun setOnClickDismissListener(onClickDismiss: (() -> Unit)) {
        this.onClickDismiss = onClickDismiss
    }

    fun setOnSuccessPurchaseListener(onSuccessPurchase: (() -> Unit)) {
        this.onSuccessPurchase = onSuccessPurchase
    }

}
