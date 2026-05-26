package fxc.dev.fox_ads

import android.app.Activity
import android.app.Application
import android.app.ActivityManager
import android.content.Context
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import androidx.core.os.bundleOf
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.applovin.sdk.AppLovinPrivacySettings
import com.bytedance.sdk.openadsdk.api.PAGConstant
import com.google.ads.mediation.pangle.PangleMediationAdapter
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.initialization.AdapterStatus
import com.google.android.gms.ads.initialization.InitializationStatus
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.rewarded.RewardItem
import com.mbridge.msdk.MBridgeConstans
import com.mbridge.msdk.out.MBridgeSDKFactory
import fxc.dev.ads_debug_kit.AdsDebugLogFormat.Tag as AdDebugTags
import fxc.dev.common.premium.IPremiumManager
import fxc.dev.fox_ads.constants.AbstractAdsConstants
import fxc.dev.fox_ads.interstitlaAd.InterstitialAdUtils
import fxc.dev.fox_ads.interstitlaAd.InterstitialType
import fxc.dev.fox_ads.nativeAd.NativeAdUtils
import fxc.dev.fox_ads.nativeAd.SingleNativeAdUtils
import fxc.dev.fox_ads.nativeAd.SingleNativePreloadAdUtils
import fxc.dev.fox_ads.nativeAd.native2FAd.Native2FAd
import fxc.dev.fox_ads.rewardedAd.RewardedAdUtils
import fxc.dev.fox_ads.ump.GoogleMobileAdsConsentManager
import fxc.dev.fox_tracking.AdEventConstants
import fxc.dev.fox_tracking.EventKeyConstants
import fxc.dev.fox_tracking.EventTypeConstants
import fxc.dev.fox_tracking.ITrackingManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class AdsManager private constructor(
    private val application: Application,
    private val trackingManager: ITrackingManager,
    private val premiumManager: IPremiumManager
) : DefaultLifecycleObserver {
    private val activityLifecycleCallbacks = AdActivityLifecycleCallbacks()
    private lateinit var interstitialAdUtils: InterstitialAdUtils
    private lateinit var backwardInterstitialAdUtils: InterstitialAdUtils
    private lateinit var backgroundInterstitialAdUtils: InterstitialAdUtils
    private lateinit var openInterstitialAdUtils: InterstitialAdUtils
    private lateinit var openInterstitialHighAdUtils: InterstitialAdUtils
    private lateinit var openInterstitialMediumAdUtils: InterstitialAdUtils
    private lateinit var admobOnlyInterstitialAdUtils: InterstitialAdUtils
    private lateinit var nativeAdUtils: NativeAdUtils
    private lateinit var singleNativeAdUtils: SingleNativeAdUtils
    private lateinit var singleNativePreloadAdUtils: SingleNativePreloadAdUtils
    private lateinit var rewardedAdUtils: RewardedAdUtils

    val nativeAdsFlow
        get() = nativeAdUtils.nativeAdsFlow

    private lateinit var disableAppOpenAdActivities: List<Class<*>>

    private var lastTimeShowInterstitialAd = 0L
    private var timeIntervalShowInterstitialAd: Duration =
        DEFAULT_TIME_INTERVAL_SHOW_INTERSTITIAL_AD

    private var lastTimeShowOpenAd = 0L
    private var timeIntervalShowFullAd: Duration =
        DEFAULT_TIME_INTERVAL_SHOW_FULL_AD

    private var isShowingFullScreenAd = AtomicBoolean(false)

    private val googleMobileAdsConsentManager =
        GoogleMobileAdsConsentManager.getInstance(application)
    private val isMobileAdsInitializeCalled = AtomicBoolean(false)
    private val isConsentGathering = AtomicBoolean(false)
    private val pendingConsentCallbacks = mutableListOf<(String?) -> Unit>()

    private var isAfterFlow2f = false

    private var onBackgroundInterstitialFallback: ((AppCompatActivity, () -> Unit) -> Unit)? = null
    private var onBackgroundOpenNativeAd: ((AppCompatActivity, BackgroundOpenNativeAdCallbacks) -> Boolean)? = null
    private var lastConsentRequestAt = 0L
    private lateinit var deferAutoConsentActivities: List<Class<*>>

    fun configure(
        adsConstants: AbstractAdsConstants,
        disableAppOpenAdActivities: List<Class<*>> = emptyList(),
        deferAutoConsentActivities: List<Class<*>> = emptyList()
    ) {
        application.registerActivityLifecycleCallbacks(activityLifecycleCallbacks)
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
        this.disableAppOpenAdActivities = disableAppOpenAdActivities
        this.deferAutoConsentActivities = deferAutoConsentActivities

        interstitialAdUtils = InterstitialAdUtils(
            adsConstants.ADMOB_INTERSTITIAL_ID,
            application,
            this,
            premiumManager,
            trackingManager,
            googleMobileAdsConsentManager,
            InterstitialType.COMMON,
            tag = ADS_INTERSTITIAL_ID
        )

        backwardInterstitialAdUtils = InterstitialAdUtils(
            adsConstants.ADMOB_BACKWARD_INTERSTITIAL_ID,
            application,
            this,
            premiumManager,
            trackingManager,
            googleMobileAdsConsentManager,
            InterstitialType.BACKWARD,
            tag = ADS_INTERSTITIAL_BACKWARD_ID
        )

        backgroundInterstitialAdUtils = InterstitialAdUtils(
            adsConstants.ADMOB_INTERSTITIAL_BACKGROUND_ID,
            application,
            this,
            premiumManager,
            trackingManager,
            googleMobileAdsConsentManager,
            InterstitialType.BACKGROUND,
            tag = ADS_INTERSTITIAL_BACKGROUND_ID
        )

        openInterstitialAdUtils = InterstitialAdUtils(
            adsConstants.ADMOB_INTERSTITIAL_OPEN_ID,
            application,
            this,
            premiumManager,
            trackingManager,
            googleMobileAdsConsentManager,
            InterstitialType.OPEN,
            false,
            ADS_INTERSTITIAL_OPEN_ID
        )

        openInterstitialHighAdUtils = InterstitialAdUtils(
            adsConstants.ADMOB_INTERSTITIAL_OPEN_HIGH_ID,
            application,
            this,
            premiumManager,
            trackingManager,
            googleMobileAdsConsentManager,
            InterstitialType.OPEN,
            true,
            ADS_INTERSTITIAL_OPEN_2F_ID
        )

        openInterstitialMediumAdUtils = InterstitialAdUtils(
            adsConstants.ADMOB_INTERSTITIAL_OPEN_MEDIUM_ID,
            application,
            this,
            premiumManager,
            trackingManager,
            googleMobileAdsConsentManager,
            InterstitialType.OPEN,
            false,
            ADS_INTERSTITIAL_OPEN_MF_ID
        )

        admobOnlyInterstitialAdUtils = InterstitialAdUtils(
            adsConstants.ADMOB_INTERSTITIAL_ADMOB_ONLY_ID,
            application,
            this,
            premiumManager,
            trackingManager,
            googleMobileAdsConsentManager,
            InterstitialType.COMMON,
            false,
            ADS_INTERSTITIAL_ADMOB_ONLY_ID
        )

        nativeAdUtils = NativeAdUtils(
            application,
            premiumManager,
            trackingManager,
            googleMobileAdsConsentManager
        )

        singleNativeAdUtils = SingleNativeAdUtils(
            premiumManager,
            trackingManager,
            googleMobileAdsConsentManager
        )

        singleNativePreloadAdUtils = SingleNativePreloadAdUtils(
            premiumManager = premiumManager,
            trackingManager = trackingManager,
            googleMobileAdsConsentManager = googleMobileAdsConsentManager,
            context = application.applicationContext,
            activityLifecycleCallbacks = activityLifecycleCallbacks
        )

        rewardedAdUtils = RewardedAdUtils(
            adsConstants.ADMOB_REWARDED_ID,
            adsConstants.ADMOB_REWARDED_ADMOB_ONLY_ID,
            this,
            premiumManager,
            trackingManager,
            googleMobileAdsConsentManager
        )
    }

    fun gatherConsent(
        activity: Activity,
        listener: OnGatherConsentListener
    ) {
        requestConsentUpdate(
            activity = activity,
            source = "explicit",
            enforceRetryInterval = false
        ) { error ->
            listener.onCompletion(error)
        }
    }

    private fun requestConsentUpdate(
        activity: Activity,
        source: String,
        enforceRetryInterval: Boolean = true,
        onCompleted: ((String?) -> Unit)? = null
    ) {
        if (googleMobileAdsConsentManager.canRequestAds) {
            initializeMobileAdsSdk()
            onCompleted?.invoke(null)
            return
        }

        val now = System.currentTimeMillis()
        if (enforceRetryInterval &&
            now - lastConsentRequestAt < CONSENT_REQUEST_RETRY_INTERVAL.inWholeMilliseconds
        ) {
            Timber.tag(AdDebugTags.INIT).d("event=consent_request_skipped reason=retry_interval source=$source")
            onCompleted?.invoke("Consent request retry interval has not elapsed.")
            return
        }

        onCompleted?.let { callback ->
            synchronized(pendingConsentCallbacks) {
                pendingConsentCallbacks.add(callback)
            }
        }

        if (!isConsentGathering.compareAndSet(false, true)) {
            Timber.tag(AdDebugTags.INIT).d("event=consent_request_skipped reason=in_progress source=$source")
            return
        }

        lastConsentRequestAt = now
        Timber.tag(AdDebugTags.INIT).d("event=consent_request_start source=$source activity=${activity::class.java.simpleName}")
        googleMobileAdsConsentManager.gatherConsent(activity) { consentError ->
            if (consentError != null) {
                // Consent not obtained in current session.
                Timber.tag(AdDebugTags.INIT).w("event=consent_failed code=${consentError.errorCode} message=${consentError.message}")
            }

            val canRequestAds = googleMobileAdsConsentManager.canRequestAds
            Timber.tag(AdDebugTags.INIT).d("event=consent_request_complete source=$source canRequestAds=$canRequestAds")
            if (canRequestAds) {
                initializeMobileAdsSdk()
            }

            val callbacks = synchronized(pendingConsentCallbacks) {
                pendingConsentCallbacks.toList().also { pendingConsentCallbacks.clear() }
            }
            isConsentGathering.set(false)
            callbacks.forEach { it(consentError?.message) }
        }
        // This sample attempts to load ads using consent obtained in the previous session.
        if (googleMobileAdsConsentManager.canRequestAds) {
            initializeMobileAdsSdk()
        }
    }

    private fun canRequestAdsOrBootstrapConsent(source: String): Boolean {
        if (googleMobileAdsConsentManager.canRequestAds) {
            initializeMobileAdsSdk()
            return true
        }

        val activity = activityLifecycleCallbacks.currentActivity as? Activity
        if (activity == null) {
            Timber.tag(AdDebugTags.INIT).d("event=consent_request_skipped reason=no_activity source=$source")
            return false
        }

        if (deferAutoConsentActivities.any { it.name == activity.javaClass.name }) {
            Timber.tag(AdDebugTags.INIT).d("event=consent_request_deferred source=$source activity=${activity::class.java.simpleName}")
            return false
        }

        requestConsentUpdate(activity, source)
        return false
    }

    private fun initializeMobileAdsSdk() {
        if (isMobileAdsInitializeCalled.getAndSet(true)) {
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            applyMediationPrivacySettingsBeforeGmaInit()
            // Initialize the Google Mobile Ads SDK on a background thread.
            MobileAds.initialize(application) { initStatus ->
                logAdapterHealth(initStatus)
                CoroutineScope(Dispatchers.Main).launch {
                    applyMediationPrivacySettingsAfterGmaInit()
                    preloadInitialAds()
                }
            }
        }
    }

    private fun applyMediationPrivacySettingsBeforeGmaInit() {
        MBridgeSDKFactory.getMBridgeSDK().setConsentStatus(
            application,
            MBridgeConstans.IS_SWITCH_ON
        )
        AppLovinPrivacySettings.setHasUserConsent(true)
        AppLovinPrivacySettings.setDoNotSell(true)
        PangleMediationAdapter.setPAConsent(
            PAGConstant.PAGPAConsentType.PAG_PA_CONSENT_TYPE_CONSENT
        )
    }

    private fun applyMediationPrivacySettingsAfterGmaInit() {
        MBridgeSDKFactory.getMBridgeSDK().setDoNotTrackStatus(application, false)
    }

    private fun preloadInitialAds() {
        val activityManager = application.getSystemService(ActivityManager::class.java)
        val isLowRamDevice = activityManager?.isLowRamDevice == true

        // Load ads on the main thread, but avoid a burst of concurrent loads on weak devices.
        openInterstitialHighAdUtils.loadAd()

        CoroutineScope(Dispatchers.Main).launch {
            delay(if (isLowRamDevice) 2.seconds else 0.75.seconds)
            openInterstitialMediumAdUtils.loadAd()

            delay(if (isLowRamDevice) 3.seconds else 1.seconds)
            openInterstitialAdUtils.loadAd()

            delay(if (isLowRamDevice) 3.seconds else 0.75.seconds)
            interstitialAdUtils.loadAd()

            delay(if (isLowRamDevice) 3.seconds else 0.75.seconds)
            backwardInterstitialAdUtils.loadAd()

            // Background/open ad is optional; load last to minimize memory spike.
            delay(if (isLowRamDevice) 3.seconds else 1.seconds)
            backgroundInterstitialAdUtils.loadAd()
        }
    }

    private fun logAdapterHealth(initStatus: InitializationStatus) {
        val failedAdapters = initStatus.adapterStatusMap
            .filterValues { it.initializationState != AdapterStatus.State.READY }
            .map { (adapterClass, status) ->
                val name = adapterClass.substringAfterLast(".")
                Timber.tag(AdDebugTags.INIT).w("event=adapter_not_ready adapter=$name description=${status.description}")
                name
            }

        if (failedAdapters.isEmpty()) return

        val firebaseBundle = bundleOf(
            EventKeyConstants.EVENT_NAME to AdEventConstants.AD_ADAPTERS_FAILED,
            EventKeyConstants.FAILED to failedAdapters.joinToString(","),
            EventKeyConstants.COUNTRY to Locale.getDefault().country,
            EventKeyConstants.SESSION to nextAdapterHealthSession()
        )
        trackingManager.logCustomEvent(
            bundleOf(EventTypeConstants.FIREBASE to firebaseBundle)
        )
    }

    private fun nextAdapterHealthSession(): Long {
        val sharedPreferences = application.getSharedPreferences(
            ADS_ADAPTER_HEALTH_PREFERENCES,
            Context.MODE_PRIVATE
        )
        val nextSession = sharedPreferences.getLong(ADS_ADAPTER_HEALTH_SESSION, 0L) + 1L
        sharedPreferences.edit { putLong(ADS_ADAPTER_HEALTH_SESSION, nextSession) }
        return nextSession
    }

    private fun showAdmobOnlyInterstitialAd(
        activity: AppCompatActivity,
        onAdmobOnlyFailed: () -> Unit,
        callback: (Boolean) -> Unit
    ) {
        Timber.tag(AdDebugTags.INTERSTITIAL).d("event=admob_only_show_requested activity=${activity::class.java.simpleName}")
        admobOnlyInterstitialAdUtils.loadAndShowAd(
            activity = activity,
            onAdsShowed = { markFullScreenJustShown() },
            onAdsClosed = { isUserInteraction ->
                if (isUserInteraction) {
                    Timber.tag(AdDebugTags.INTERSTITIAL).d("event=admob_only_show_completed activity=${activity::class.java.simpleName}")
                    callback(true)
                } else {
                    Timber.tag(AdDebugTags.INTERSTITIAL).d("event=admob_only_show_failed activity=${activity::class.java.simpleName}")
                    onAdmobOnlyFailed()
                }
            }
        )
    }

    fun showRewardedAd(
        activity: AppCompatActivity,
        onAdShowed: () -> Unit,
        onRewarded: (RewardItem) -> Unit,
        onAdDismissed: () -> Unit,
        onLoadFailed: () -> Unit
    ) {
        rewardedAdUtils.showRewardedAd(
            activity = activity,
            onAdShowed = onAdShowed,
            onRewarded = onRewarded,
            onAdDismissed = onAdDismissed,
            onLoadFailed = onLoadFailed
        )
    }

    fun showInterAd(
        activity: AppCompatActivity,
        onAdmobOnlyFailed: () -> Unit,
        callback: (Boolean) -> Unit
    ) {
        if (showInter2FIfAvailable(activity) { isUserInteraction -> callback(isUserInteraction) }) return

        val showAdmobOnly = {
            showAdmobOnlyInterstitialAd(activity, onAdmobOnlyFailed, callback)
        }

        interstitialAdUtils.showAd(
            activity = activity,
            onAdsShowed = { markFullScreenJustShown() },
            onAdsClosed = { isUserInteraction ->
                callback(isUserInteraction)
            },
            onAdNotAvailable = showAdmobOnly,
            onAdFailedToShow = showAdmobOnly
        )
    }

    fun showOpenInterstitialAd(
        activity: AppCompatActivity,
        onAdShowed: () -> Unit,
        onAdmobOnlyFailed: () -> Unit,
        callback: (Boolean) -> Unit
    ) {
        val showAdmobOnly = {
            showAdmobOnlyInterstitialAd(activity, onAdmobOnlyFailed, callback)
        }

        openInterstitialAdUtils.showAd(
            activity = activity,
            onAdsShowed = {
                markFullScreenJustShown()
                onAdShowed()
            },
            onAdsClosed = { wasAdShowed ->
                if (wasAdShowed) {
                    callback(true)
                } else {
                    showAdmobOnly()
                }
            },
            onAdNotAvailable = showAdmobOnly,
            onAdFailedToShow = showAdmobOnly
        )
    }

    fun showOpenHighInterstitialAd(
        activity: AppCompatActivity,
        onAdShowed: () -> Unit,
        onAdClosed: (Boolean) -> Unit
    ) {
        openInterstitialHighAdUtils.showAd(
            activity = activity,
            onAdsShowed = {
                markFullScreenJustShown()
                onAdShowed()
            },
            onAdsClosed = onAdClosed
        )
    }

    fun showOpenMediumInterstitialAd(
        activity: AppCompatActivity,
        onAdShowed: () -> Unit,
        onAdClosed: (Boolean) -> Unit
    ) {
        openInterstitialMediumAdUtils.showAd(
            activity = activity,
            onAdsShowed = {
                markFullScreenJustShown()
                onAdShowed()
            },
            onAdsClosed = onAdClosed
        )
    }

    fun isOpenHighInterstitialAvailable(): Boolean = openInterstitialHighAdUtils.isAdAvailable()

    fun isOpenMediumInterstitialAvailable(): Boolean = openInterstitialMediumAdUtils.isAdAvailable()

    fun isOpenInterstitialAvailable(): Boolean = openInterstitialAdUtils.isAdAvailable()

    fun isOpenHighInterstitialLoadFailed(): Boolean = openInterstitialHighAdUtils.isLoadFail()

    fun isOpenMediumInterstitialLoadFailed(): Boolean = openInterstitialMediumAdUtils.isLoadFail()

    fun isOpenInterstitialLoadFailed(): Boolean = openInterstitialAdUtils.isLoadFail()

    fun loadOpenInterstitialAd() {
        openInterstitialAdUtils.loadAd()
    }

    fun retryPendingAdsOnNetworkAvailable() {
        singleNativePreloadAdUtils.retryOnNetworkAvailable()
        openInterstitialHighAdUtils.retryOnNetworkAvailable()
    }

    fun setBackgroundInterstitialPending(isPending: Boolean) {
        backgroundInterstitialAdUtils.setPendingShowAd(isPending)
    }

    fun setOnBackgroundInterstitialFallbackListener(
        listener: ((AppCompatActivity, () -> Unit) -> Unit)?
    ) {
        onBackgroundInterstitialFallback = listener
    }

    fun setOnBackgroundOpenNativeAdListener(
        listener: ((AppCompatActivity, BackgroundOpenNativeAdCallbacks) -> Boolean)?
    ) {
        onBackgroundOpenNativeAd = listener
    }

    override fun onStart(owner: LifecycleOwner) {
        super.onStart(owner)

        val currentActivity = activityLifecycleCallbacks.currentActivity as? AppCompatActivity ?: return

        if (!premiumManager.isSubscribed() &&
            !premiumManager.isSubscribedAds() &&
            !canRequestAdsOrBootstrapConsent("process_foreground")
        ) {
            return
        }

        if (checkIsShowingFullScreenAd()) {
            Timber.tag(AdDebugTags.INTERSTITIAL).d("event=background_show_skipped reason=fullscreen_overlap")
            return
        }

        if (disableAppOpenAdActivities.any { it.name == currentActivity.javaClass.name } || backgroundInterstitialAdUtils.isPending()) {
            Timber.tag(AdDebugTags.INTERSTITIAL).d("event=background_show_skipped reason=disabled_or_pending activity=${currentActivity.javaClass.name}")
        } else {
            val isOpenNativeHandled = onBackgroundOpenNativeAd?.invoke(
                currentActivity,
                BackgroundOpenNativeAdCallbacks(this)
            ) == true
            if (isOpenNativeHandled) {
                Timber.tag(AdDebugTags.NATIVE).d("event=background_open_native_handled activity=${currentActivity.javaClass.name}")
                return
            }

            if (showInter2FIfAvailable(currentActivity) {}) return
            val showAdmobOnly = {
                showAdmobOnlyInterstitialAd(
                    activity = currentActivity,
                    onAdmobOnlyFailed = {
                        showBackgroundInterstitialInAppFallback(currentActivity)
                    },
                    callback = {}
                )
            }
            backgroundInterstitialAdUtils.showAd(
                activity = currentActivity,
                onAdsShowed = { markFullScreenJustShown() },
                onAdsClosed = { wasAdShowed ->
                    if (!wasAdShowed) {
                        showAdmobOnly()
                    }
                },
                onAdNotAvailable = showAdmobOnly,
                onAdFailedToShow = showAdmobOnly
            )
        }
    }

    private fun showBackgroundInterstitialInAppFallback(activity: AppCompatActivity) {
        if (!canShowInterstitialLikeFallback()) return

        onBackgroundInterstitialFallback?.invoke(activity) {
            updateLastTimeShowInterstitialAd(System.currentTimeMillis())
        }
    }

    private fun canShowInterstitialLikeFallback(): Boolean {
        return System.currentTimeMillis() - getLastTimeShowInterstitialAd() >=
                getTimeIntervalShowInterstitialAd().inWholeMilliseconds
    }

    fun canShowInterstitialLikeAd(): Boolean = canShowInterstitialLikeFallback()

    fun markInterstitialLikeFallbackCompleted() {
        updateLastTimeShowInterstitialAd(System.currentTimeMillis())
    }

    internal fun markFullScreenJustShown() {
        isShowingFullScreenAd.set(true)
    }

    fun consumeFullScreenJustShown(): Boolean {
        return isShowingFullScreenAd.getAndSet(false)
    }

    fun showInterBackwardAd(
        activity: AppCompatActivity,
        onAdmobOnlyFailed: () -> Unit,
        callback: (Boolean) -> Unit
    ) {
        if (showInter2FIfAvailable(activity) { isUserInteraction -> callback(isUserInteraction) }) return

        val showAdmobOnly = {
            showAdmobOnlyInterstitialAd(activity, onAdmobOnlyFailed, callback)
        }

        backwardInterstitialAdUtils.showAd(
            activity = activity,
            onAdsShowed = { markFullScreenJustShown() },
            onAdsClosed = { isUserInteraction ->
                callback(isUserInteraction)
            },
            onAdNotAvailable = showAdmobOnly,
            onAdFailedToShow = showAdmobOnly
        )
    }

    private fun showInter2FIfAvailable(
        activity: AppCompatActivity,
        callback: (Boolean) -> Unit
    ): Boolean {
        when {
            openInterstitialHighAdUtils.isAdAvailable() -> openInterstitialHighAdUtils.showAd(
                activity = activity,
                onAdsShowed = {
                    markFullScreenJustShown()
                },
                onAdsClosed = { isUserInteraction ->
                    callback(isUserInteraction)
                })

            openInterstitialMediumAdUtils.isAdAvailable() -> openInterstitialMediumAdUtils.showAd(
                activity = activity,
                onAdsShowed = {
                    markFullScreenJustShown()
                },
                onAdsClosed = { isUserInteraction ->
                    callback(isUserInteraction)
                })

            openInterstitialAdUtils.isAdAvailable() -> openInterstitialAdUtils.showAd(
                activity = activity,
                onAdsShowed = {
                    markFullScreenJustShown()
                },
                onAdsClosed = { isUserInteraction ->
                    callback(isUserInteraction)
                })

            else -> {
                return false
            }
            // 2F not available
        }
        return true // otherwise 2F is showed
    }

    private fun getNative2FIfAvailable(): NativeAd? {

        if (!isAfterFlow2f) return null

        singleNativePreloadAdUtils.getFirst2FAd()?.let {
            return it.ad
        }

        return null
    }

    fun preloadNative2FAd(native2FAd: Native2FAd) {
        if (!canRequestAdsOrBootstrapConsent("preload_native_2f")) return

        singleNativePreloadAdUtils.loadAd(native2FAd)
    }

    fun isNative2FAvailable(tag: String): Boolean {
        return singleNativePreloadAdUtils.isAdAvailable(tag)
    }

    fun getNative2FAd(tag: String): NativeAd? {
        return singleNativePreloadAdUtils.getNative2FAd(tag)
    }

    fun loadListNativeAds(
        activity: Activity,
        @StringRes adId: Int,
        numberOfAdsToLoad: Int,
        onLoadFailed: () -> Unit,
        onAdLoaded: (NativeAd) -> Unit
    ) {
        if (!canRequestAdsOrBootstrapConsent("load_list_native")) {
            onLoadFailed()
            return
        }

        singleNativeAdUtils.loadAd(
            activity = activity,
            adId = adId,
            numberOfAdsToLoad = numberOfAdsToLoad,
            onLoadFailed = onLoadFailed,
            onAdLoaded = onAdLoaded
        )
    }

    fun updateIsAfterFlow2f(value: Boolean) {
        isAfterFlow2f = value
    }

    fun preloadNativeAd(
        @StringRes adId: Int,
        onAdLoaded: ((NativeAd) -> Unit)? = null,
        onAdFailed: (() -> Unit)? = null,
        @StringRes admobOnlyAdId: Int? = null
    ) {
        if (!canRequestAdsOrBootstrapConsent("preload_native")) {
            onAdFailed?.invoke()
            return
        }

        nativeAdUtils.loadAd(adId, false, onAdLoaded, onAdFailed, admobOnlyAdId)
    }

    fun refreshNativeAd(
        @StringRes adId: Int,
        onAdLoaded: ((NativeAd) -> Unit)? = null,
        onAdFailed: (() -> Unit)? = null,
        @StringRes admobOnlyAdId: Int? = null
    ) {
        if (!canRequestAdsOrBootstrapConsent("refresh_native")) {
            onAdFailed?.invoke()
            return
        }

        val native2FAd = getNative2FIfAvailable()

        if (native2FAd != null) {
            onAdLoaded?.invoke(native2FAd)
            return
        }

        nativeAdUtils.loadAd(adId, true, onAdLoaded, onAdFailed, admobOnlyAdId)
    }

    fun consumePreloadNativeAdOrLast(@StringRes adId: Int): NativeAd? {
        // Prefer the requested placement cache. If it is empty, use the latest cached native ad
        // so the UI can still rotate to an available ad before requesting a new one.
        return getNative2FIfAvailable() ?: nativeAdUtils.consumeAdById(adId)
        ?: nativeAdUtils.consumeLastAd()
    }

    fun consumePreloadNativeAd(@StringRes adId: Int): NativeAd? {
        return nativeAdUtils.consumeAdById(adId)
    }

    fun updateTimeIntervalShowInterstitialAd(interval: Duration) {
        timeIntervalShowInterstitialAd = interval
    }

    internal fun getTimeIntervalShowInterstitialAd() = timeIntervalShowInterstitialAd

    internal fun updateLastTimeShowInterstitialAd(value: Long) {
        lastTimeShowInterstitialAd = value
    }

    internal fun getLastTimeShowInterstitialAd() = lastTimeShowInterstitialAd

    fun updateTimeIntervalShowFullAd(interval: Duration) {
        timeIntervalShowFullAd = interval
    }

    internal fun getTimeIntervalShowFullAd() = timeIntervalShowFullAd

    internal fun updateLastTimeShowOpenAd(value: Long) {
        lastTimeShowOpenAd = value
    }

    internal fun getLastTimeShowOpenAd() = lastTimeShowOpenAd

    internal fun checkIsShowingFullScreenAd() = isShowingFullScreenAd.get()

    internal fun updateIsShowingFullScreenAd(value: Boolean) {
        isShowingFullScreenAd.set(value)
    }

    interface OnGatherConsentListener {
        fun onCompletion(error: String?)
    }

    companion object {
        private val DEFAULT_TIME_INTERVAL_SHOW_INTERSTITIAL_AD: Duration = 30.seconds
        private val DEFAULT_TIME_INTERVAL_SHOW_FULL_AD: Duration = 60.seconds
        private val CONSENT_REQUEST_RETRY_INTERVAL: Duration = 30.seconds
        private const val ADS_ADAPTER_HEALTH_PREFERENCES = "ads_adapter_health_preferences"
        private const val ADS_ADAPTER_HEALTH_SESSION = "ads_adapter_health_session"
        private const val ADS_INTERSTITIAL_ID = "ads_interstitial_id"
        private const val ADS_INTERSTITIAL_BACKWARD_ID = "ads_interstitial_backward_id"
        private const val ADS_INTERSTITIAL_OPEN_ID = "ads_interstitial_open_id"
        private const val ADS_INTERSTITIAL_BACKGROUND_ID = "ads_interstitial_background_id"
        private const val ADS_INTERSTITIAL_ADMOB_ONLY_ID = "ads_interstitial_admob_only_id"
        private const val ADS_INTERSTITIAL_OPEN_2F_ID = "ads_interstitial_open_2F_id"
        private const val ADS_INTERSTITIAL_OPEN_MF_ID = "ads_interstitial_open_MF_id"

        @Volatile
        private var instance: AdsManager? = null

        /**
         * Returns the singleton instance of AdsManager.
         *
         * @return The AdsManager instance.
         */
        internal fun getInstance(): AdsManager =
            instance ?: synchronized(this) {
                instance ?: throw AssertionError("You have to call initialize first")
            }

        internal fun initialize(
            application: Application,
            trackingManager: ITrackingManager,
            premiumManager: IPremiumManager
        ): AdsManager {
            if (instance != null) throw AssertionError("You already initialized me")
            return AdsManager(application, trackingManager, premiumManager).also { instance = it }
        }
    }
}
