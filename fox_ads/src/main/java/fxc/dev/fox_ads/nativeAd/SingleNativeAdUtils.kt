package fxc.dev.fox_ads.nativeAd

import android.app.Activity
import androidx.annotation.StringRes
import androidx.core.os.bundleOf
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.VideoOptions
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import fxc.dev.ads_debug_kit.AdsDebugLogFormat as AdsLog
import fxc.dev.common.premium.IPremiumManager
import fxc.dev.ads_debug_kit.AdsDebugLogFormat.Tag as AdDebugTags
import fxc.dev.fox_ads.AdsDebugBridge
import fxc.dev.fox_ads.base.BaseAdUtils
import fxc.dev.fox_ads.extensions.trackAdRevenueOnPaid
import fxc.dev.fox_ads.ump.GoogleMobileAdsConsentManager
import fxc.dev.fox_tracking.AdEventConstants
import fxc.dev.fox_tracking.AdTypeConstants
import fxc.dev.fox_tracking.EventKeyConstants
import fxc.dev.fox_tracking.EventTypeConstants
import fxc.dev.fox_tracking.ITrackingManager
import timber.log.Timber

class SingleNativeAdUtils internal constructor(
    private val premiumManager: IPremiumManager,
    private val trackingManager: ITrackingManager,
    private val googleMobileAdsConsentManager: GoogleMobileAdsConsentManager,
) : BaseAdUtils(premiumManager, trackingManager) {
    // DO NOT MODIFY ads_debug Timber format unless maintaining AndroidAdsDebugKit parser.
    fun loadAd(
        activity: Activity,
        @StringRes adId: Int,
        numberOfAdsToLoad: Int = 1,
        onLoadFailed: () -> Unit,
        onAdLoaded: (NativeAd) -> Unit,
    ) {
        val placement = AdsDebugBridge.placementName(activity, adId)
        val requestAdUnitId = AdsDebugBridge.resolveAdUnitId(placement, activity.resources.getString(adId))
        if (!appAllowShowAd) {
            Timber.tag(AdDebugTags.NATIVE).d("${AdsLog.MARKER} event=${AdsLog.Event.LOAD_FAIL} unit=${AdsLog.Unit.NATIVE} placement=$placement adUnit=$requestAdUnitId reason=app_not_allow adId=$adId")
            return
        }

        if (!googleMobileAdsConsentManager.canRequestAds) {
            Timber.tag(AdDebugTags.NATIVE).d("${AdsLog.MARKER} event=${AdsLog.Event.LOAD_FAIL} unit=${AdsLog.Unit.NATIVE} placement=$placement adUnit=$requestAdUnitId reason=consent_not_ready adId=$adId")
            onLoadFailed()
            return
        }

        val videoOptions = VideoOptions
            .Builder()
            .setStartMuted(true)
            .build()

        val nativeAdOptions = NativeAdOptions
            .Builder()
            .setVideoOptions(videoOptions)
            .build()

        val adListener = object : AdListener() {
            override fun onAdFailedToLoad(adError: LoadAdError) {
                super.onAdFailedToLoad(adError)
                Timber.tag(AdDebugTags.NATIVE).e(
                    "${AdsLog.MARKER} event=${AdsLog.Event.LOAD_FAIL} unit=${AdsLog.Unit.NATIVE} placement=$placement adUnit=$requestAdUnitId adId=$adId code=${adError.code} message=${adError.message}"
                )
                onLoadFailed()
            }

            override fun onAdClicked() {
                super.onAdClicked()
                Timber.tag(AdDebugTags.NATIVE).d("${AdsLog.MARKER} event=${AdsLog.Event.CLICK} unit=${AdsLog.Unit.NATIVE} placement=$placement adUnit=$requestAdUnitId")
                val firebaseBundle = bundleOf(
                    firebaseConstants.SCREEN_NAME to activity::class.java.simpleName,
                    firebaseConstants.AD_TYPE to AdTypeConstants.NATIVE,
                    firebaseConstants.UNIT_ID to adId,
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

            override fun onAdImpression() {
                super.onAdImpression()
                Timber.tag(AdDebugTags.NATIVE).d("${AdsLog.MARKER} event=${AdsLog.Event.IMPRESSION} unit=${AdsLog.Unit.NATIVE} placement=$placement adUnit=$requestAdUnitId")
                val firebaseBundle = bundleOf(
                    firebaseConstants.SCREEN_NAME to activity::class.java.simpleName,
                    firebaseConstants.AD_TYPE to AdTypeConstants.NATIVE,
                    firebaseConstants.UNIT_ID to adId,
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

        val adLoader = AdLoader
            .Builder(activity, requestAdUnitId)
            .withAdListener(adListener)
            .withNativeAdOptions(nativeAdOptions)
            .forNativeAd { ad ->
                Timber.tag(AdDebugTags.NATIVE).d("${AdsLog.MARKER} event=${AdsLog.Event.LOAD_SUCCESS} unit=${AdsLog.Unit.NATIVE} placement=$placement adUnit=$requestAdUnitId adId=$adId requestedCount=$numberOfAdsToLoad activity=${activity::class.java.simpleName} network=${ad.responseInfo?.loadedAdapterResponseInfo?.adSourceName}")
                NativeAdDebugMetadataStore.record(ad, placement, requestAdUnitId)
                ad.trackAdRevenueOnPaid(trackingManager, debugPlacement = placement, debugAdUnitId = requestAdUnitId)
                if (activity.isDestroyed || activity.isFinishing || activity.isChangingConfigurations) {
                    Timber.tag(AdDebugTags.NATIVE).d("event=list_loaded_destroyed adId=$adId activity=${activity::class.java.simpleName}")
                    ad.destroy()
                    return@forNativeAd
                }
                onAdLoaded(ad)
            }
            .build()
        Timber.tag(AdDebugTags.NATIVE).d("${AdsLog.MARKER} event=${AdsLog.Event.LOAD_START} unit=${AdsLog.Unit.NATIVE} placement=$placement adUnit=$requestAdUnitId adId=$adId requestedCount=$numberOfAdsToLoad")
        if (numberOfAdsToLoad > 1) {
            repeat(numberOfAdsToLoad) {
                adLoader.loadAd(defaultAdRequest)
            }
        } else {
            adLoader.loadAd(defaultAdRequest)
        }
    }
}
