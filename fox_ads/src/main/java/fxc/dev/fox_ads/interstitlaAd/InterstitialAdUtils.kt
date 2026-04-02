package fxc.dev.fox_ads.interstitlaAd

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import androidx.core.os.bundleOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import fxc.dev.common.premium.IPremiumManager
import fxc.dev.fox_ads.AdsManager
import fxc.dev.fox_ads.PrepareLoadingAdsDialog
import fxc.dev.fox_ads.base.BaseAdUtils
import fxc.dev.fox_ads.extensions.hideStatusBar
import fxc.dev.fox_ads.extensions.restoreStatusBar
import fxc.dev.fox_ads.extensions.trackAdRevenueOnPaid
import fxc.dev.fox_ads.ump.GoogleMobileAdsConsentManager
import fxc.dev.fox_tracking.AdEventConstants
import fxc.dev.fox_tracking.AdTypeConstants
import fxc.dev.fox_tracking.EventKeyConstants
import fxc.dev.fox_tracking.EventTypeConstants
import fxc.dev.fox_tracking.ITrackingManager
import timber.log.Timber

class InterstitialAdUtils internal constructor(
    private val interstitialAdId: String,
    private val context: Context,
    private val adsManager: AdsManager,
    private val premiumManager: IPremiumManager,
    private val trackingManager: ITrackingManager,
    private val googleMobileAdsConsentManager: GoogleMobileAdsConsentManager,
    private val type: InterstitialType,
    private val autoReload: Boolean = false,
    private val tag: String = ""
) : BaseAdUtils(premiumManager, trackingManager) {
    private var mInterstitialAd: InterstitialAd? = null
    private var mAdIsLoading: Boolean = false
    private var isStartShowingAd = false
    private var isPendingShowAd = false
    private var isLoadFailed: Boolean = false
    private var prepareLoadingAdsDialog: PrepareLoadingAdsDialog? = null
    private var autoRetryCount = MAX_AUTO_RETRY_COUNT
    private var hasNetworkPending = false
    private var logCount = Triple(0, 0, 0) // loaded, showed, failed

    fun loadAd() {
        when {
            isAdAvailable() -> {
                logTag("Interstitial ad is available.")
                return
            }

            mAdIsLoading -> {
                logTag("Interstitial ad is loading.")
                return
            }

            !appAllowShowAd -> {
                logTag("App not allow to show ad.")
                return
            }

            !googleMobileAdsConsentManager.canRequestAds -> {
                logTag("Mobile Ads consent manager cannot request ads.")
                return
            }
        }

        isLoadFailed = false

        mAdIsLoading = true

        inc(InterstitialLogType.LOADED)

        InterstitialAd.load(
            context,
            interstitialAdId,
            defaultAdRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdFailedToLoad(adError: LoadAdError) {
                    Timber.e("Ad failed to load, domain: ${adError.domain}, code: ${adError.code}, message: ${adError.message}.")
                    inc(InterstitialLogType.FAILED)

                    mInterstitialAd = null
                    mAdIsLoading = false
                    isLoadFailed = true

                    when (adError.code) {
                        AdRequest.ERROR_CODE_NETWORK_ERROR, AdRequest.ERROR_CODE_INTERNAL_ERROR -> {
                            hasNetworkPending = true
                            logTag("Network error → wait for network")
                        }

                        AdRequest.ERROR_CODE_NO_FILL -> {
                            autoRetryCount = 0
                        }
                    }

                    if (autoReload && autoRetryCount > 0 && !hasNetworkPending) {
                        Handler(Looper.getMainLooper()).postDelayed({
                            loadAd()
                            autoRetryCount--
                        }, 3000)
                    }
                }

                override fun onAdLoaded(interstitialAd: InterstitialAd) {
                    logTag("Ad was loaded.")
                    mInterstitialAd = interstitialAd
                    mInterstitialAd?.setImmersiveMode(true)
                    mInterstitialAd?.trackAdRevenueOnPaid(trackingManager)
                    mAdIsLoading = false
                }
            },
        )
    }

    fun retryOnNetworkAvailable() {
        if (!hasNetworkPending) {
            logTag("No pending interstitial for network retry")
            return
        }

        logTag("Network available → retry interstitial load")

        if (autoReload && autoRetryCount > 0) {
            loadAd()
        }

        hasNetworkPending = false
    }

    fun isAdAvailable(): Boolean = mInterstitialAd != null

    fun isLoadFail(): Boolean = isLoadFailed

    fun isPending(): Boolean = isPendingShowAd

    fun showAd(
        activity: AppCompatActivity,
        onAdsShowed: () -> Unit,
        onAdsClosed: (Boolean) -> Unit,
    ) {
        /**
         * Trong 1 vài trường hợp, hàm showInterstitial được gọi liên tục khi chưa trả về callback
         * (vd: nhấp liên tục vào button để show ad)
         * trên các device yếu thì ad sẽ bị show chậm hơn dẫn đến callback trong fullScreenContentCallback chưa được gọi
         * sử dụng biến isStartShowingAd để tránh trường hợp này, khi hàm showInterstitial được gọi nếu vẫn đang thục hiện việc show ad thì bỏ qua, ko trả về callback
         */
        if (isStartShowingAd) return

        if (isPendingShowAd) {
            logTag("Skip show ad with pending show ad.")
            onAdsClosed(false)
            return
        }

        if (!appAllowShowAd) {
            logTag("App not allow to show ad.")
            onAdsClosed(false)
            return
        }

        if (mInterstitialAd != null) {
            /**
             * Kiểm tra xem có được phép show interstitial ad giữa các lần với nhau hay không
             * Mặc định sẽ là 30 giây sau khi show interstitial ad thì sẽ được show interstitial ad tiếp theo
             */
            if (System.currentTimeMillis() - adsManager.getLastTimeShowInterstitialAd() < adsManager.getTimeIntervalShowInterstitialAd().inWholeMilliseconds) {
                logTag("Skip show ad with time interval show interstitial ad.")
                onAdsClosed(false)
                return
            }

            mInterstitialAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    logTag("Ad dismissed full screen content.")
                    mInterstitialAd = null
                    isStartShowingAd = false
                    adsManager.updateIsShowingFullScreenAd(false)
                    adsManager.updateLastTimeShowInterstitialAd(System.currentTimeMillis())
                    if (type != InterstitialType.OPEN) {
                        loadAd()
                    } else {
                        if (autoReload) {
                            autoRetryCount = MAX_AUTO_RETRY_COUNT
                            loadAd()
                        }
                    }
                    onAdsClosed(true)
                    activity.restoreStatusBar()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Timber.e("Ad failed to show full screen content: ${adError.message}")
                    mInterstitialAd = null
                    isStartShowingAd = false
                    adsManager.updateIsShowingFullScreenAd(false)
                    onAdsClosed(false)
                    if (type != InterstitialType.OPEN) {
                        loadAd()
                    } else {
                        if (autoReload) {
                            autoRetryCount = MAX_AUTO_RETRY_COUNT
                            loadAd()
                        }
                    }
                    activity.restoreStatusBar()
                }

                override fun onAdShowedFullScreenContent() {
                    logTag("Ad showed fullscreen content.")
                    inc(InterstitialLogType.SHOWED)

                    isStartShowingAd = false
                    onAdsShowed()
                    activity.hideStatusBar()
                }

                override fun onAdClicked() {
                    super.onAdClicked()
                    val firebaseBundle = bundleOf(
                        firebaseConstants.SCREEN_NAME to activity::class.java.simpleName,
                        firebaseConstants.AD_TYPE to AdTypeConstants.INTERSTITIAL,
                        firebaseConstants.UNIT_ID to mInterstitialAd?.adUnitId,
                        EventKeyConstants.EVENT_NAME to AdEventConstants.INTER_AD_CLICK
                    )
                    trackingManager.logCustomEvent(
                        bundleOf(
                            EventTypeConstants.ADJUST to adjustTokenConstants.INTER_AD_CLICK,
                            EventTypeConstants.FIREBASE to firebaseBundle,
                            EventTypeConstants.FACEBOOK to AdEventConstants.INTER_AD_CLICK
                        )
                    )
                }

                override fun onAdImpression() {
                    super.onAdImpression()
                    val firebaseBundle = bundleOf(
                        firebaseConstants.SCREEN_NAME to activity::class.java.simpleName,
                        firebaseConstants.AD_TYPE to AdTypeConstants.INTERSTITIAL,
                        firebaseConstants.UNIT_ID to mInterstitialAd?.adUnitId,
                        EventKeyConstants.EVENT_NAME to AdEventConstants.INTER_AD_IMPRESSION
                    )
                    trackingManager.logCustomEvent(
                        bundleOf(
                            EventTypeConstants.ADJUST to adjustTokenConstants.INTER_AD_IMPRESSION,
                            EventTypeConstants.FIREBASE to firebaseBundle,
                            EventTypeConstants.FACEBOOK to AdEventConstants.INTER_AD_IMPRESSION
                        )
                    )
                }
            }

            val delayTime = if (type == InterstitialType.BACKGROUND) 500L else 0L
            Handler(Looper.getMainLooper()).postDelayed({
                if (ProcessLifecycleOwner
                        .get()
                        .lifecycle.currentState
                        .isAtLeast(Lifecycle.State.RESUMED)
                ) {
                    adsManager.updateIsShowingFullScreenAd(true)

                    try {
                        if (prepareLoadingAdsDialog != null && prepareLoadingAdsDialog!!.isShowing) prepareLoadingAdsDialog!!.dismiss()
                        prepareLoadingAdsDialog = PrepareLoadingAdsDialog(activity)
                        prepareLoadingAdsDialog?.show()
                    } catch (e: Exception) {
                        prepareLoadingAdsDialog = null
                        e.printStackTrace()
                    }

                    Handler(Looper.getMainLooper()).postDelayed({
                        if (activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                            Handler(Looper.getMainLooper()).postDelayed(
                                {
                                    if (prepareLoadingAdsDialog != null && prepareLoadingAdsDialog!!.isShowing && !activity.isDestroyed) prepareLoadingAdsDialog!!.dismiss()
                                },
                                1000,
                            )
                            isStartShowingAd = true
                            if (mInterstitialAd != null) {
                                mInterstitialAd!!.show(activity)
                            } else {
                                adsManager.updateIsShowingFullScreenAd(false)
                                onAdsClosed(false)
                            }
                        } else {
                            if (prepareLoadingAdsDialog != null && prepareLoadingAdsDialog!!.isShowing && !activity.isDestroyed) prepareLoadingAdsDialog!!.dismiss()
                            adsManager.updateIsShowingFullScreenAd(false)
                            onAdsClosed(false)
                        }
                    }, 500)
                } else {
                    onAdsClosed(false)
                }
            }, delayTime)
        } else {
            logTag("The interstitial ad wasn't ready yet.")
            loadAd()
            onAdsClosed(false)
        }
    }

    fun setPendingShowAd(isPending: Boolean) {
        isPendingShowAd = isPending
    }

    fun logTag(string: String) {
        if (tag.isNotBlank()) {
            Timber.d("$tag: $string")
        }
    }

    fun inc(type: InterstitialLogType) {
        logCount = when (type) {
            InterstitialLogType.LOADED -> logCount.copy(first = logCount.first + 1)
            InterstitialLogType.SHOWED -> logCount.copy(second = logCount.second + 1)
            InterstitialLogType.FAILED -> logCount.copy(third = logCount.third + 1)
        }
    }

    fun getLogCount(): Triple<Int, Int, Int> = logCount

    fun getTag(): String = tag

    companion object {
        const val MAX_AUTO_RETRY_COUNT = 10
    }
}
