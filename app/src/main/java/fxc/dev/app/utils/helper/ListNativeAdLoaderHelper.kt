package fxc.dev.app.utils.helper

import android.app.Activity
import androidx.annotation.StringRes
import com.google.android.gms.ads.nativead.NativeAd
import fxc.dev.app.R
import fxc.dev.common.Fox
import fxc.dev.common.premium
import fxc.dev.fox_ads.ads
import kotlinx.coroutines.flow.MutableStateFlow
import timber.log.Timber
import kotlin.collections.toList

class ListNativeAdLoaderHelper(
    private val activity: Activity?,
    @param:StringRes private val adId: Int = R.string.ads_native_no_media_view_id,
    private val cooldownTimeMillis: Long = 5000L,
) {
    private var lastTimeLoadNative = 0L
    private val nativeAds = mutableListOf<NativeAd>()
    val nativeAdsFlow = MutableStateFlow<List<NativeAd>>(emptyList())

    fun loadMultiNativeAds(numberOfAdsToLoad: Int) {
        if (!shouldLoadAd() || activity == null) return

        Timber.d("loadMultiNativeAds")
        lastTimeLoadNative = System.currentTimeMillis()
        nativeAds.clear()
        Fox.ads.singleNativeAdUtils.loadAd(
            activity = activity,
            adId = adId,
            numberOfAdsToLoad = numberOfAdsToLoad,
            onLoadFailed = {},
            onAdLoaded = { nativeAd ->
                nativeAds.add(nativeAd)
                nativeAdsFlow.tryEmit(nativeAds.toList())
            },
        )
    }

    private fun shouldLoadAd(): Boolean {
        return System.currentTimeMillis() - lastTimeLoadNative >= cooldownTimeMillis && !Fox.premium.isSubscribed()
    }

    fun destroyAds() {
        nativeAds.clear()
    }
}
