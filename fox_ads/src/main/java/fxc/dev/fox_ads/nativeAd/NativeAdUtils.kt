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
import fxc.dev.ads_debug_kit.AdIdRequestRole
import fxc.dev.ads_debug_kit.AdsDebugLogFormat as AdsLog
import fxc.dev.common.Fox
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
    // DO NOT MODIFY ads_debug Timber format unless maintaining AndroidAdsDebugKit parser.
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
        onAdFailed: (() -> Unit)? = null,
        @StringRes admobOnlyAdId: Int? = null
    ) {
        loadAdInternal(
            cacheAdId = adId,
            requestAdId = adId,
            isRefreshAd = isRefreshAd,
            onAdLoaded = onAdLoaded,
            onAdFailed = onAdFailed,
            admobOnlyAdId = admobOnlyAdId,
            canLoadAdmobOnly = true
        )
    }

    private fun loadAdInternal(
        @StringRes cacheAdId: Int,
        @StringRes requestAdId: Int,
        isRefreshAd: Boolean,
        onAdLoaded: ((NativeAd) -> Unit)?,
        onAdFailed: (() -> Unit)?,
        @StringRes admobOnlyAdId: Int?,
        canLoadAdmobOnly: Boolean
    ) {
        val cachePlacement = AdsDebugBridge.placementName(context, cacheAdId)
        val requestPlacement = AdsDebugBridge.placementName(context, requestAdId)
        val primaryResourceAdId = context.resources.getString(requestAdId)
        val admobOnlyResourceAdId = admobOnlyAdId?.let { context.resources.getString(it) }
        val resourceAdId = AdsDebugBridge.resolveAdUnitId(
            placement = requestPlacement,
            primaryAdUnitId = primaryResourceAdId,
            admobOnlyAdUnitId = admobOnlyResourceAdId,
            role = if (canLoadAdmobOnly) AdIdRequestRole.PRIMARY else AdIdRequestRole.ADMOB_ONLY
        )
        if (!appAllowShowAd) {
            Timber.tag(AdDebugTags.NATIVE).d("${AdsLog.MARKER} event=${AdsLog.Event.LOAD_FAIL} unit=${AdsLog.Unit.NATIVE} placement=$requestPlacement adUnit=$resourceAdId reason=app_not_allow cacheAdId=$cacheAdId requestAdId=$requestAdId")
            onAdFailed?.invoke()
            return
        }

        if (!googleMobileAdsConsentManager.canRequestAds) {
            Timber.tag(AdDebugTags.NATIVE).d("${AdsLog.MARKER} event=${AdsLog.Event.LOAD_FAIL} unit=${AdsLog.Unit.NATIVE} placement=$requestPlacement adUnit=$resourceAdId reason=consent_not_ready cacheAdId=$cacheAdId requestAdId=$requestAdId")
            onAdFailed?.invoke()
            return
        }

        if (!isRefreshAd && nativeAdWithIdMap.containsKey(cacheAdId)) {
            Timber.tag(AdDebugTags.NATIVE).d("event=load_skipped reason=cache_exists cacheAdId=$cacheAdId requestAdId=$requestAdId")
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
                    "${AdsLog.MARKER} event=${AdsLog.Event.LOAD_FAIL} unit=${AdsLog.Unit.NATIVE} placement=$requestPlacement adUnit=$resourceAdId cacheAdId=$cacheAdId requestAdId=$requestAdId isRefresh=$isRefreshAd canLoadAdmobOnly=$canLoadAdmobOnly code=${adError.code} message=${adError.message}"
                )
                if (canLoadAdmobOnly && admobOnlyAdId != null && admobOnlyAdId != requestAdId) {
                    Timber.tag(AdDebugTags.NATIVE).d("${AdsLog.MARKER} event=${AdsLog.Event.FALLBACK} unit=${AdsLog.Unit.NATIVE} placement=$cachePlacement adUnit=$resourceAdId reason=retry_admob_only cacheAdId=$cacheAdId requestAdId=$admobOnlyAdId previousAdId=$requestAdId")
                    loadAdInternal(
                        cacheAdId = cacheAdId,
                        requestAdId = admobOnlyAdId,
                        isRefreshAd = isRefreshAd,
                        onAdLoaded = onAdLoaded,
                        onAdFailed = onAdFailed,
                        admobOnlyAdId = admobOnlyAdId,
                        canLoadAdmobOnly = false
                    )
                } else {
                    onAdFailed?.invoke()
                }
            }

            override fun onAdClicked() {
                super.onAdClicked()
                Timber.tag(AdDebugTags.NATIVE).d("${AdsLog.MARKER} event=${AdsLog.Event.CLICK} unit=${AdsLog.Unit.NATIVE} placement=$requestPlacement adUnit=$resourceAdId")
                val firebaseBundle = bundleOf(
                    firebaseConstants.SCREEN_NAME to Fox.tracking.lastScreenBeforeSubscription,
                    firebaseConstants.AD_TYPE to AdTypeConstants.NATIVE,
                    firebaseConstants.UNIT_ID to requestAdId,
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
                Timber.tag(AdDebugTags.NATIVE).d("${AdsLog.MARKER} event=${AdsLog.Event.IMPRESSION} unit=${AdsLog.Unit.NATIVE} placement=$requestPlacement adUnit=$resourceAdId")
                val firebaseBundle = bundleOf(
                    firebaseConstants.SCREEN_NAME to Fox.tracking.lastScreenBeforeSubscription,
                    firebaseConstants.AD_TYPE to AdTypeConstants.NATIVE,
                    firebaseConstants.UNIT_ID to context.resources.getString(requestAdId),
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
        Timber.tag(AdDebugTags.NATIVE).d("${AdsLog.MARKER} event=${AdsLog.Event.LOAD_START} unit=${AdsLog.Unit.NATIVE} placement=$requestPlacement adUnit=$resourceAdId")
        val adLoader = AdLoader.Builder(context, resourceAdId)
            .withAdListener(adListener)
            .withNativeAdOptions(nativeAdOptions)
            .forNativeAd { ad ->
                Timber.tag(AdDebugTags.NATIVE).d("${AdsLog.MARKER} event=${AdsLog.Event.LOAD_SUCCESS} unit=${AdsLog.Unit.NATIVE} placement=$requestPlacement adUnit=$resourceAdId cacheAdId=$cacheAdId requestAdId=$requestAdId isRefresh=$isRefreshAd network=${ad.responseInfo?.loadedAdapterResponseInfo?.adSourceName}")
                NativeAdDebugMetadataStore.record(ad, requestPlacement, resourceAdId)
                ad.trackAdRevenueOnPaid(trackingManager, debugPlacement = requestPlacement, debugAdUnitId = resourceAdId)
                if (isRefreshAd) {
                    nativeAdWithIdMap.remove(cacheAdId)?.let { cachedAd ->
                        cachedAd.destroy()
                        _nativeAdWithIdFlow.update { nativeAdWithIdMap.toMap() }
                    }
                    Timber.tag(AdDebugTags.NATIVE).d("event=refresh_direct_deliver cacheAdId=$cacheAdId requestAdId=$requestAdId")
                } else {
                    nativeAdWithIdMap[cacheAdId] = ad
                    _nativeAdWithIdFlow.update { nativeAdWithIdMap.toMap() }
                    Timber.tag(AdDebugTags.NATIVE).d("event=cache_store cacheAdId=$cacheAdId requestAdId=$requestAdId cacheSize=${nativeAdWithIdMap.size}")
                }
                onAdLoaded?.invoke(ad)
            }
            .build()
        adLoader.loadAd(defaultAdRequest)
    }

    internal fun consumeAdById(@StringRes adId: Int): NativeAd? {
        val nativeAd = nativeAdWithIdMap.remove(adId)
        if (nativeAd != null) {
            _nativeAdWithIdFlow.update { nativeAdWithIdMap.toMap() }
            Timber.tag(AdDebugTags.NATIVE).d("event=cache_consume_by_id adId=$adId cacheSize=${nativeAdWithIdMap.size}")
        }
        return nativeAd
    }

    internal fun removeAdById(@StringRes adId: Int) {
//        nativeAdWithIdMap.remove(adId)
//        _nativeAdWithIdFlow.tryEmit(nativeAdWithIdMap)
    }

    internal fun consumeLastAd(): NativeAd? {
        val lastEntry = nativeAdWithIdMap.entries.lastOrNull() ?: return null
        nativeAdWithIdMap.remove(lastEntry.key)
        _nativeAdWithIdFlow.update { nativeAdWithIdMap.toMap() }
        Timber.tag(AdDebugTags.NATIVE).d("event=cache_consume_last requestedFallbackKey=${lastEntry.key} cacheSize=${nativeAdWithIdMap.size}")
        return lastEntry.value
    }
}
