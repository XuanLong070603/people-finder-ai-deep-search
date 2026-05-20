package fxc.dev.fox_ads.rewardedAd

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import androidx.core.os.bundleOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardItem
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import fxc.dev.ads_debug_kit.AdIdRequestRole
import fxc.dev.ads_debug_kit.AdsDebugLogFormat as AdsLog
import fxc.dev.common.premium.IPremiumManager
import fxc.dev.ads_debug_kit.AdsDebugLogFormat.Tag as AdDebugTags
import fxc.dev.fox_ads.AdsManager
import fxc.dev.fox_ads.AdsDebugBridge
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

class RewardedAdUtils internal constructor(
    private val rewardedAdId: String,
    private val admobOnlyRewardedAdId: String?,
    private val adsManager: AdsManager,
    private val premiumManager: IPremiumManager,
    private val trackingManager: ITrackingManager,
    private val googleMobileAdsConsentManager: GoogleMobileAdsConsentManager
) : BaseAdUtils(premiumManager, trackingManager) {
    // DO NOT MODIFY ads_debug Timber format unless maintaining AndroidAdsDebugKit parser.
    private var prepareLoadingAdsDialog: PrepareLoadingAdsDialog? = null

    fun showRewardedAd(
        activity: AppCompatActivity,
        onAdShowed: () -> Unit,
        onAdDismissed: () -> Unit,
        onLoadFailed: () -> Unit,
        onRewarded: (RewardItem) -> Unit
    ) {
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

            loadRewardedAd(
                context = activity,
                adId = rewardedAdId,
                role = AdIdRequestRole.PRIMARY,
                onAdLoaded = { rewardedAd, loadedAdId ->
                    Handler(Looper.getMainLooper()).postDelayed({
                        if (activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                            Handler(Looper.getMainLooper()).postDelayed(
                                {
                                    if (prepareLoadingAdsDialog != null && prepareLoadingAdsDialog!!.isShowing && !activity.isDestroyed) prepareLoadingAdsDialog!!.dismiss()
                                },
                                1000
                            )

                            rewardedAd.fullScreenContentCallback =
                                object : FullScreenContentCallback() {
                                    override fun onAdDismissedFullScreenContent() {
                                        Timber.tag(AdDebugTags.REWARDED).d("${AdsLog.MARKER} event=${AdsLog.Event.SHOW_DISMISSED} unit=${AdsLog.Unit.REWARDED} placement=$REWARDED_PRIMARY_PLACEMENT adUnit=$loadedAdId source=primary")
                                        adsManager.updateIsShowingFullScreenAd(false)
                                        activity.restoreStatusBar()
                                        onAdDismissed()
                                    }

                                    override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                                        Timber.tag(AdDebugTags.REWARDED).e("${AdsLog.MARKER} event=${AdsLog.Event.SHOW_FAIL} unit=${AdsLog.Unit.REWARDED} placement=$REWARDED_PRIMARY_PLACEMENT adUnit=$loadedAdId source=primary code=${adError.code} message=${adError.message}")
                                        adsManager.updateIsShowingFullScreenAd(false)
                                        activity.restoreStatusBar()
                                        onLoadFailed()
                                    }

                                    override fun onAdShowedFullScreenContent() {
                                        Timber.tag(AdDebugTags.REWARDED).d("${AdsLog.MARKER} event=${AdsLog.Event.SHOW_SUCCESS} unit=${AdsLog.Unit.REWARDED} placement=$REWARDED_PRIMARY_PLACEMENT adUnit=$loadedAdId source=primary")
                                        activity.hideStatusBar()
                                        onAdShowed()
                                    }

                                    override fun onAdClicked() {
                                        super.onAdClicked()
                                        Timber.tag(AdDebugTags.REWARDED).d("${AdsLog.MARKER} event=${AdsLog.Event.CLICK} unit=${AdsLog.Unit.REWARDED} placement=$REWARDED_PRIMARY_PLACEMENT adUnit=$loadedAdId source=primary")
                                        val firebaseBundle = bundleOf(
                                            firebaseConstants.SCREEN_NAME to activity::class.java.simpleName,
                                            firebaseConstants.AD_TYPE to AdTypeConstants.REWARDED,
                                            firebaseConstants.UNIT_ID to loadedAdId,
                                            EventKeyConstants.EVENT_NAME to AdEventConstants.REWARDED_AD_CLICK
                                        )
                                        trackingManager.logCustomEvent(
                                            bundleOf(
                                                EventTypeConstants.ADJUST to adjustTokenConstants.REWARDED_AD_CLICK,
                                                EventTypeConstants.FIREBASE to firebaseBundle,
                                                EventTypeConstants.FACEBOOK to AdEventConstants.REWARDED_AD_CLICK
                                            )
                                        )
                                    }

                                    override fun onAdImpression() {
                                        super.onAdImpression()
                                        Timber.tag(AdDebugTags.REWARDED).d("${AdsLog.MARKER} event=${AdsLog.Event.IMPRESSION} unit=${AdsLog.Unit.REWARDED} placement=$REWARDED_PRIMARY_PLACEMENT adUnit=$loadedAdId source=primary")
                                        val firebaseBundle = bundleOf(
                                            firebaseConstants.SCREEN_NAME to activity::class.java.simpleName,
                                            firebaseConstants.AD_TYPE to AdTypeConstants.REWARDED,
                                            firebaseConstants.UNIT_ID to loadedAdId,
                                            EventKeyConstants.EVENT_NAME to AdEventConstants.REWARDED_AD_IMPRESSION
                                        )
                                        trackingManager.logCustomEvent(
                                            bundleOf(
                                                EventTypeConstants.ADJUST to adjustTokenConstants.REWARDED_AD_IMPRESSION,
                                                EventTypeConstants.FIREBASE to firebaseBundle,
                                                EventTypeConstants.FACEBOOK to AdEventConstants.REWARDED_AD_IMPRESSION
                                            )
                                        )
                                    }
                                }
                            Timber.tag(AdDebugTags.REWARDED).d("${AdsLog.MARKER} event=${AdsLog.Event.SHOW_START} unit=${AdsLog.Unit.REWARDED} placement=$REWARDED_PRIMARY_PLACEMENT adUnit=$loadedAdId source=primary")
                            rewardedAd.show(activity) {
                                Timber.tag(AdDebugTags.REWARDED).d("event=reward_earned adUnit=$loadedAdId source=primary type=${it.type} amount=${it.amount}")
                                onRewarded(it)
                            }
                        } else {
                            if (prepareLoadingAdsDialog != null && prepareLoadingAdsDialog!!.isShowing && !activity.isDestroyed) prepareLoadingAdsDialog!!.dismiss()
                            adsManager.updateIsShowingFullScreenAd(false)
                            onLoadFailed()
                        }
                    }, 500)
                },
                onLoadFailed = {
                    loadAdmobOnlyRewardedAd(
                        activity = activity,
                        onAdShowed = onAdShowed,
                        onAdDismissed = onAdDismissed,
                        onLoadFailed = onLoadFailed,
                        onRewarded = onRewarded
                    )
                }
            )
        } else {
            onLoadFailed()
        }
    }

    private fun loadAdmobOnlyRewardedAd(
        activity: AppCompatActivity,
        onAdShowed: () -> Unit,
        onAdDismissed: () -> Unit,
        onLoadFailed: () -> Unit,
        onRewarded: (RewardItem) -> Unit
    ) {
        val fallbackAdId = admobOnlyRewardedAdId
        if (fallbackAdId.isNullOrBlank()) {
            if (prepareLoadingAdsDialog != null && prepareLoadingAdsDialog!!.isShowing && !activity.isDestroyed) prepareLoadingAdsDialog!!.dismiss()
            adsManager.updateIsShowingFullScreenAd(false)
            onLoadFailed()
            return
        }

        loadRewardedAd(
            context = activity,
            adId = fallbackAdId,
            role = AdIdRequestRole.ADMOB_ONLY,
            onAdLoaded = { rewardedAd, loadedAdId ->
                Handler(Looper.getMainLooper()).postDelayed({
                    if (activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        Handler(Looper.getMainLooper()).postDelayed(
                            {
                                if (prepareLoadingAdsDialog != null && prepareLoadingAdsDialog!!.isShowing && !activity.isDestroyed) prepareLoadingAdsDialog!!.dismiss()
                            },
                            1000
                        )

                        rewardedAd.fullScreenContentCallback =
                            object : FullScreenContentCallback() {
                                override fun onAdDismissedFullScreenContent() {
                                    Timber.tag(AdDebugTags.REWARDED).d("${AdsLog.MARKER} event=${AdsLog.Event.SHOW_DISMISSED} unit=${AdsLog.Unit.REWARDED} placement=$REWARDED_ADMOB_ONLY_PLACEMENT adUnit=$loadedAdId source=admob_only")
                                    adsManager.updateIsShowingFullScreenAd(false)
                                    activity.restoreStatusBar()
                                    onAdDismissed()
                                }

                                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                                    Timber.tag(AdDebugTags.REWARDED).e("${AdsLog.MARKER} event=${AdsLog.Event.SHOW_FAIL} unit=${AdsLog.Unit.REWARDED} placement=$REWARDED_ADMOB_ONLY_PLACEMENT adUnit=$loadedAdId source=admob_only code=${adError.code} message=${adError.message}")
                                    adsManager.updateIsShowingFullScreenAd(false)
                                    activity.restoreStatusBar()
                                    onLoadFailed()
                                }

                                override fun onAdShowedFullScreenContent() {
                                    Timber.tag(AdDebugTags.REWARDED).d("${AdsLog.MARKER} event=${AdsLog.Event.SHOW_SUCCESS} unit=${AdsLog.Unit.REWARDED} placement=$REWARDED_ADMOB_ONLY_PLACEMENT adUnit=$loadedAdId source=admob_only")
                                    activity.hideStatusBar()
                                    onAdShowed()
                                }

                                override fun onAdClicked() {
                                    super.onAdClicked()
                                    Timber.tag(AdDebugTags.REWARDED).d("${AdsLog.MARKER} event=${AdsLog.Event.CLICK} unit=${AdsLog.Unit.REWARDED} placement=$REWARDED_ADMOB_ONLY_PLACEMENT adUnit=$loadedAdId source=admob_only")
                                    val firebaseBundle = bundleOf(
                                        firebaseConstants.SCREEN_NAME to activity::class.java.simpleName,
                                        firebaseConstants.AD_TYPE to AdTypeConstants.REWARDED,
                                        firebaseConstants.UNIT_ID to loadedAdId,
                                        EventKeyConstants.EVENT_NAME to AdEventConstants.REWARDED_AD_CLICK
                                    )
                                    trackingManager.logCustomEvent(
                                        bundleOf(
                                            EventTypeConstants.ADJUST to adjustTokenConstants.REWARDED_AD_CLICK,
                                            EventTypeConstants.FIREBASE to firebaseBundle,
                                            EventTypeConstants.FACEBOOK to AdEventConstants.REWARDED_AD_CLICK
                                        )
                                    )
                                }

                                override fun onAdImpression() {
                                    super.onAdImpression()
                                    Timber.tag(AdDebugTags.REWARDED).d("${AdsLog.MARKER} event=${AdsLog.Event.IMPRESSION} unit=${AdsLog.Unit.REWARDED} placement=$REWARDED_ADMOB_ONLY_PLACEMENT adUnit=$loadedAdId source=admob_only")
                                    val firebaseBundle = bundleOf(
                                        firebaseConstants.SCREEN_NAME to activity::class.java.simpleName,
                                        firebaseConstants.AD_TYPE to AdTypeConstants.REWARDED,
                                        firebaseConstants.UNIT_ID to loadedAdId,
                                        EventKeyConstants.EVENT_NAME to AdEventConstants.REWARDED_AD_IMPRESSION
                                    )
                                    trackingManager.logCustomEvent(
                                        bundleOf(
                                            EventTypeConstants.ADJUST to adjustTokenConstants.REWARDED_AD_IMPRESSION,
                                            EventTypeConstants.FIREBASE to firebaseBundle,
                                            EventTypeConstants.FACEBOOK to AdEventConstants.REWARDED_AD_IMPRESSION
                                        )
                                    )
                                }
                            }
                        Timber.tag(AdDebugTags.REWARDED).d("${AdsLog.MARKER} event=${AdsLog.Event.SHOW_START} unit=${AdsLog.Unit.REWARDED} placement=$REWARDED_ADMOB_ONLY_PLACEMENT adUnit=$loadedAdId source=admob_only")
                        rewardedAd.show(activity) {
                            Timber.tag(AdDebugTags.REWARDED).d("event=reward_earned adUnit=$loadedAdId source=admob_only type=${it.type} amount=${it.amount}")
                            onRewarded(it)
                        }
                    } else {
                        if (prepareLoadingAdsDialog != null && prepareLoadingAdsDialog!!.isShowing && !activity.isDestroyed) prepareLoadingAdsDialog!!.dismiss()
                        adsManager.updateIsShowingFullScreenAd(false)
                        onLoadFailed()
                    }
                }, 500)
            },
            onLoadFailed = {
                if (prepareLoadingAdsDialog != null && prepareLoadingAdsDialog!!.isShowing && !activity.isDestroyed) prepareLoadingAdsDialog!!.dismiss()
                adsManager.updateIsShowingFullScreenAd(false)
                onLoadFailed()
            }
        )
    }

    private fun loadRewardedAd(
        context: Context,
        adId: String,
        role: AdIdRequestRole,
        onAdLoaded: (RewardedAd, String) -> Unit,
        onLoadFailed: (() -> Unit)?
    ) {
        val placement = if (role == AdIdRequestRole.ADMOB_ONLY) REWARDED_ADMOB_ONLY_PLACEMENT else REWARDED_PRIMARY_PLACEMENT
        val requestAdId = AdsDebugBridge.resolveAdUnitId(
            placement = placement,
            primaryAdUnitId = adId,
            admobOnlyAdUnitId = admobOnlyRewardedAdId,
            role = role
        )
        if (!googleMobileAdsConsentManager.canRequestAds) {
            Timber.tag(AdDebugTags.REWARDED).d("${AdsLog.MARKER} event=${AdsLog.Event.LOAD_FAIL} unit=${AdsLog.Unit.REWARDED} placement=$placement adUnit=$requestAdId reason=consent_not_ready")
            onLoadFailed?.invoke()
            return
        }
        Timber.tag(AdDebugTags.REWARDED).d("${AdsLog.MARKER} event=${AdsLog.Event.LOAD_START} unit=${AdsLog.Unit.REWARDED} placement=$placement adUnit=$requestAdId")
        RewardedAd.load(
            context,
            requestAdId,
            defaultAdRequest,
            object : RewardedAdLoadCallback() {
                override fun onAdFailedToLoad(adError: LoadAdError) {
                    Timber.tag(AdDebugTags.REWARDED).e(
                        "${AdsLog.MARKER} event=${AdsLog.Event.LOAD_FAIL} unit=${AdsLog.Unit.REWARDED} placement=$placement adUnit=$requestAdId code=${adError.code} message=${adError.message}"
                    )
                    onLoadFailed?.invoke()
                }

                override fun onAdLoaded(rewardedAd: RewardedAd) {
                    Timber.tag(AdDebugTags.REWARDED).d("${AdsLog.MARKER} event=${AdsLog.Event.LOAD_SUCCESS} unit=${AdsLog.Unit.REWARDED} placement=$placement adUnit=$requestAdId network=${rewardedAd.responseInfo.loadedAdapterResponseInfo?.adSourceName}")
                    rewardedAd.trackAdRevenueOnPaid(trackingManager, debugPlacement = placement)
                    onAdLoaded(rewardedAd, requestAdId)
                }
            }
        )
    }

    private companion object {
        const val REWARDED_PRIMARY_PLACEMENT = "ads_rewarded_id"
        const val REWARDED_ADMOB_ONLY_PLACEMENT = "ads_rewarded_admob_only_id"
    }
}
