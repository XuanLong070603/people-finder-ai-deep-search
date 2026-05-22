package fxc.dev.fox_ads

class BackgroundOpenNativeAdCallbacks internal constructor(
    private val adsManager: AdsManager
) {
    fun onAdShown() {
        adsManager.updateIsShowingFullScreenAd(true)
    }

    fun onAdFlowCompleted() {
        adsManager.updateIsShowingFullScreenAd(false)
        adsManager.updateLastTimeShowInterstitialAd(System.currentTimeMillis())
    }

    fun onAdFlowCancelled() {
        adsManager.updateIsShowingFullScreenAd(false)
    }
}
