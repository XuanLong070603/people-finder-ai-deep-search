package fxc.dev.fox_ads.nativeAd

import android.content.Context
import androidx.annotation.StringRes
import androidx.core.os.bundleOf
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.VideoOptions
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import fxc.dev.common.Fox
import fxc.dev.common.premium.IPremiumManager
import fxc.dev.fox_ads.base.BaseAdUtils
import fxc.dev.fox_ads.extensions.trackAdRevenueOnPaid
import fxc.dev.fox_ads.ump.GoogleMobileAdsConsentManager
import fxc.dev.fox_tracking.AdEventConstants
import fxc.dev.fox_tracking.AdTypeConstants
import fxc.dev.fox_tracking.EventKeyConstants
import fxc.dev.fox_tracking.EventTypeConstants
import fxc.dev.fox_tracking.ITrackingManager
import fxc.dev.fox_tracking.tracking
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import timber.log.Timber

class NativeAdUtils internal constructor(
    private val context: Context,
    private val premiumManager: IPremiumManager,
    private val trackingManager: ITrackingManager,
    private val googleMobileAdsConsentManager: GoogleMobileAdsConsentManager,
) : BaseAdUtils(premiumManager, trackingManager) {
    private val nativeAdWithIdMap = mutableMapOf<Int, NativeAd>()
    private val _nativeAdWithIdFlow = MutableStateFlow<Map<Int, NativeAd>>(emptyMap())
    val nativeAdWithIdFlow = _nativeAdWithIdFlow.asStateFlow()
    private val _nativeAdsFlow = MutableStateFlow<List<NativeAd>>(emptyList())
    val nativeAdsFlow = _nativeAdsFlow
        .combine(premiumManager.getSubscribedStateFlow()) { ads, purchased -> if (purchased) emptyList() else ads }

    internal fun loadAd(
        @StringRes adId: Int,
        isRefreshAd: Boolean,
        onAdLoaded: ((NativeAd) -> Unit)? = null,
        onAdFailed: ((LoadAdError) -> Unit)? = null
    ) {
        if (!appAllowShowAd) {
            Timber.d("App not allow to show ad.")
            return
        }

        if (!googleMobileAdsConsentManager.canRequestAds) {
            Timber.d("Mobile Ads consent manager cannot request ads.")
            return
        }

        if (!isRefreshAd && nativeAdWithIdMap.containsKey(adId)) {
            Timber.d("NativeAd with id $adId already exists.")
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
                onAdFailed?.invoke(adError)
                Timber.e("Ad failed to load, domain: ${adError.domain}, code: ${adError.code}, message: ${adError.message}.")
            }

            override fun onAdClicked() {
                super.onAdClicked()
                val firebaseBundle = bundleOf(
                    firebaseConstants.SCREEN_NAME to Fox.tracking.lastScreenBeforeSubscription,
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
                val firebaseBundle = bundleOf(
                    firebaseConstants.SCREEN_NAME to Fox.tracking.lastScreenBeforeSubscription,
                    firebaseConstants.AD_TYPE to AdTypeConstants.NATIVE,
                    firebaseConstants.UNIT_ID to context.resources.getString(adId),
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

        val resourceAdId = context.resources.getString(adId)
        val adLoader = AdLoader.Builder(context, resourceAdId)
            .withAdListener(adListener)
            .withNativeAdOptions(nativeAdOptions)
            .forNativeAd { ad ->
                Timber.d("Loaded nativeAd $ad with adId $resourceAdId.")
                ad.trackAdRevenueOnPaid(trackingManager)
                // Destroy old native ad if is refresh ad
                if (isRefreshAd) {
                    nativeAdWithIdMap[adId]?.destroy()
                }
                nativeAdWithIdMap[adId] = ad
                _nativeAdWithIdFlow.update { nativeAdWithIdMap.toMap() }
                onAdLoaded?.invoke(ad)
            }
            .build()
        adLoader.loadAd(defaultAdRequest)
    }

    internal fun getAdById(@StringRes adId: Int): NativeAd? {
        return nativeAdWithIdMap[adId]
    }

    internal fun removeAdById(@StringRes adId: Int) {
//        nativeAdWithIdMap.remove(adId)
//        _nativeAdWithIdFlow.tryEmit(nativeAdWithIdMap)
    }

    internal fun getLastAd(): NativeAd? {
        return nativeAdWithIdMap.entries.lastOrNull()?.value
    }
}
