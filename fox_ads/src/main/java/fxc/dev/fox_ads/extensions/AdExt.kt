package fxc.dev.fox_ads.extensions

import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.AdapterResponseInfo
import com.google.android.gms.ads.OnPaidEventListener
import com.google.android.gms.ads.ResponseInfo
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.rewarded.RewardedAd
import fxc.dev.ads_debug_kit.AdDebugUnit
import fxc.dev.fox_tracking.ITrackingManager
import fxc.dev.fox_tracking.entity.AdRevenueTracking
import timber.log.Timber
import fxc.dev.ads_debug_kit.AdsDebugLogFormat as AdsLog
import fxc.dev.ads_debug_kit.AdsDebugLogFormat.Tag as AdDebugTags

// DO NOT MODIFY ads_debug Timber format unless maintaining AndroidAdsDebugKit parser.
private fun trackAdRevenueOnPaid(
    setOnPaidEventListener: (OnPaidEventListener?) -> Unit,
    responseInfo: ResponseInfo?,
    trackingManager: ITrackingManager,
    debugUnit: AdDebugUnit? = null,
    debugPlacement: String? = null,
    debugAdUnitId: String? = null
) {
    setOnPaidEventListener.invoke { adValue ->
        val loadedAdapterResponseInfo: AdapterResponseInfo? =
            responseInfo?.loadedAdapterResponseInfo
        loadedAdapterResponseInfo?.let {
            val adRevenueTracking = AdRevenueTracking(
                adValue.valueMicros / 1000000.0, adValue.currencyCode, it.adSourceName
            )
            trackingManager.logAdRevenueEvent(adRevenueTracking)
        }
        if (debugUnit != null && debugPlacement != null) {
            Timber.tag(AdDebugTags.REVENUE)
                .d("${AdsLog.MARKER} event=${AdsLog.Event.PAID} unit=${debugUnit.name} placement=$debugPlacement adUnit=$debugAdUnitId network=${loadedAdapterResponseInfo?.adSourceName} lineItem=${loadedAdapterResponseInfo?.adSourceId} valueMicros=${adValue.valueMicros} currency=${adValue.currencyCode} precision=${adValue.precisionType}")
        }
    }
}

fun AdView.trackAdRevenueOnPaid(trackingManager: ITrackingManager, debugPlacement: String? = null) {
    trackAdRevenueOnPaid(
        this::setOnPaidEventListener,
        responseInfo,
        trackingManager,
        AdDebugUnit.BANNER,
        debugPlacement,
        adUnitId
    )
}

fun NativeAd.trackAdRevenueOnPaid(
    trackingManager: ITrackingManager, debugPlacement: String? = null, debugAdUnitId: String? = null
) {
    trackAdRevenueOnPaid(
        this::setOnPaidEventListener,
        responseInfo,
        trackingManager,
        AdDebugUnit.NATIVE,
        debugPlacement,
        debugAdUnitId
    )
}

fun InterstitialAd.trackAdRevenueOnPaid(
    trackingManager: ITrackingManager, debugPlacement: String? = null
) {
    trackAdRevenueOnPaid(
        this::setOnPaidEventListener,
        responseInfo,
        trackingManager,
        AdDebugUnit.INTERSTITIAL,
        debugPlacement,
        adUnitId
    )
}

fun RewardedAd.trackAdRevenueOnPaid(
    trackingManager: ITrackingManager, debugPlacement: String? = null
) {
    trackAdRevenueOnPaid(
        this::setOnPaidEventListener,
        responseInfo,
        trackingManager,
        AdDebugUnit.REWARDED,
        debugPlacement,
        adUnitId
    )
}

fun AppOpenAd.trackAdRevenueOnPaid(
    trackingManager: ITrackingManager, debugPlacement: String? = null
) {
    trackAdRevenueOnPaid(
        this::setOnPaidEventListener,
        responseInfo,
        trackingManager,
        AdDebugUnit.APP_OPEN,
        debugPlacement,
        adUnitId
    )
}
