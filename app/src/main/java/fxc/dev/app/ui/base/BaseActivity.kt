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
import fxc.dev.app.ui.subscription.PurchaseType
import fxc.dev.app.ui.subscription.SubscriptionActivity
import fxc.dev.app.ui.subscription_free_trial.SubscriptionFreeTrialActivity
import fxc.dev.app.ui.warning.WarningActivity
import fxc.dev.app.utils.AdsConstants.TIME_INTERVAL_LOAD_NATIVE_AD
import fxc.dev.app.utils.AppKonfig
import fxc.dev.app.utils.LanguageUtils
import fxc.dev.app.utils.LanguageUtils.getCurrentAppLanguage
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.app.utils.WindowUtils
import fxc.dev.app.utils.applyNativeInAppAdLayout
import fxc.dev.app.utils.resolveInAppFallbackLayoutRes
import fxc.dev.app.widgets.dialog.FullscreenLoadingDialog
import fxc.dev.app.widgets.dialog.OpenNativeAdDialog
import fxc.dev.app.widgets.dialog.SaleOffDialog
import fxc.dev.app.widgets.dialog.SearchDialog
import fxc.dev.common.Fox
import fxc.dev.ads_debug_kit.AdsDebugLogFormat.Tag as AdDebugTags
import fxc.dev.fox_ads.BackgroundOpenNativeAdCallbacks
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
import timber.log.Timber
import kotlin.time.Duration.Companion.seconds

