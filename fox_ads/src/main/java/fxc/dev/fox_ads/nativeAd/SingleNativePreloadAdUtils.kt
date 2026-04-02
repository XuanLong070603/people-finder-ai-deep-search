package fxc.dev.fox_ads.nativeAd

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.core.os.bundleOf
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.VideoOptions
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import fxc.dev.common.premium.IPremiumManager
import fxc.dev.fox_ads.AdActivityLifecycleCallbacks
import fxc.dev.fox_ads.base.BaseAdUtils
import fxc.dev.fox_ads.extensions.trackAdRevenueOnPaid
import fxc.dev.fox_ads.nativeAd.native2FAd.Native2FAd
import fxc.dev.fox_ads.nativeAd.native2FAd.Native2FType
import fxc.dev.fox_ads.nativeAd.native2FAd.NativeAdStatus
import fxc.dev.fox_ads.nativeAd.native2FAd.NativeAdStatusType
import fxc.dev.fox_ads.ump.GoogleMobileAdsConsentManager
import fxc.dev.fox_tracking.AdEventConstants
import fxc.dev.fox_tracking.AdTypeConstants
import fxc.dev.fox_tracking.EventKeyConstants
import fxc.dev.fox_tracking.EventTypeConstants
import fxc.dev.fox_tracking.ITrackingManager
import timber.log.Timber
import kotlin.time.Duration.Companion.seconds

