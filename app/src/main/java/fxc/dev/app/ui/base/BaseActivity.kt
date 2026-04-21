package fxc.dev.app.ui.base

import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewbinding.ViewBinding
import com.foxcode.android.common.nointernet.callbacks.ConnectionCallback
import com.foxcode.android.common.nointernet.ui.NoInternetDialog
import com.google.android.gms.ads.nativead.NativeAd
import fxc.dev.app.R
import fxc.dev.app.extensions.showLongToast
import fxc.dev.app.extensions.showShortToast
import fxc.dev.app.ui.subscription.PurchaseType
import fxc.dev.app.ui.subscription.SubscriptionActivity
import fxc.dev.app.ui.subscription_free_trial.SubscriptionFreeTrialActivity
import fxc.dev.app.ui.warning.WarningActivity
import fxc.dev.app.utils.AdsConstants.TIME_INTERVAL_LOAD_NATIVE_AD
import fxc.dev.app.utils.AppKonfig
import fxc.dev.app.utils.AppPref
import fxc.dev.app.utils.LanguageUtils
import fxc.dev.app.utils.LanguageUtils.getCurrentAppLanguage
import fxc.dev.app.utils.WindowUtils
import fxc.dev.app.widgets.dialog.FullscreenLoadingDialog
import fxc.dev.app.widgets.dialog.SaleOffDialog
import fxc.dev.app.widgets.dialog.SearchDialog
import fxc.dev.common.Fox
import fxc.dev.fox_ads.ads
import fxc.dev.fox_ads.nativeAd.native2FAd.Native2FAd
import fxc.dev.fox_ads.nativeAd.native2FAd.Native2FType
import fxc.dev.fox_ads.nativeAd.view.ViewNativeAd
import fxc.dev.fox_tracking.firebase.FirebaseScreenTracker
import fxc.dev.fox_tracking.tracking
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

