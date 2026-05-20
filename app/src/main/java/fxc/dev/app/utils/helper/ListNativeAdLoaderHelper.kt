package fxc.dev.app.utils.helper

import android.app.Activity
import androidx.annotation.StringRes
import com.google.android.gms.ads.nativead.NativeAd
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.common.Fox
import fxc.dev.common.premium
import fxc.dev.ads_debug_kit.AdsDebugLogFormat.Tag as AdDebugTags
import fxc.dev.fox_ads.ads
import kotlinx.coroutines.flow.MutableStateFlow
import timber.log.Timber
import kotlin.collections.toList

class ListNativeAdLoaderHelper(
    private val activity: Activity?,
    @param:StringRes private val adId: Int = NativeAdIdUtils.noMediaId,
    @param:StringRes private val backupAdId: Int = NativeAdIdUtils.noMediaAdmobOnlyId,
    private val cooldownTimeMillis: Long = 5000L,
) {
    private var lastTimeLoadNative = 0L
    private val nativeAds = mutableListOf<NativeAd>()
    val nativeAdsFlow = MutableStateFlow<List<NativeAd>>(emptyList())

    fun loadMultiNativeAds(numberOfAdsToLoad: Int) {
        if (!shouldLoadAd() || activity == null) return

        Timber.tag(AdDebugTags.NATIVE).d("event=list_request_start adId=$adId backupAdId=$backupAdId requestedCount=$numberOfAdsToLoad")
        lastTimeLoadNative = System.currentTimeMillis()
        nativeAds.clear()
        nativeAdsFlow.tryEmit(emptyList())
        loadMultiNativeAdsInternal(
            numberOfAdsToLoad = numberOfAdsToLoad,
            requestAdId = adId,
            canLoadAdmobOnly = true
        )
    }

    private fun loadMultiNativeAdsInternal(
        numberOfAdsToLoad: Int,
        @StringRes requestAdId: Int,
        canLoadAdmobOnly: Boolean
    ) {
        var completedCount = 0
        Fox.ads.loadListNativeAds(
            activity = activity ?: return,
            adId = requestAdId,
            numberOfAdsToLoad = numberOfAdsToLoad,
            onLoadFailed = {
                completedCount++
                Timber.tag(AdDebugTags.NATIVE).d("event=list_request_item_failed requestAdId=$requestAdId completed=$completedCount loaded=${nativeAds.size} requested=$numberOfAdsToLoad")
                if (completedCount >= numberOfAdsToLoad && nativeAds.isEmpty()) {
                    if (canLoadAdmobOnly && requestAdId != backupAdId) {
                        Timber.tag(AdDebugTags.NATIVE).d("event=list_retry_admob_only requestAdId=$backupAdId previousAdId=$requestAdId requestedCount=$numberOfAdsToLoad")
                        loadMultiNativeAdsInternal(
                            numberOfAdsToLoad = numberOfAdsToLoad,
                            requestAdId = backupAdId,
                            canLoadAdmobOnly = false
                        )
                    } else {
                        nativeAds.clear()
                        nativeAdsFlow.tryEmit(emptyList())
                        Timber.tag(AdDebugTags.NATIVE).d("event=list_emit_empty requestAdId=$requestAdId reason=primary_and_backup_failed")
                    }
                }
            },
            onAdLoaded = { nativeAd ->
                completedCount++
                nativeAds.add(nativeAd)
                nativeAdsFlow.tryEmit(nativeAds.toList())
                Timber.tag(AdDebugTags.NATIVE).d("event=list_emit_ads requestAdId=$requestAdId loaded=${nativeAds.size} completed=$completedCount requested=$numberOfAdsToLoad")
            },
        )
    }

    private fun shouldLoadAd(): Boolean {
        return System.currentTimeMillis() - lastTimeLoadNative >= cooldownTimeMillis && !Fox.premium.isSubscribed()
    }

    fun destroyAds() {
        nativeAds.clear()
        nativeAdsFlow.tryEmit(emptyList())
    }
}
