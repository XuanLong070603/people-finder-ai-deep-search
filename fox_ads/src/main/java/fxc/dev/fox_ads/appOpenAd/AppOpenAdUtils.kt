package fxc.dev.fox_ads.appOpenAd

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.os.bundleOf
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.appopen.AppOpenAd
import fxc.dev.ads_debug_kit.AdsDebugLogFormat as AdsLog
import fxc.dev.ads_debug_kit.AdsDebugLogFormat.Tag as AdDebugTags
import fxc.dev.common.premium.IPremiumManager
import fxc.dev.fox_ads.AdsManager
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
import java.util.Date

class AppOpenAdUtils internal constructor(
    private val appOpenAdId: String,
    private val application: Application,
    private val adsManager: AdsManager,
    private val premiumManager: IPremiumManager,
    private val trackingManager: ITrackingManager,
    private val googleMobileAdsConsentManager: GoogleMobileAdsConsentManager,
    private val disableAppOpenAdActivities: List<Class<*>>
) : BaseAdUtils(premiumManager, trackingManager),
    DefaultLifecycleObserver {
    // DO NOT MODIFY ads_debug Timber format unless maintaining AndroidAdsDebugKit parser.
    private val activityLifecycleCallbacks = AdActivityLifecycleCallbacks()
    private var appOpenAd: AppOpenAd? = null
    private var isLoadingAd = false
    private var countLoadAppOpenAds = 0
    private var isPendingShowAd = false
    internal var isShowingAd = false

    /** Keep track of the time an app open ad is loaded to ensure you don't show an expired ad. */
    private var loadTime: Long = 0

    init {
        application.registerActivityLifecycleCallbacks(activityLifecycleCallbacks)
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    /**
     * Load an ad.
     */
    internal fun loadAd() {
        val requestAdUnitId = AdsDebugBridge.resolveAdUnitId(APP_OPEN_PLACEMENT, appOpenAdId)
        if (!appAllowShowAd) {
            Timber.tag(AdDebugTags.APP_OPEN).d("${AdsLog.MARKER} event=${AdsLog.Event.LOAD_FAIL} unit=${AdsLog.Unit.APP_OPEN} placement=$APP_OPEN_PLACEMENT adUnit=$requestAdUnitId reason=app_not_allow")
            return
        }

        if (!googleMobileAdsConsentManager.canRequestAds) {
            Timber.tag(AdDebugTags.APP_OPEN).d("${AdsLog.MARKER} event=${AdsLog.Event.LOAD_FAIL} unit=${AdsLog.Unit.APP_OPEN} placement=$APP_OPEN_PLACEMENT adUnit=$requestAdUnitId reason=consent_not_ready")
            return
        }

        // Do not load ad if there is an unused ad or one is already loading.
        if (isLoadingAd || isAdAvailable()) {
            return
        }

        ++countLoadAppOpenAds
        isLoadingAd = true
        Timber.tag(AdDebugTags.APP_OPEN).d("${AdsLog.MARKER} event=${AdsLog.Event.LOAD_START} unit=${AdsLog.Unit.APP_OPEN} placement=$APP_OPEN_PLACEMENT adUnit=$requestAdUnitId")

        AppOpenAd.load(
            application,
            requestAdUnitId,
            defaultAdRequest,
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    super.onAdLoaded(ad)
                    Timber.tag(AdDebugTags.APP_OPEN).d("${AdsLog.MARKER} event=${AdsLog.Event.LOAD_SUCCESS} unit=${AdsLog.Unit.APP_OPEN} placement=$APP_OPEN_PLACEMENT adUnit=$requestAdUnitId retryCount=$countLoadAppOpenAds network=${ad.responseInfo.loadedAdapterResponseInfo?.adSourceName}")
                    appOpenAd = ad
                    appOpenAd?.trackAdRevenueOnPaid(trackingManager, debugPlacement = APP_OPEN_PLACEMENT)
                    isLoadingAd = false
                    loadTime = Date().time
                    countLoadAppOpenAds = 0
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    super.onAdFailedToLoad(adError)
                    Timber.tag(AdDebugTags.APP_OPEN).e(
                        "${AdsLog.MARKER} event=${AdsLog.Event.LOAD_FAIL} unit=${AdsLog.Unit.APP_OPEN} placement=$APP_OPEN_PLACEMENT adUnit=$requestAdUnitId code=${adError.code} message=${adError.message}"
                    )
                    isLoadingAd = false
                    if (countLoadAppOpenAds < MAX_RETRY_LOAD_AD) {
                        loadAd()
                    }
                }
            }
        )
    }

    /** Check if ad was loaded more than n hours ago. */
    private fun wasLoadTimeLessThanNHoursAgo(numHours: Long): Boolean {
        val dateDifference: Long = Date().time - loadTime
        val numMilliSecondsPerHour: Long = 3600000
        return dateDifference < numMilliSecondsPerHour * numHours
    }

    /** Check if ad exists and can be shown. */
    fun isAdAvailable(): Boolean = appOpenAd != null && wasLoadTimeLessThanNHoursAgo(4)

    /**
     * Show the ad if one isn't already showing.
     *
     * @param activity the activity that shows the app open ad
     * @param onShowAdCompleteListener the listener to be notified when an app open ad is complete
     */
    fun showAdIfAvailable(
        activity: AppCompatActivity,
        onShowAdCompleteListener: OnShowAdCompleteListener
    ) {
        // If the app open ad is already showing, do not show the ad again.
        if (isShowingAd) {
            Timber.tag(AdDebugTags.APP_OPEN).d("event=show_skipped reason=already_showing adUnit=$appOpenAdId")
            return
        }

        appOpenAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                Timber.tag(AdDebugTags.APP_OPEN).d("${AdsLog.MARKER} event=${AdsLog.Event.SHOW_DISMISSED} unit=${AdsLog.Unit.APP_OPEN} placement=$APP_OPEN_PLACEMENT adUnit=${appOpenAd?.adUnitId}")
                appOpenAd = null
                isShowingAd = false
                adsManager.updateIsShowingFullScreenAd(false)
                adsManager.updateLastTimeShowOpenAd(System.currentTimeMillis())
                onShowAdCompleteListener.onShowAdComplete()
                loadAd()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Timber.tag(AdDebugTags.APP_OPEN).e("${AdsLog.MARKER} event=${AdsLog.Event.SHOW_FAIL} unit=${AdsLog.Unit.APP_OPEN} placement=$APP_OPEN_PLACEMENT adUnit=${appOpenAd?.adUnitId} code=${adError.code} message=${adError.message}")
                appOpenAd = null
                isShowingAd = false
                adsManager.updateIsShowingFullScreenAd(false)
                onShowAdCompleteListener.onShowAdComplete()
                loadAd()
            }

            override fun onAdShowedFullScreenContent() {
                Timber.tag(AdDebugTags.APP_OPEN).d("${AdsLog.MARKER} event=${AdsLog.Event.SHOW_SUCCESS} unit=${AdsLog.Unit.APP_OPEN} placement=$APP_OPEN_PLACEMENT adUnit=${appOpenAd?.adUnitId}")
                isShowingAd = true
                adsManager.updateIsShowingFullScreenAd(true)
            }

            override fun onAdClicked() {
                super.onAdClicked()
                Timber.tag(AdDebugTags.APP_OPEN).d("${AdsLog.MARKER} event=${AdsLog.Event.CLICK} unit=${AdsLog.Unit.APP_OPEN} placement=$APP_OPEN_PLACEMENT adUnit=${appOpenAd?.adUnitId}")
                val firebaseBundle = bundleOf(
                    firebaseConstants.SCREEN_NAME to activity::class.java.simpleName,
                    firebaseConstants.AD_TYPE to AdTypeConstants.APP_OPEN,
                    firebaseConstants.UNIT_ID to appOpenAd?.adUnitId,
                    EventKeyConstants.EVENT_NAME to AdEventConstants.APP_OPEN_AD_CLICK
                )
                trackingManager.logCustomEvent(
                    bundleOf(
                        EventTypeConstants.ADJUST to adjustTokenConstants.OPEN_AD_CLICK,
                        EventTypeConstants.FIREBASE to firebaseBundle
                    )
                )
            }

            override fun onAdImpression() {
                super.onAdImpression()
                Timber.tag(AdDebugTags.APP_OPEN).d("${AdsLog.MARKER} event=${AdsLog.Event.IMPRESSION} unit=${AdsLog.Unit.APP_OPEN} placement=$APP_OPEN_PLACEMENT adUnit=${appOpenAd?.adUnitId}")
                val firebaseBundle = bundleOf(
                    firebaseConstants.SCREEN_NAME to activity::class.java.simpleName,
                    firebaseConstants.AD_TYPE to AdTypeConstants.APP_OPEN,
                    firebaseConstants.UNIT_ID to appOpenAd?.adUnitId,
                    EventKeyConstants.EVENT_NAME to AdEventConstants.APP_OPEN_AD_IMPRESSION
                )
                trackingManager.logCustomEvent(
                    bundleOf(
                        EventTypeConstants.ADJUST to adjustTokenConstants.OPEN_AD_IMPRESSION,
                        EventTypeConstants.FIREBASE to firebaseBundle
                    )
                )
            }
        }

        if (activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            Timber.tag(AdDebugTags.APP_OPEN).d("${AdsLog.MARKER} event=${AdsLog.Event.SHOW_START} unit=${AdsLog.Unit.APP_OPEN} placement=$APP_OPEN_PLACEMENT adUnit=${appOpenAd?.adUnitId} activity=${activity::class.java.simpleName}")
            appOpenAd?.show(activity)
//            isShowingAd = true
//            adsManager.updateIsShowingFullScreenAd(true)
        } else {
            Timber.tag(AdDebugTags.APP_OPEN).d("event=show_skipped reason=not_foreground activity=${activity::class.java.simpleName}")
        }
    }

    fun setPendingShowAd(isPending: Boolean) {
        isPendingShowAd = isPending
    }

    /**
     * [DefaultLifecycleObserver]
     */
    override fun onStart(owner: LifecycleOwner) {
        super.onStart(owner)
        Timber.tag(AdDebugTags.APP_OPEN).d("event=lifecycle_on_start")

        if (isPendingShowAd) {
            Timber.tag(AdDebugTags.APP_OPEN).d("event=show_skipped reason=pending_show")
            return
        }

        // If the app open ad is already showing, do not show the ad again.
        if (isShowingAd) {
            Timber.tag(AdDebugTags.APP_OPEN).d("event=show_skipped reason=already_showing")
            return
        }

        // Check that another full screen ad are being displayed, do not show app open ad over overlapping full screen ad.
        if (adsManager.checkIsShowingFullScreenAd()) {
            Timber.tag(AdDebugTags.APP_OPEN).d("event=show_skipped reason=fullscreen_overlap")
            return
        }

        if (!appAllowShowAd) {
            Timber.tag(AdDebugTags.APP_OPEN).d("event=show_skipped reason=app_not_allow")
            return
        }

        // If the app open ad is not available yet, invoke the callback.
        if (!isAdAvailable()) {
            Timber.tag(AdDebugTags.APP_OPEN).d("event=show_skipped reason=not_ready")
            loadAd()
            return
        }

        activityLifecycleCallbacks.currentActivity?.let { currentActivity ->
            if (disableAppOpenAdActivities.any { it.name == currentActivity.javaClass.name }) {
                Timber.tag(AdDebugTags.APP_OPEN).d("event=show_skipped reason=disabled_activity activity=${currentActivity.javaClass.name}")
            } else {
                showWelcomeBackScreen(currentActivity)
            }
        }
    }

    private inner class AdActivityLifecycleCallbacks : Application.ActivityLifecycleCallbacks {
        var currentActivity: Activity? = null

        override fun onActivityCreated(
            activity: Activity,
            bundle: Bundle?
        ) {
        }

        override fun onActivityStarted(activity: Activity) {
            Timber.tag(AdDebugTags.LIFECYCLE).d("event=activity_started activity=${activity::class.java.name}")
            currentActivity = activity
        }

        override fun onActivityResumed(activity: Activity) {
        }

        override fun onActivityPaused(activity: Activity) {
        }

        override fun onActivityStopped(activity: Activity) {
            Timber.tag(AdDebugTags.LIFECYCLE).d("event=activity_stopped activity=${activity::class.java.name}")
        }

        override fun onActivitySaveInstanceState(
            activity: Activity,
            bundle: Bundle
        ) {
        }

        override fun onActivityDestroyed(activity: Activity) {
            Timber.tag(AdDebugTags.LIFECYCLE).d("event=activity_destroyed activity=${activity::class.java.name}")
            currentActivity = null
        }
    }

    private fun showWelcomeBackScreen(activity: Activity) {
        activity.startActivity(Intent(activity, WelcomeBackActivity::class.java))
    }

    companion object {
        private const val MAX_RETRY_LOAD_AD = 3
        private const val APP_OPEN_PLACEMENT = "ads_app_open_id"
    }
}