class SingleNativePreloadAdUtils internal constructor(
    private val premiumManager: IPremiumManager,
    private val trackingManager: ITrackingManager,
    private val googleMobileAdsConsentManager: GoogleMobileAdsConsentManager,
    private val context: Context,
    private val activityLifecycleCallbacks: AdActivityLifecycleCallbacks
) : BaseAdUtils(premiumManager, trackingManager) {

    companion object {
        private val RETRY_DELAY_MS = 3.seconds
        const val INIT_RETRY_COUNT = Int.MAX_VALUE
    }

    // Lưu Native2FAd và số lần retry còn lại
    private val nativeAdsMap = mutableMapOf<String, Native2FAd>()
    private val loadedNativeAdsTagList = mutableMapOf<String, NativeAdStatus>()
    private var hasNetworkPending = false
    private var remainingRetry: Int = INIT_RETRY_COUNT

    fun loadAd(
        native2FAd: Native2FAd,
        onLoadFailed: (() -> Unit)? = null,
        onAdLoaded: ((Native2FAd) -> Unit)? = null
    ) {
        if (!googleMobileAdsConsentManager.canRequestAds) {
            Timber.d("[${native2FAd.tagName}] Consent not granted → skip load.")
            onLoadFailed?.invoke()
            return
        }

        val tag = native2FAd.tagName

        val videoOptions = VideoOptions.Builder()
            .setStartMuted(true)
            .build()

        val nativeAdOptions = NativeAdOptions.Builder()
            .setVideoOptions(videoOptions)
            .build()

        val adListener = object : AdListener() {
            override fun onAdFailedToLoad(adError: LoadAdError) {
                onLoadFailed?.invoke()

                // for debug
                Timber.e("[$tag] Ad failed for ${native2FAd.adId} → ${adError.message} (errorCode: ${adError.code})")
                updateAdStatus(tag) { current ->
                    current.increment(NativeAdStatusType.FAILED)
                }

                if (adError.code in listOf(
                        AdRequest.ERROR_CODE_NETWORK_ERROR,
                        AdRequest.ERROR_CODE_INTERNAL_ERROR
                    )
                ) {
                    Timber.w("[$tag] Network error detected → stop retry, will retry when network available")
                    hasNetworkPending = true
                    return
                }

                if (adError.code == AdRequest.ERROR_CODE_NO_FILL) {
                    Timber.w("[$tag] No fill error detected → stop retry")
                    return
                }

                retryLoadAd(native2FAd)
            }

            override fun onAdClicked() {
                Timber.w("[$tag] click ne")
                activityLifecycleCallbacks.currentActivity?.let {
                    val firebaseBundle = bundleOf(
                        firebaseConstants.SCREEN_NAME to it::class.java.simpleName,
                        firebaseConstants.AD_TYPE to AdTypeConstants.NATIVE,
                        firebaseConstants.UNIT_ID to native2FAd.adId,
                        EventKeyConstants.EVENT_NAME to AdEventConstants.NATIVE_AD_CLICK
                    )
                    trackingManager.logCustomEvent(
                        bundleOf(
                            EventTypeConstants.ADJUST to adjustTokenConstants.NATIVE_AD_CLICK,
                            EventTypeConstants.FIREBASE to firebaseBundle,
                            EventTypeConstants.FACEBOOK to AdEventConstants.NATIVE_AD_CLICK
                        )
                    )
                }
            }

            override fun onAdImpression() {
                Timber.w("[$tag] impression ne")
                activityLifecycleCallbacks.currentActivity?.let {
                    val firebaseBundle = bundleOf(
                        firebaseConstants.SCREEN_NAME to it::class.java.simpleName,
                        firebaseConstants.AD_TYPE to AdTypeConstants.NATIVE,
                        firebaseConstants.UNIT_ID to native2FAd.adId,
                        EventKeyConstants.EVENT_NAME to AdEventConstants.NATIVE_AD_IMPRESSION
                    )
                    trackingManager.logCustomEvent(
                        bundleOf(
                            EventTypeConstants.ADJUST to adjustTokenConstants.NATIVE_AD_IMPRESSION,
                            EventTypeConstants.FIREBASE to firebaseBundle,
                            EventTypeConstants.FACEBOOK to AdEventConstants.NATIVE_AD_IMPRESSION
                        )
                    )
                }
            }
        }

        val adLoader = AdLoader.Builder(context, native2FAd.adId)
            .forNativeAd { ad ->

                if (native2FAd.autoReload) {
                    remainingRetry = INIT_RETRY_COUNT
                    nativeAdsMap[tag]?.ad?.destroy()
                }
                native2FAd.ad = ad
                nativeAdsMap[tag] = native2FAd
                onAdLoaded?.invoke(native2FAd)

                // for debug
                ad.trackAdRevenueOnPaid(trackingManager)
                Timber.d("[$tag] NativeAd loaded")
                updateAdStatus(tag) { current ->
                    current.increment(NativeAdStatusType.LOADED)
                }
            }
            .withAdListener(adListener)
            .withNativeAdOptions(nativeAdOptions)
            .build()

        adLoader.loadAd(defaultAdRequest)
    }

    fun getNative2FAd(tag: String): NativeAd? {
        val found = nativeAdsMap[tag]?.copy()
        found?.let {
            nativeAdsMap[tag]?.ad = null // set null after get
            // Chỉ auto reload nếu flag autoReload true
            retryLoadAd(native2FAd = found)

            // for debug
            updateAdStatus(it.tagName) { current ->
                current.increment(NativeAdStatusType.SHOWED)
            }

            val remain = nativeAdsMap.filterValues { it1 -> it1.ad != null }
            Timber.d("List remain size: ${remain.size}")
            remain.keys.forEach { tag -> Timber.d(tag) }
        }
        return found?.ad
    }

    internal fun getFirst2FAd(): Native2FAd? {
        val entry = Native2FType.entries.firstNotNullOfOrNull { type ->
            nativeAdsMap.entries.firstOrNull { it.value.type == type && it.value.ad != null }
        }

        val result = entry?.value?.copy()

        entry?.let {
            nativeAdsMap[entry.key]?.ad = null // set null after get
            retryLoadAd(native2FAd = entry.value)

            // for debug
            updateAdStatus(entry.key) { current ->
                current.increment(NativeAdStatusType.SHOWED)
            }

            val remain = nativeAdsMap.filterValues { it1 -> it1.ad != null }
            Timber.d("List remain size: ${remain.size}")
            remain.keys.forEach { tag -> Timber.d(tag) }
        }

        return result
    }

    private fun retryLoadAd(native2FAd: Native2FAd) {
        val nextRemaining = remainingRetry--
        val tag = native2FAd.tagName

        if (!native2FAd.autoReload || nextRemaining < 0) {
            Timber.d("[$tag] Retry count is 0 → skip retry")
            return
        }

        Handler(Looper.getMainLooper()).postDelayed({
            Timber.d("[$tag] Retrying load ad after delay (remaining retryCount: $remainingRetry)")
            loadAd(native2FAd = native2FAd)
        }, RETRY_DELAY_MS.inWholeMilliseconds)
    }

    fun retryOnNetworkAvailable() {
        if (!hasNetworkPending) return

        val adsToReload = nativeAdsMap.entries.filter { it.value.autoReload }
        if (adsToReload.isEmpty()) return

        Timber.d("Reloading ${adsToReload.size} native ads after network available")
        adsToReload.forEach { (_, ad) ->
            retryLoadAd(native2FAd = ad.copy(ad = null))
        }
        hasNetworkPending = false
    }

    fun isAdAvailable(tag: String): Boolean {
        return nativeAdsMap[tag]?.ad != null
    }

    fun getAllAdLoadStatus(): Map<String, NativeAdStatus> {
        return loadedNativeAdsTagList.mapValues { (_, status) -> status.copy() }
    }

    private fun updateAdStatus(
        tag: String,
        updater: (NativeAdStatus) -> NativeAdStatus
    ) {
        val current = loadedNativeAdsTagList[tag] ?: NativeAdStatus()
        loadedNativeAdsTagList[tag] = updater(current)
    }
}
