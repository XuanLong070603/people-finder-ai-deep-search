package fxc.dev.fox_ads.bannerAd

import android.app.Activity
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.DisplayMetrics
import android.widget.FrameLayout
import androidx.annotation.RequiresApi
import com.google.ads.mediation.admob.AdMobAdapter
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import fxc.dev.ads_debug_kit.AdsDebugLogFormat as AdsLog
import fxc.dev.common.premium.IPremiumManager
import fxc.dev.ads_debug_kit.AdsDebugLogFormat.Tag as AdDebugTags
import fxc.dev.fox_ads.AdsDebugBridge
import fxc.dev.fox_ads.base.BaseAdUtils
import fxc.dev.fox_ads.extensions.trackAdRevenueOnPaid
import fxc.dev.fox_ads.ump.GoogleMobileAdsConsentManager
import fxc.dev.fox_tracking.AdEventConstants
import fxc.dev.fox_tracking.EventKeyConstants
import fxc.dev.fox_tracking.AdTypeConstants
import fxc.dev.fox_tracking.EventTypeConstants
import fxc.dev.fox_tracking.ITrackingManager
import timber.log.Timber
import java.util.UUID
import androidx.core.os.bundleOf

class BannerAdUtils internal constructor(
    private val bannerAdId: String,
    private val premiumManager: IPremiumManager,
    private val trackingManager: ITrackingManager,
    private val googleMobileAdsConsentManager: GoogleMobileAdsConsentManager
) : BaseAdUtils(premiumManager, trackingManager) {
    // DO NOT MODIFY ads_debug Timber format unless maintaining AndroidAdsDebugKit parser.
    fun loadAdaptiveBanner(
        adViewContainer: FrameLayout,
        activity: Activity,
        adId: String? = null,
        onAdLoaded: (() -> Unit)? = null,
        onAdFailedToLoad: (() -> Unit)? = null
    ) {
        val adView = AdView(activity)
        adView.adUnitId = AdsDebugBridge.resolveAdUnitId(adId ?: bannerAdId, adId ?: bannerAdId)
        adViewContainer.removeAllViews()
        adViewContainer.addView(adView)
        val adSize = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getAdSizeAndroid11(adViewContainer, activity)
        } else {
            getAdSize(adViewContainer, activity)
        }
        adView.setAdSize(adSize)

        val adRequest = AdRequest.Builder().build()
        loadBannerAdView(adView, adRequest, onAdLoaded, onAdFailedToLoad)
    }

    fun loadCollapsibleBanner(
        adViewContainer: FrameLayout,
        adPlacement: BannerPlacement,
        requestId: String?,
        activity: Activity,
        adId: String? = null,
        onAdLoaded: (() -> Unit)? = null,
        onAdFailedToLoad: (() -> Unit)? = null
    ): String {
        val adView = AdView(activity)
        adView.adUnitId = AdsDebugBridge.resolveAdUnitId(adId ?: bannerAdId, adId ?: bannerAdId)
        adViewContainer.removeAllViews()
        adViewContainer.addView(adView)
        val adSize = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getAdSizeAndroid11(adViewContainer, activity)
        } else {
            getAdSize(adViewContainer, activity)
        }
        adView.setAdSize(adSize)

        val nonNullRequestId = requestId ?: UUID.randomUUID().toString()

        val extras = Bundle()
        extras.putString("collapsible", adPlacement.value)
        extras.putString("collapsible_request_id", nonNullRequestId)

        val adRequest = AdRequest
            .Builder()
            .addNetworkExtrasBundle(AdMobAdapter::class.java, extras)
            .build()

        loadBannerAdView(adView, adRequest, onAdLoaded, onAdFailedToLoad)

        return nonNullRequestId
    }

    fun loadBannerWithSize(
        adViewContainer: FrameLayout,
        adSize: AdSize,
        context: Context,
        adId: String? = null,
        onAdLoaded: (() -> Unit)? = null,
        onAdFailedToLoad: (() -> Unit)? = null
    ) {
        val adView = AdView(context)
        adView.adUnitId = AdsDebugBridge.resolveAdUnitId(adId ?: bannerAdId, adId ?: bannerAdId)
        adViewContainer.removeAllViews()
        adViewContainer.addView(adView)
        adView.setAdSize(adSize)

        loadBannerAdView(adView, defaultAdRequest, onAdLoaded, onAdFailedToLoad)
    }

    private fun loadBannerAdView(
        adView: AdView,
        adRequest: AdRequest,
        onAdLoaded: (() -> Unit)? = null,
        onAdFailedToLoad: (() -> Unit)? = null
    ) {
        if (!googleMobileAdsConsentManager.canRequestAds) {
            Timber.tag(AdDebugTags.BANNER).d("${AdsLog.MARKER} event=${AdsLog.Event.LOAD_FAIL} unit=${AdsLog.Unit.BANNER} placement=${adView.adUnitId} adUnit=${adView.adUnitId} reason=consent_not_ready")
            onAdFailedToLoad?.invoke()
            return
        }
        Timber.tag(AdDebugTags.BANNER).d("${AdsLog.MARKER} event=${AdsLog.Event.LOAD_START} unit=${AdsLog.Unit.BANNER} placement=${adView.adUnitId} adUnit=${adView.adUnitId}")
        adView.adListener = object : AdListener() {
            override fun onAdLoaded() {
                super.onAdLoaded()
                Timber.tag(AdDebugTags.BANNER).d("${AdsLog.MARKER} event=${AdsLog.Event.LOAD_SUCCESS} unit=${AdsLog.Unit.BANNER} placement=${adView.adUnitId} adUnit=${adView.adUnitId} network=${adView.responseInfo?.loadedAdapterResponseInfo?.adSourceName}")
                onAdLoaded?.invoke()
                adView.trackAdRevenueOnPaid(trackingManager = trackingManager, debugPlacement = adView.adUnitId)
            }

            override fun onAdFailedToLoad(adError: LoadAdError) {
                super.onAdFailedToLoad(adError)
                Timber.tag(AdDebugTags.BANNER).e(
                    "${AdsLog.MARKER} event=${AdsLog.Event.LOAD_FAIL} unit=${AdsLog.Unit.BANNER} placement=${adView.adUnitId} adUnit=${adView.adUnitId} code=${adError.code} message=${adError.message}"
                )
                onAdFailedToLoad?.invoke()
            }

            override fun onAdClicked() {
                super.onAdClicked()
                Timber.tag(AdDebugTags.BANNER).d("${AdsLog.MARKER} event=${AdsLog.Event.CLICK} unit=${AdsLog.Unit.BANNER} placement=${adView.adUnitId} adUnit=${adView.adUnitId}")
                val firebaseBundle = bundleOf(
                    firebaseConstants.SCREEN_NAME to adView.context::class.java.simpleName,
                    firebaseConstants.AD_TYPE to AdTypeConstants.BANNER,
                    firebaseConstants.UNIT_ID to adView.adUnitId,
                    EventKeyConstants.EVENT_NAME to AdEventConstants.BANNER_AD_CLICK
                )
                trackingManager.logCustomEvent(
                    bundleOf(
                        EventTypeConstants.ADJUST to adjustTokenConstants.BANNER_AD_CLICK,
                        EventTypeConstants.FIREBASE to firebaseBundle
                    )
                )
            }

            override fun onAdImpression() {
                super.onAdImpression()
                Timber.tag(AdDebugTags.BANNER).d("${AdsLog.MARKER} event=${AdsLog.Event.IMPRESSION} unit=${AdsLog.Unit.BANNER} placement=${adView.adUnitId} adUnit=${adView.adUnitId}")
                val firebaseBundle = bundleOf(
                    firebaseConstants.SCREEN_NAME to adView.context::class.java.simpleName,
                    firebaseConstants.AD_TYPE to AdTypeConstants.BANNER,
                    firebaseConstants.UNIT_ID to adView.adUnitId,
                    EventKeyConstants.EVENT_NAME to AdEventConstants.BANNER_AD_IMPRESSION
                )
                trackingManager.logCustomEvent(
                    bundleOf(
                        EventTypeConstants.ADJUST to adjustTokenConstants.BANNER_AD_IMPRESSION,
                        EventTypeConstants.FIREBASE to firebaseBundle
                    )
                )
            }
        }
        adView.loadAd(adRequest)
    }

    /**
     * Get adaptive banner AdSize for Android 11 and above
     */
    @RequiresApi(Build.VERSION_CODES.R)
    private fun getAdSizeAndroid11(adViewContainer: FrameLayout, activity: Activity): AdSize {
        val windowMetrics = activity.windowManager.currentWindowMetrics
        val bounds = windowMetrics.bounds

        var adWidthPixels = adViewContainer.width.toFloat()

        if (adWidthPixels == 0f) {
            adWidthPixels = bounds.width().toFloat()
        }

        val density = activity.resources.displayMetrics.density
        val adWidth = (adWidthPixels / density).toInt()

        return AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, adWidth)
    }

    /**
     * Get adaptive banner AdSize for Android 10 and below
     */
    @Suppress("DEPRECATION")
    private fun getAdSize(adViewContainer: FrameLayout, activity: Activity): AdSize {
        val display = activity.windowManager.defaultDisplay
        val outMetrics = DisplayMetrics()
        display.getMetrics(outMetrics)
        val density = outMetrics.density
        var adWidthPixels = adViewContainer.width.toFloat()

        if (adWidthPixels == 0f) {
            adWidthPixels = outMetrics.widthPixels.toFloat()
        }

        val adWidth = (adWidthPixels / density).toInt()
        return AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, adWidth)
    }
}
