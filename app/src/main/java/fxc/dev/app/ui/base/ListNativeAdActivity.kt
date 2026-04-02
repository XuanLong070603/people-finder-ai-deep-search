package fxc.dev.app.ui.base

import androidx.viewbinding.ViewBinding
import fxc.dev.app.utils.helper.ListNativeAdLoaderHelper
import fxc.dev.common.Fox
import fxc.dev.common.premium
import fxc.dev.fox_ads.ads
import kotlinx.coroutines.flow.combine

abstract class ListNativeAdActivity<B : ViewBinding, T : BaseViewModel> : BaseActivity<B, T>() {

    private var numberOfAdsToLoad: Int = 0
    private val adLoader: ListNativeAdLoaderHelper by lazy {
        ListNativeAdLoaderHelper(activity = this)
    }

    protected val nativeAdsFlow by lazy {
        adLoader.nativeAdsFlow.combine(Fox.premium.getSubscribedStateFlow()) { ads, isSubscribed ->
            if (isSubscribed && viewModel.isSubscribedAds) emptyList() else ads
        }
    }

    var hasInitLoad = false

    fun initAds(numberOfAdsToLoad: Int) {
        this.numberOfAdsToLoad = numberOfAdsToLoad
        if (!hasInitLoad && numberOfAdsToLoad > 0) {
            adLoader.loadMultiNativeAds(numberOfAdsToLoad)
            hasInitLoad = true
        }
    }

    // Tính số ads cần phải load dựa vào số lượng item
    fun getAdsLoad(
        itemCount: Int,
        startAdIndex: Int = 2,
        offset: Int = 2,
        maxAdToShow: Int = 5
    ): Int {
        if (itemCount <= 0) return 0
        if (offset <= 0) return 0
        if (maxAdToShow < 0) return 0

        var adsCount = 0

        var index = if (itemCount < startAdIndex) itemCount else startAdIndex
        var currentSize = itemCount

        while (index <= currentSize) {
            adsCount++

            currentSize++
            index += offset + 1

            if (maxAdToShow > 0 && adsCount >= maxAdToShow) break
        }

        return adsCount
    }

    override fun onResume() {
        super.onResume()
        //Khi có 1 fullscreen ad show, activity sẽ thực hiện thêm 1 lần onPause - onResume,
        //cần check và set cái này để ngăn spam
        if (Fox.ads.consumeFullScreenJustShown()) return

        if (hasInitLoad) {
            adLoader.loadMultiNativeAds(numberOfAdsToLoad)
        }
    }

    override fun onDestroy() {
        adLoader.destroyAds()
        super.onDestroy()
    }
}