abstract class BaseActivity<ViewBindingType : ViewBinding, ViewModelType : BaseViewModel> :
    AppCompatActivity(),
    ViewBindingHolder<ViewBindingType> by ViewBindingHolderImpl() {
    protected abstract val viewModel: ViewModelType

    protected val binding: ViewBindingType
        get() = requireBinding()

    private var fullScreenLoadingDialog: FullscreenLoadingDialog? = null

    private var noInternetDialog: NoInternetDialog? = null

    private var dialogSearch: SearchDialog? = null

    private var lastTimeLoadNativeAd = 0L

    private var isReadyToRefreshNativeAd = false

    private var nativeAutoRefreshJob: Job? = null

    private val warningLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                warningCallback?.invoke()
            }
            warningCallback = null
        }
    private val saleOffLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            lifecycleScope.launch {
                val type = result.data
                    ?.getStringExtra(SubscriptionActivity.PURCHASE_TYPE)
                    ?.let { PurchaseType.valueOf(it) }
                    ?: PurchaseType.NONE

                when (type) {
                    PurchaseType.SUB -> {
                        saleOffCallback?.invoke()
                    }

                    PurchaseType.ADS,
                    PurchaseType.NONE -> {
                        showSaleOffDialog()
                    }
                }
            }
        }
    private var warningCallback: (() -> Unit)? = null
    private var saleOffCallback: (() -> Unit)? = null
    private var saleOffDialog: SaleOffDialog? = null
    private var saleOffDismissCallback: (() -> Unit)? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(
            initBinding(
                binding = setupViewBinding(layoutInflater),
                lifecycle = lifecycle,
                className = this::class.simpleName,
                onBound = null
            )
        )
        handleOnBack()
        enableEdgeToEdge()
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            applyInsets(systemBars)
            insets
        }
        init(savedInstanceState)
        setupNoInternetDialog()
        WindowUtils.setLightStatusBar(window, false)
        checkSensor()
    }

    override fun onResume() {
        super.onResume()
        if (this !is SubscriptionActivity) {
            Fox.tracking.lastScreenBeforeSubscription = this::class.java.simpleName
        }
        FirebaseScreenTracker.trackScreen(this::class.java.simpleName) // track screen firebase analytics
    }

    override fun onStop() {
        super.onStop()
        dismissFullScreenLoadingDialog()
    }

    override fun onDestroy() {
        super.onDestroy()
        dismissFullScreenLoadingDialog()
        stopNativeAutoRefreshTimer()
    }

    open fun applyInsets(insets: Insets) {}

    open fun hasInternetConnection() {}

    private fun handleOnBack() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                showInterstitialBackwardAd {
                    finish()
                }
            }
        })
    }

    private fun setupNoInternetDialog() {
        noInternetDialog = NoInternetDialog.Builder(this, lifecycle).apply {
            dialogProperties.apply {
                noInternetConnectionTitle = getString(R.string.no_internet_connection_title)
                noInternetConnectionMessage = getString(R.string.no_internet_connection_message)
                wifiOnButtonText = getString(R.string.turn_on_wifi_cta)
                mobileDataOnButtonText = getString(R.string.turn_on_mobile_data_cta)
                connectionCallback = object : ConnectionCallback {
                    override fun hasActiveConnection(hasActiveConnection: Boolean) {
                        if (hasActiveConnection) {
                            lifecycleScope.launch {
                                hasInternetConnection()
                            }
                        }
                    }
                }
            }
        }.build()
        noInternetDialog?.setOnDismissListener {
            Fox.ads.singleNativePreloadAdUtils.retryOnNetworkAvailable()
            Fox.ads.openInterstitialHighAdUtils.retryOnNetworkAvailable()
        }
    }

    abstract fun init(savedInstanceState: Bundle?)

    abstract fun setupViewBinding(inflater: LayoutInflater): ViewBindingType

    private fun checkSensor() {
        val sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        viewModel.setHasSensor(sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null)
    }

    fun showRewardedAd(
        onAdDismissed: () -> Unit,
    ) {
        var isRewarded = false
        Fox.ads.rewardedAdUtils.showRewardedAd(this, onAdShowed = {}, onRewarded = {
            isRewarded = true
        }, onAdDismissed = {
            if (isRewarded) {
                onAdDismissed.invoke()
            }
        }, onLoadFailed = {
            showLongToast(R.string.no_ads_available)
        })
    }

    fun showInterstitialAd(callback: () -> Unit) {
        Fox.ads.showInterAd(this) { isUserInteraction ->
            handleInterstitialClose(isUserInteraction, callback)
        }
    }

    fun showInterstitialBackwardAd(callback: () -> Unit) {
        Fox.ads.showInterBackwardAd(this) { isUserInteraction ->
            handleInterstitialClose(isUserInteraction, callback)
        }
    }

    fun showOpenInterstitialAd(callback: () -> Unit) {
        Fox.ads.openInterstitialAdUtils.showAd(
            activity = this,
            onAdsClosed = { callback() },
            onAdsShowed = {
                if (AppPref.debugToast2F) {
                    showShortToast("show all price inter")
                }
            })
    }

    fun showOpenInterstitialHighAd(
        onAdShowed: () -> Unit, onAdClosed: (isAdClosed: Boolean) -> Unit
    ) {
        Fox.ads.openInterstitialHighAdUtils.showAd(
            activity = this,
            onAdsClosed = { isAdClosed -> onAdClosed(isAdClosed) },
            onAdsShowed = {
                if (AppPref.debugToast2F) {
                    showShortToast("show 2f inter")
                }
                onAdShowed()
            })
    }

    fun showOpenInterstitialMediumAd(
        onAdShowed: () -> Unit, onAdClosed: (isAdClosed: Boolean) -> Unit
    ) {
        Fox.ads.openInterstitialMediumAdUtils.showAd(
            activity = this,
            onAdsClosed = { isAdClosed -> onAdClosed(isAdClosed) },
            onAdsShowed = {
                if (AppPref.debugToast2F) {
                    showShortToast("show mf inter")
                }
                onAdShowed()
            })
    }

    private fun handleInterstitialClose(isUserInteraction: Boolean, callback: () -> Unit) {
        if (isUserInteraction) {
            lifecycleScope.launch {
                try {
                    showFullScreenLoadingDialog()
                    delay(1.seconds)
                    callback()
                } catch (e: Exception) {
                    e.printStackTrace()
                } finally {
                    dismissFullScreenLoadingDialog()
                }
            }
        } else {
            callback()
        }
    }

    fun createNative2FAd(
        type: Native2FType,
        @StringRes adId: Int,
        autoReload: Boolean = false
    ): Native2FAd {
        require(adId != 0) { "Invalid ad string resource id: 0" }
        val tagName = resources.getResourceEntryName(adId)
        return Native2FAd(
            tagName = tagName,
            type = type,
            adId = getString(adId),
            autoReload = autoReload
        )
    }

    fun preloadNative2FAds(
        native2FAds: List<Native2FAd>, isAllow2F: Boolean = true
    ) {
        lifecycleScope.launch {
            val groupedAds = native2FAds.groupBy { it.type }

            for ((type, ads) in groupedAds) {
                val filteredAds =
                    ads.filter { isAllow2F || it.type == Native2FType.NATIVE_ALL_PRICE }

                filteredAds.forEach { ad ->
                    Fox.ads.singleNativePreloadAdUtils.loadAd(ad)
                }

                delay(type.delayAfterLoad)
            }
        }
    }

    fun loadSingleNative(
        viewNativeAd: ViewNativeAd, adId: Int, autoRefresh: Boolean = true
    ) {
        if (!canLoadNativeAd()) return

        if (autoRefresh) {
            startNativeAutoRefreshTimer { loadSingleNative(viewNativeAd, adId) }
        }

        if (isReadyToRefreshNativeAd) {
            Fox.ads.refreshNativeAd(
                adId = adId,
                onAdLoaded = {
                    preparePopulateNativeAdView(it, viewNativeAd)
                    isReadyToRefreshNativeAd = false
                }
            )
            return
        }

        val preloadNativeAd = Fox.ads.getPreloadNativeAdById(adId)

        if (preloadNativeAd != null) {
            preparePopulateNativeAdView(preloadNativeAd, viewNativeAd)
        } else {
            Fox.ads.preloadNativeAd(
                adId = adId,
                onAdLoaded = {
                    preparePopulateNativeAdView(it, viewNativeAd)
                }
            )
        }
    }

    fun loadSingleNative(
        listPairNative: List<Triple<ViewNativeAd, Int, Boolean>>
    ) {
        if (!canLoadNativeAd()) return

        if (isReadyToRefreshNativeAd) {
            listPairNative.forEachIndexed { index, triple ->
                Fox.ads.refreshNativeAd(
                    adId = triple.second,
                    onAdLoaded = {
                        preparePopulateNativeAdView(
                            it,
                            triple.first,
                            index != listPairNative.lastIndex
                        )
                        isReadyToRefreshNativeAd = index != listPairNative.lastIndex
                    }
                )
            }
            return
        }

        listPairNative.forEachIndexed { index, triple ->
            if (triple.third) {
                startNativeAutoRefreshTimer { loadSingleNative(triple.first, triple.second) }
            }

            val preloadNativeAd = Fox.ads.getPreloadNativeAdById(triple.second)

            if (preloadNativeAd != null) {
                preparePopulateNativeAdView(
                    preloadNativeAd,
                    triple.first,
                    index != listPairNative.lastIndex
                )
            } else {
                Fox.ads.preloadNativeAd(
                    adId = triple.second,
                    onAdLoaded = {
                        preparePopulateNativeAdView(
                            it,
                            triple.first,
                            index != listPairNative.lastIndex
                        )
                    }
                )
            }
        }
    }

    private fun canLoadNativeAd(): Boolean {
        return System.currentTimeMillis() - lastTimeLoadNativeAd >= TIME_INTERVAL_LOAD_NATIVE_AD.inWholeMilliseconds
                && !viewModel.isSubscribed
    }

    private fun preparePopulateNativeAdView(
        nativeAd: NativeAd,
        viewNativeAd: ViewNativeAd,
        isNoDelay: Boolean = false
    ) {
        if (!isNoDelay) {
            lastTimeLoadNativeAd = System.currentTimeMillis()
        }
        viewNativeAd.populate(nativeAd)
    }

    fun startNativeAutoRefreshTimer(loadNativeCallback: () -> Unit) {
        if (viewModel.isSubscribed) return

        if (nativeAutoRefreshJob?.isActive == true) return

        nativeAutoRefreshJob = lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (isActive) {
                    delay(TIME_INTERVAL_LOAD_NATIVE_AD)

                    isReadyToRefreshNativeAd = true

                    if (!isFullDialogShowing()) {
                        loadNativeCallback.invoke()
                    }
                }
            }
        }
    }

    private fun stopNativeAutoRefreshTimer() {
        nativeAutoRefreshJob?.cancel()
        nativeAutoRefreshJob = null
    }

    private fun showFullScreenLoadingDialog() {
        if (isFinishing || isDestroyed) return
        if (fullScreenLoadingDialog?.isShowing == true) return
        runOnUiThread {
            runCatching {
                fullScreenLoadingDialog?.dismiss()
                fullScreenLoadingDialog = FullscreenLoadingDialog(this).apply {
                    setOnDismissListener { fullScreenLoadingDialog = null }
                    show()
                }
            }.onFailure {
                it.printStackTrace()
                fullScreenLoadingDialog = null
            }
        }
    }

    fun dismissFullScreenLoadingDialog() {
        runOnUiThread {
            try {
                if (fullScreenLoadingDialog?.isShowing == true && !isDestroyed) {
                    fullScreenLoadingDialog?.dismiss()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                fullScreenLoadingDialog = null
            }
        }
    }

    fun showSearchDialog() {
        if (dialogSearch == null) {
            dialogSearch = SearchDialog(this)
        }
        dialogSearch?.show()
    }

    fun isFullDialogShowing(): Boolean {
        return listOf(
            noInternetDialog,
            fullScreenLoadingDialog
        ).any { it?.isShowing == true }
    }

    fun showWarningLeaving(callback: (() -> Unit)?) {
        warningCallback = callback
        warningLauncher.launch(Intent(this, WarningActivity::class.java))
    }

    fun View.setRtl() {
        if (LanguageUtils.languages.filter { it.isRtl }
                .any { it.languageCode == getCurrentAppLanguage() }) {
            this.scaleX = -1f
        }
    }

    fun setOnDismissSaleOffDialog(callback: () -> Unit) {
        saleOffDismissCallback = callback
    }

    fun showSaleOffInApp(
        applyExtra: ((Intent) -> Unit)? = null,
        callback: (() -> Unit)? = null
    ) {
        saleOffCallback = callback
        val dummyIntent = Intent()
        applyExtra?.invoke(dummyIntent)
        val isOpenFunction =
            dummyIntent.getBooleanExtra(SubscriptionActivity.IS_OPEN_FUNCTION, true)
        val targetClass = if (isOpenFunction && AppKonfig.isShowInappFreeTrial) {
            SubscriptionFreeTrialActivity::class.java
        } else {
            SubscriptionActivity::class.java
        }
        saleOffLauncher.launch(Intent(this, targetClass).apply {
            applyExtra?.invoke(this)
        })
    }

    fun showSaleOffDialog() {
        if (saleOffDialog == null) {
            saleOffDialog = SaleOffDialog(this)
        }
        saleOffDialog?.setOnSuccessPurchaseListener {
            saleOffCallback?.invoke()
        }
        saleOffDialog?.setOnClickDismissListener {
            Fox.ads.backgroundInterstitialAdUtils.setPendingShowAd(false)
            saleOffDismissCallback?.invoke()
            saleOffCallback = null
            saleOffDialog = null
        }
        saleOffDialog?.show()
    }
}