abstract class BaseActivity<ViewBindingType : ViewBinding, ViewModelType : BaseViewModel> :
    AppCompatActivity(),
    ViewBindingHolder<ViewBindingType> by ViewBindingHolderImpl() {
    protected abstract val viewModel: ViewModelType

    protected val binding: ViewBindingType
        get() = requireBinding()

    private var fullScreenLoadingDialog: FullscreenLoadingDialog? = null
    private var openNativeAdDialog: OpenNativeAdDialog? = null
    private var isLoadingBackgroundOpenNativeAd = false
    private var backgroundOpenNativeLoadJob: Job? = null

    private var noInternetDialog: NoInternetDialog? = null

    private var dialogSearch: SearchDialog? = null

    private var lastTimeLoadNativeAd = 0L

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
                        onInAppPurchaseSuccess()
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
        setupBackgroundInterstitialFallback()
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
        backgroundOpenNativeLoadJob?.cancel()
        backgroundOpenNativeLoadJob = null
        isLoadingBackgroundOpenNativeAd = false
        openNativeAdDialog?.dismiss()
        openNativeAdDialog = null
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
            Fox.ads.retryPendingAdsOnNetworkAvailable()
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
        Fox.ads.showRewardedAd(this, onAdShowed = {}, onRewarded = {
            isRewarded = true
        }, onAdDismissed = {
            if (isRewarded) {
                onAdDismissed.invoke()
            }
        }, onLoadFailed = {
            showSaleOffInApp()
        })
    }

    fun showInterstitialAd(onAdFlowCompleted: () -> Unit) {
        Fox.ads.showInterAd(
            activity = this,
            onAdmobOnlyFailed = { showInterstitialInAppFallback(onAdFlowCompleted) },
            callback = { wasAdShowed ->
                handleInterstitialResult(wasAdShowed, onAdFlowCompleted)
            }
        )
    }

    fun showInterstitialBackwardAd(onAdFlowCompleted: () -> Unit) {
        Fox.ads.showInterBackwardAd(
            activity = this,
            onAdmobOnlyFailed = { showInterstitialInAppFallback(onAdFlowCompleted) },
            callback = { wasAdShowed ->
                handleInterstitialResult(wasAdShowed, onAdFlowCompleted)
            }
        )
    }

    fun showOpenInterstitialAd(onAdFlowCompleted: () -> Unit) {
        Fox.ads.showOpenInterstitialAd(
            activity = this,
            onAdShowed = {},
            onAdmobOnlyFailed = { showInterstitialInAppFallback(onAdFlowCompleted) },
            callback = { wasAdShowed ->
                handleInterstitialResult(wasAdShowed, onAdFlowCompleted)
            }
        )
    }

    fun showOpenInterstitialHighAd(
        onAdShowed: () -> Unit, onAdClosed: (isAdClosed: Boolean) -> Unit
    ) {
        Fox.ads.showOpenHighInterstitialAd(
            activity = this,
            onAdClosed = { isAdClosed -> onAdClosed(isAdClosed) },
            onAdShowed = {
                onAdShowed()
            })
    }

    fun showOpenInterstitialMediumAd(
        onAdShowed: () -> Unit, onAdClosed: (isAdClosed: Boolean) -> Unit
    ) {
        Fox.ads.showOpenMediumInterstitialAd(
            activity = this,
            onAdClosed = { isAdClosed -> onAdClosed(isAdClosed) },
            onAdShowed = {
                onAdShowed()
            })
    }

    private fun handleInterstitialResult(wasAdShowed: Boolean, onAdFlowCompleted: () -> Unit) {
        if (wasAdShowed) {
            lifecycleScope.launch {
                try {
                    showFullScreenLoadingDialog()
                    delay(1.seconds)
                    onAdFlowCompleted()
                } catch (e: Exception) {
                    e.printStackTrace()
                } finally {
                    dismissFullScreenLoadingDialog()
                }
            }
        } else {
            onAdFlowCompleted()
        }
    }

    private fun showInterstitialInAppFallback(onAdFlowCompleted: () -> Unit) {
        if (viewModel.isSubscribed || viewModel.isSubscribedAds) {
            onAdFlowCompleted()
            return
        }

        if (!Fox.ads.canShowInterstitialLikeAd()) {
            onAdFlowCompleted()
            return
        }

        var isCallbackCalled = false
        val continueOnce = {
            if (!isCallbackCalled) {
                isCallbackCalled = true
                Fox.ads.markInterstitialLikeFallbackCompleted()
                onAdFlowCompleted()
            }
        }

        setOnDismissSaleOffDialog(continueOnce)
        showSaleOffInApp(callback = continueOnce)
    }

    private fun setupBackgroundInterstitialFallback() {
        Fox.ads.setOnBackgroundInterstitialFallbackListener { activity, onFallbackCompleted ->
            (activity as? BaseActivity<*, *>)?.showBackgroundInterstitialInAppFallback(
                onFallbackCompleted
            )
        }
        Fox.ads.setOnBackgroundOpenNativeAdListener { activity, callbacks ->
            (activity as? BaseActivity<*, *>)?.handleBackgroundOpenNativeAd(callbacks) == true
        }
    }

    private fun showBackgroundInterstitialInAppFallback(onFallbackCompleted: () -> Unit) {
        if (viewModel.isSubscribed || viewModel.isSubscribedAds) return

        var isCallbackCalled = false
        val completeOnce = {
            if (!isCallbackCalled) {
                isCallbackCalled = true
                onFallbackCompleted()
            }
        }

        setOnDismissSaleOffDialog(completeOnce)
        showSaleOffInApp(callback = completeOnce)
    }

    private fun handleBackgroundOpenNativeAd(
        callbacks: BackgroundOpenNativeAdCallbacks
    ): Boolean {
        if (!AppKonfig.isShowOpenNativeBackground) return false
        if (viewModel.isSubscribed || viewModel.isSubscribedAds) return true

        if (!Fox.ads.canShowInterstitialLikeAd()) {
            Timber.tag(AdDebugTags.NATIVE).d("event=background_open_native_skipped reason=interval host=${this::class.java.simpleName}")
            return true
        }

        if (openNativeAdDialog?.isShowing == true || isLoadingBackgroundOpenNativeAd || isFullDialogShowing()) {
            Timber.tag(AdDebugTags.NATIVE).d("event=background_open_native_skipped reason=busy host=${this::class.java.simpleName}")
            return true
        }

        val cachedNativeAd = Fox.ads.consumePreloadNativeAd(NativeAdIdUtils.openId)
        if (cachedNativeAd != null) {
            showBackgroundOpenNativeAd(cachedNativeAd, callbacks)
        } else {
            loadBackgroundOpenNativeAd(callbacks)
        }
        return true
    }

    private fun loadBackgroundOpenNativeAd(callbacks: BackgroundOpenNativeAdCallbacks) {
        isLoadingBackgroundOpenNativeAd = true
        backgroundOpenNativeLoadJob?.cancel()
        backgroundOpenNativeLoadJob = lifecycleScope.launch {
            delay(BACKGROUND_OPEN_NATIVE_LOAD_TIMEOUT)
            if (isLoadingBackgroundOpenNativeAd) {
                isLoadingBackgroundOpenNativeAd = false
                Timber.tag(AdDebugTags.NATIVE).d("event=background_open_native_fallback_in_app reason=timeout host=${this@BaseActivity::class.java.simpleName}")
                showBackgroundOpenNativeInAppFallback(callbacks)
            }
        }
        Fox.ads.refreshNativeAd(
            adId = NativeAdIdUtils.openId,
            onAdLoaded = { nativeAd ->
                if (!isLoadingBackgroundOpenNativeAd) {
                    nativeAd.destroy()
                    return@refreshNativeAd
                }
                backgroundOpenNativeLoadJob?.cancel()
                backgroundOpenNativeLoadJob = null
                isLoadingBackgroundOpenNativeAd = false
                if (isFinishing || isDestroyed) {
                    nativeAd.destroy()
                    callbacks.onAdFlowCancelled()
                    return@refreshNativeAd
                }
                showBackgroundOpenNativeAd(nativeAd, callbacks)
            },
            onAdFailed = {
                if (!isLoadingBackgroundOpenNativeAd) return@refreshNativeAd
                backgroundOpenNativeLoadJob?.cancel()
                backgroundOpenNativeLoadJob = null
                isLoadingBackgroundOpenNativeAd = false
                if (isFinishing || isDestroyed) {
                    callbacks.onAdFlowCancelled()
                    return@refreshNativeAd
                }
                Timber.tag(AdDebugTags.NATIVE).d("event=background_open_native_fallback_in_app reason=load_failed host=${this::class.java.simpleName}")
                showBackgroundOpenNativeInAppFallback(callbacks)
            },
            admobOnlyAdId = NativeAdIdUtils.hasMediaAdmobOnlyId
        )
    }

    private fun showBackgroundOpenNativeInAppFallback(callbacks: BackgroundOpenNativeAdCallbacks) {
        showBackgroundInterstitialInAppFallback {
            callbacks.onAdFlowCompleted()
            preloadBackgroundOpenNativeAd()
        }
    }

    private fun showBackgroundOpenNativeAd(
        nativeAd: NativeAd,
        callbacks: BackgroundOpenNativeAdCallbacks
    ) {
        if (isFinishing || isDestroyed) {
            nativeAd.destroy()
            callbacks.onAdFlowCancelled()
            return
        }

        lifecycleScope.launch {
            while (!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) && isActive) {
                delay(100)
            }

            if (isFinishing || isDestroyed || !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                nativeAd.destroy()
                callbacks.onAdFlowCancelled()
                preloadBackgroundOpenNativeAd()
                return@launch
            }

            callbacks.onAdShown()
            runCatching {
                openNativeAdDialog = OpenNativeAdDialog(
                    activity = this@BaseActivity,
                    nativeAd = nativeAd,
                    onDismissed = {
                        openNativeAdDialog = null
                        callbacks.onAdFlowCompleted()
                        preloadBackgroundOpenNativeAd()
                    }
                )
                openNativeAdDialog?.show()
            }.onFailure {
                nativeAd.destroy()
                openNativeAdDialog = null
                callbacks.onAdFlowCancelled()
                preloadBackgroundOpenNativeAd()
            }
        }
    }

    fun preloadBackgroundOpenNativeAd() {
        if (!AppKonfig.isShowOpenNativeBackground) return
        if (viewModel.isSubscribed || viewModel.isSubscribedAds) return

        Fox.ads.preloadNativeAd(
            adId = NativeAdIdUtils.openId,
            admobOnlyAdId = NativeAdIdUtils.hasMediaAdmobOnlyId
        )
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
                    Fox.ads.preloadNative2FAd(ad)
                }

                delay(type.delayAfterLoad)
            }
        }
    }

    fun loadSingleNative(
        viewNativeAd: ViewNativeAd,
        adId: Int,
        autoRefresh: Boolean = true,
        @StringRes admobOnlyAdId: Int? = NativeAdIdUtils.hasMediaAdmobOnlyId
    ) {
        if (!canLoadNativeAd()) return

        if (autoRefresh) {
            startNativeAutoRefreshTimer {
                loadSingleNative(viewNativeAd, adId, admobOnlyAdId = admobOnlyAdId)
            }
        }

        val preloadNativeAd = Fox.ads.consumePreloadNativeAdOrLast(adId)

        if (preloadNativeAd != null) {
            preparePopulateNativeAdView(preloadNativeAd, viewNativeAd)
        } else {
            Fox.ads.refreshNativeAd(
                adId = adId,
                onAdLoaded = {
                    preparePopulateNativeAdView(it, viewNativeAd)
                },
                onAdFailed = {
                    if (!viewNativeAd.hasNativeAd()) {
                        showNativeInAppAd(viewNativeAd)
                    }
                },
                admobOnlyAdId = admobOnlyAdId
            )
        }
    }

    fun loadSingleNative(
        listPairNative: List<Triple<ViewNativeAd, Int, Boolean>>,
        @StringRes admobOnlyAdId: Int? = NativeAdIdUtils.hasMediaAdmobOnlyId
    ) {
        if (!canLoadNativeAd()) return

        listPairNative.forEachIndexed { index, triple ->
            if (triple.third) {
                startNativeAutoRefreshTimer {
                    loadSingleNative(triple.first, triple.second, admobOnlyAdId = admobOnlyAdId)
                }
            }

            val preloadNativeAd = Fox.ads.consumePreloadNativeAdOrLast(triple.second)

            if (preloadNativeAd != null) {
                preparePopulateNativeAdView(
                    preloadNativeAd,
                    triple.first,
                    index != listPairNative.lastIndex
                )
            } else {
                Fox.ads.refreshNativeAd(
                    adId = triple.second,
                    onAdLoaded = {
                        preparePopulateNativeAdView(
                            it,
                            triple.first,
                            index != listPairNative.lastIndex
                        )
                    },
                    onAdFailed = {
                        if (!triple.first.hasNativeAd()) {
                            showNativeInAppAd(triple.first)
                        }
                    },
                    admobOnlyAdId = admobOnlyAdId
                )
            }
        }
    }

    private fun showNativeInAppAd(viewNativeAd: ViewNativeAd) {
        if (viewModel.isSubscribed || viewModel.isSubscribedAds) return

        Timber.tag(AdDebugTags.NATIVE).d("event=single_in_app_fallback_show host=${this::class.java.simpleName}")
        val inAppAdView = layoutInflater.inflate(
            viewNativeAd.resolveInAppFallbackLayoutRes(),
            viewNativeAd,
            false
        )
        inAppAdView.applyNativeInAppAdLayout()
        inAppAdView.setOnClickListener {
            showSaleOffInApp()
        }
        viewNativeAd.populateCustomAd(inAppAdView)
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
        Timber.tag(AdDebugTags.NATIVE).d("event=single_populate_native host=${this::class.java.simpleName} noDelay=$isNoDelay adapter=${nativeAd.responseInfo?.loadedAdapterResponseInfo?.adSourceName}")
        viewNativeAd.populate(nativeAd)
    }

    fun startNativeAutoRefreshTimer(loadNativeCallback: () -> Unit) {
        if (viewModel.isSubscribed) return

        if (nativeAutoRefreshJob?.isActive == true) return

        nativeAutoRefreshJob = lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (isActive) {
                    delay(TIME_INTERVAL_LOAD_NATIVE_AD)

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
            fullScreenLoadingDialog,
            openNativeAdDialog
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
        if (!canLaunchSaleOffActivity()) {
            Timber.tag(AdDebugTags.INTERSTITIAL).w("event=sale_off_launch_skipped reason=host_not_active host=${this::class.java.simpleName}")
            saleOffCallback = null
            saleOffDismissCallback = null
            callback?.invoke()
            return
        }

        val dummyIntent = Intent()
        applyExtra?.invoke(dummyIntent)
        val isOpenFunction =
            dummyIntent.getBooleanExtra(SubscriptionActivity.IS_OPEN_FUNCTION, true)
        val targetClass = if (isOpenFunction && AppKonfig.isShowInappFreeTrial) {
            SubscriptionFreeTrialActivity::class.java
        } else {
            SubscriptionActivity::class.java
        }
        saleOffCallback = callback
        runCatching {
            saleOffLauncher.launch(Intent(this, targetClass).apply {
                applyExtra?.invoke(this)
            })
        }.onFailure { throwable ->
            saleOffCallback = null
            saleOffDismissCallback = null
            Timber.tag(AdDebugTags.INTERSTITIAL).w(
                throwable,
                "event=sale_off_launch_failed host=${this::class.java.simpleName}"
            )
            callback?.invoke()
        }
    }

    private fun canLaunchSaleOffActivity(): Boolean {
        return !isFinishing &&
                !isDestroyed &&
                lifecycle.currentState.isAtLeast(Lifecycle.State.CREATED)
    }

    fun showSaleOffDialog() {
        if (saleOffDialog == null) {
            saleOffDialog = SaleOffDialog(this)
        }
        saleOffDialog?.setOnSuccessPurchaseListener {
            onInAppPurchaseSuccess()
        }
        saleOffDialog?.setOnClickDismissListener {
            Fox.ads.setBackgroundInterstitialPending(false)
            saleOffDismissCallback?.invoke()
            saleOffDismissCallback = null
            saleOffCallback = null
            saleOffDialog = null
        }
        saleOffDialog?.show()
    }

    protected open fun onInAppPurchaseSuccess() {
        saleOffCallback?.invoke()
        saleOffCallback = null
        saleOffDismissCallback = null
    }

    companion object {
        private val BACKGROUND_OPEN_NATIVE_LOAD_TIMEOUT = 10.seconds
    }
}
