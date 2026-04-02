package fxc.dev.fox_ads

import android.app.Activity
import android.app.Application
import android.app.ActivityManager
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.applovin.sdk.AppLovinPrivacySettings
import com.facebook.ads.AudienceNetworkAds
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.nativead.NativeAd
import com.mbridge.msdk.MBridgeConstans
import com.mbridge.msdk.out.MBridgeSDKFactory
import fxc.dev.common.premium.IPremiumManager
import fxc.dev.fox_ads.constants.AbstractAdsConstants
import fxc.dev.fox_ads.interstitlaAd.InterstitialAdUtils
import fxc.dev.fox_ads.interstitlaAd.InterstitialType
import fxc.dev.fox_ads.nativeAd.NativeAdUtils
import fxc.dev.fox_ads.nativeAd.SingleNativeAdUtils
import fxc.dev.fox_ads.nativeAd.SingleNativePreloadAdUtils
import fxc.dev.fox_ads.rewardedAd.RewardedAdUtils
import fxc.dev.fox_ads.ump.GoogleMobileAdsConsentManager
import fxc.dev.fox_tracking.ITrackingManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class AdsManager private constructor(
    private val application: Application,
    private val trackingManager: ITrackingManager,
    private val premiumManager: IPremiumManager
) : DefaultLifecycleObserver {
    private val activityLifecycleCallbacks = AdActivityLifecycleCallbacks()
    lateinit var interstitialAdUtils: InterstitialAdUtils
    lateinit var backwardInterstitialAdUtils: InterstitialAdUtils
    lateinit var backgroundInterstitialAdUtils: InterstitialAdUtils
    lateinit var openInterstitialAdUtils: InterstitialAdUtils
    lateinit var openInterstitialHighAdUtils: InterstitialAdUtils
    lateinit var openInterstitialMediumAdUtils: InterstitialAdUtils
    lateinit var nativeAdUtils: NativeAdUtils
    lateinit var singleNativeAdUtils: SingleNativeAdUtils
    lateinit var singleNativePreloadAdUtils: SingleNativePreloadAdUtils
    lateinit var rewardedAdUtils: RewardedAdUtils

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

    private var isAfterFlow2f = false

    private var isDebug2F = false

    fun configure(
        adsConstants: AbstractAdsConstants,
        disableAppOpenAdActivities: List<Class<*>> = emptyList()
    ) {
        application.registerActivityLifecycleCallbacks(activityLifecycleCallbacks)
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
        this.disableAppOpenAdActivities = disableAppOpenAdActivities

        //Mintegral
        val sdk = MBridgeSDKFactory.getMBridgeSDK()
        sdk.setConsentStatus(application, MBridgeConstans.IS_SWITCH_ON)
        val mBridgeSDK = MBridgeSDKFactory.getMBridgeSDK()
        mBridgeSDK.setDoNotTrackStatus(application, false)
        AudienceNetworkAds.initialize(application)
        //AppLovin
        AppLovinPrivacySettings.setHasUserConsent(true)
        AppLovinPrivacySettings.setDoNotSell(true)

        interstitialAdUtils = InterstitialAdUtils(
            adsConstants.ADMOB_INTERSTITIAL_ID,
            application,
            this,
            premiumManager,
            trackingManager,
            googleMobileAdsConsentManager,
            InterstitialType.COMMON
        )

        backwardInterstitialAdUtils = InterstitialAdUtils(
            adsConstants.ADMOB_BACKWARD_INTERSTITIAL_ID,
            application,
            this,
            premiumManager,
            trackingManager,
            googleMobileAdsConsentManager,
            InterstitialType.BACKWARD
        )

        backgroundInterstitialAdUtils = InterstitialAdUtils(
            adsConstants.ADMOB_INTERSTITIAL_BACKGROUND_ID,
            application,
            this,
            premiumManager,
            trackingManager,
            googleMobileAdsConsentManager,
            InterstitialType.BACKGROUND,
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
            "all prices open"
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
            "high price open"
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
            "medium price open"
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
        googleMobileAdsConsentManager.gatherConsent(activity) { consentError ->
            if (consentError != null) {
                // Consent not obtained in current session.
                Timber.w(String.format("%s: %s", consentError.errorCode, consentError.message))
            }

            if (googleMobileAdsConsentManager.canRequestAds) {
                initializeMobileAdsSdk()
            }

            listener.onCompletion(consentError?.message)
        }
        // This sample attempts to load ads using consent obtained in the previous session.
        if (googleMobileAdsConsentManager.canRequestAds) {
            initializeMobileAdsSdk()
        }
    }

    private fun initializeMobileAdsSdk() {
        if (isMobileAdsInitializeCalled.getAndSet(true)) {
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            // Initialize the Google Mobile Ads SDK on a background thread.
            MobileAds.initialize(application)

            withContext(Dispatchers.Main) {
                val activityManager = application.getSystemService(ActivityManager::class.java)
                val isLowRamDevice = activityManager?.isLowRamDevice == true

                // Load ads on the main thread, but avoid a burst of concurrent loads on weak devices.
                openInterstitialHighAdUtils.loadAd()

                launch {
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
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        super.onStart(owner)

        if (checkIsShowingFullScreenAd()) {
            Timber.d("Another full screen ad are being displayed. Do not show app open ad over overlapping")
            return
        }

        (activityLifecycleCallbacks.currentActivity as? AppCompatActivity)?.let { currentActivity ->
            if (disableAppOpenAdActivities.any { it.name == currentActivity.javaClass.name } || backgroundInterstitialAdUtils.isPending()) {
                Timber.d("${currentActivity.javaClass.name} disabled show app open ad.")
            } else {
                if (showInter2FIfAvailable(currentActivity) {}) return
                backgroundInterstitialAdUtils.showAd(
                    activity = currentActivity,
                    onAdsShowed = { markFullScreenJustShown() },
                    onAdsClosed = {}
                )
            }
        }
    }

    internal fun markFullScreenJustShown() {
        isShowingFullScreenAd.set(true)
    }

    fun consumeFullScreenJustShown(): Boolean {
        return isShowingFullScreenAd.getAndSet(false)
    }

    fun showInterAd(
        activity: AppCompatActivity,
        callback: (Boolean) -> Unit
    ) {
        if (showInter2FIfAvailable(activity) { isUserInteraction -> callback(isUserInteraction) }) return

        interstitialAdUtils.showAd(
            activity = activity,
            onAdsShowed = { markFullScreenJustShown() },
            onAdsClosed = { isUserInteraction ->
                callback(isUserInteraction)
            })

    }

    fun showInterBackwardAd(
        activity: AppCompatActivity,
        callback: (Boolean) -> Unit
    ) {
        if (showInter2FIfAvailable(activity) { isUserInteraction -> callback(isUserInteraction) }) return

        backwardInterstitialAdUtils.showAd(
            activity = activity,
            onAdsShowed = { markFullScreenJustShown() },
            onAdsClosed = { isUserInteraction ->
                callback(isUserInteraction)
            })
    }

    fun showInter2FIfAvailable(
        activity: AppCompatActivity,
        callback: (Boolean) -> Unit
    ): Boolean {
        when {
            openInterstitialHighAdUtils.isAdAvailable() -> openInterstitialHighAdUtils.showAd(
                activity = activity,
                onAdsShowed = {
                    markFullScreenJustShown()
                    if (isDebug2F) {
                        Toast.makeText(application, "Show 2F inter standby.", Toast.LENGTH_SHORT)
                            .show()
                    }
                },
                onAdsClosed = { isUserInteraction ->
                    callback(isUserInteraction)
                })

            openInterstitialMediumAdUtils.isAdAvailable() -> openInterstitialMediumAdUtils.showAd(
                activity = activity,
                onAdsShowed = {
                    markFullScreenJustShown()
                    if (isDebug2F) {
                        Toast.makeText(application, "Show MF inter standby.", Toast.LENGTH_SHORT)
                            .show()
                    }
                },
                onAdsClosed = { isUserInteraction ->
                    callback(isUserInteraction)
                })

            openInterstitialAdUtils.isAdAvailable() -> openInterstitialAdUtils.showAd(
                activity = activity,
                onAdsShowed = {
                    markFullScreenJustShown()
                    if (isDebug2F) {
                        Toast.makeText(
                            application,
                            "Show all price inter standby.",
                            Toast.LENGTH_SHORT
                        )
                            .show()
                    }
                },
                onAdsClosed = { isUserInteraction ->
                    callback(isUserInteraction)
                })

            else -> {
                if (isDebug2F) {
                    Toast.makeText(
                        application,
                        "No inter standby.",
                        Toast.LENGTH_SHORT
                    )
                        .show()
                }
                return false
            }
            // 2F not available
        }
        return true // otherwise 2F is showed
    }

    fun getNative2FIfAvailable(): NativeAd? {

        if (!isAfterFlow2f) return null

        singleNativePreloadAdUtils.getFirst2FAd()?.let {
            if (isDebug2F) {
                Toast.makeText(application, "Show ${it.tagName}.", Toast.LENGTH_SHORT).show()
            }
            return it.ad
        }

        return null
    }

    fun updateIsAfterFlow2f(value: Boolean) {
        isAfterFlow2f = value
    }

    fun updateIsDebug2F(value: Boolean) {
        isDebug2F = value
    }

    fun preloadNativeAd(
        @StringRes adId: Int,
        onAdLoaded: ((NativeAd) -> Unit)? = null,
        onAdFailed: ((AdError) -> Unit)? = null
    ) {
        nativeAdUtils.loadAd(adId, false, onAdLoaded, onAdFailed)
    }

    fun refreshNativeAd(
        @StringRes adId: Int,
        onAdLoaded: ((NativeAd) -> Unit)? = null,
        onAdFailed: ((AdError) -> Unit)? = null
    ) {
        val native2FAd = getNative2FIfAvailable()

        if (native2FAd != null) {
            onAdLoaded?.invoke(native2FAd)
            return
        }

        nativeAdUtils.loadAd(adId, true, onAdLoaded, onAdFailed)
    }

    fun getPreloadNativeAdById(@StringRes adId: Int): NativeAd? {
        return getNative2FIfAvailable() ?: nativeAdUtils.getAdById(adId)
        ?: nativeAdUtils.getLastAd()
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
