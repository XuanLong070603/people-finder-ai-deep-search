package fxc.dev.app.ui.base

import androidx.viewbinding.ViewBinding
import fxc.dev.app.utils.helper.ListNativeAdLoaderHelper
import fxc.dev.common.Fox
import fxc.dev.common.premium
import fxc.dev.fox_ads.ads
import kotlinx.coroutines.flow.combine

abstract class ListNativeAdFragment<B : ViewBinding, T : BaseViewModel> : BaseFragment<B, T>() {

    private val adLoader by lazy {
        ListNativeAdLoaderHelper(
            activity = activity,
        )
    }

    protected val nativeAdsFlow by lazy {
        adLoader.nativeAdsFlow.combine(Fox.premium.getSubscribedStateFlow()) { ads, isSubscribed ->
            if (isSubscribed && viewModel.isSubscribedAds) emptyList() else ads
        }
    }

    var numberOfAdsToLoad: Int = 0

    var hasInitLoad = false

    // Fragment sẽ chạy onViewCreated khi viewpager chứa nó có set offscreenPageLimit cho dù fragment
    // chưa được show, biến này để tránh spam onResume 1 lần nữa khi fragment được show.
    var hasFirstResume = false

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

        // mirror sufferList
        var index = if (itemCount < startAdIndex) itemCount else startAdIndex
        var currentSize = itemCount

        while (index <= currentSize) {
            adsCount++

            currentSize++          // vì add ad → list dài ra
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

        if (!hasFirstResume) {
            hasFirstResume = true
            return
        }

        if (hasInitLoad) {
            adLoader.loadMultiNativeAds(numberOfAdsToLoad)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        adLoader.destroyAds()
    }
}
