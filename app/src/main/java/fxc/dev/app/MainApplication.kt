package fxc.dev.app

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.chibatching.remotekonfig.RemoteKonfig
import com.google.firebase.Firebase
import com.google.firebase.messaging.messaging
import com.instacart.library.truetime.TrueTime
import dagger.hilt.android.HiltAndroidApp
import fxc.dev.ads_debug_kit.AdsDebugKit
import fxc.dev.ads_debug_kit.AdsDebugLogFormat
import fxc.dev.app.ui.metal.camera.CameraActivity
import fxc.dev.app.ui.scan.ScanCoinActivity
import fxc.dev.app.ui.scan.ScanStampActivity
import fxc.dev.app.ui.splash.SplashActivity
import fxc.dev.app.ui.start.StartActivity
import fxc.dev.app.ui.subscription.SubscriptionActivity
import fxc.dev.app.ui.subscription_free_trial.SubscriptionFreeTrialActivity
import fxc.dev.app.utils.AdjustTokenConstants
import fxc.dev.app.utils.AdsConstants
import fxc.dev.app.utils.AppKonfig
import fxc.dev.app.utils.AppUtils
import fxc.dev.app.utils.FirebaseConstants
import fxc.dev.app.utils.TrueTimeProvider
import fxc.dev.common.Fox
import fxc.dev.common.premium
import fxc.dev.common.timeAccess
import fxc.dev.common.timeAccess.TimeAccessManager
import fxc.dev.fox_ads.ads
import fxc.dev.fox_billing.billing
import fxc.dev.fox_billing.model.IAPProduct
import fxc.dev.fox_billing.model.IAPProductType
import fxc.dev.fox_tracking.entity.PurchaseTracking
import fxc.dev.fox_tracking.tracking
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber
import kotlin.time.Duration.Companion.milliseconds

@HiltAndroidApp
class MainApplication : Application() {

    private val _isFetchedRemoteConfig = MutableStateFlow(false)
    val isFetchedRemoteConfig = _isFetchedRemoteConfig.asStateFlow()

    override fun onCreate() {
        super.onCreate()
        instance = this
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        configureFrameworks()
        initFcm()
        initTrueTime()
        RemoteKonfig
            .initialize {
                minimumFetchIntervalInSeconds = if (BuildConfig.DEBUG) 0L else 3600L
                registerModels(AppKonfig)
            }.addOnSuccessListener {
                Fox.ads.updateTimeIntervalShowInterstitialAd(AppKonfig.delayShowInternalInterstitial.milliseconds)
                Timber.tag(AdsDebugLogFormat.Tag.CUSTOM).d(
                    "%s event=Show native open remote config status=%s enabled=%s location=oncreate_application",
                    AdsDebugLogFormat.CUSTOM_MARKER,
                    AdsDebugLogFormat.Status.SUCCESS,
                    AppKonfig.isShowOpenNativeBackground
                )
                _isFetchedRemoteConfig.value = true
            }.addOnFailureListener {
                Fox.ads.updateTimeIntervalShowInterstitialAd(AppKonfig.delayShowInternalInterstitial.milliseconds)
                _isFetchedRemoteConfig.value = true
            }
    }

    private fun initTrueTime() {
        // set true time
        Thread {
            try {
                TrueTime.build().initialize()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }.start()
        val provider = TrueTimeProvider()
        TimeAccessManager.initialize(this, provider)
        updateState()
    }

    private fun configureFrameworks() {
        configureAdsDebugKit()

        Fox.tracking.configure(
            application = this,
            applicationId = BuildConfig.APPLICATION_ID,
            adjustTokenConstants = AdjustTokenConstants,
            tiktokAppId = getString(R.string.tiktok_app_id),
            tiktokAccessToken = getString(R.string.tiktok_access_token),
            firebaseConstants = FirebaseConstants,
            appsFlyerId = resources.getString(R.string.app_flyer_id),
            trackingUrl = resources.getString(R.string.tracking_domain_url)
        )

        Fox.billing.configure(
            iapProducts = listOf(
                IAPProduct(
                    productType = IAPProductType.Subscription,
                    productId = getString(R.string.billing_sub_week),
                    adjustTrackingId = AdjustTokenConstants.WEEKLY_PURCHASED_KEY,
                    periods = PurchaseTracking.Periods.WEEKLY
                ),
                IAPProduct(
                    productType = IAPProductType.Subscription,
                    productId = resources.getString(R.string.billing_sub_year),
                    adjustTrackingId = AdjustTokenConstants.YEARLY_PURCHASED_KEY,
                    periods = PurchaseTracking.Periods.YEARLY
                ),
                IAPProduct(
                    productType = IAPProductType.Subscription,
                    productId = resources.getString(R.string.billing_sub_sale_off),
                    adjustTrackingId = AdjustTokenConstants.SALE_OFF_PURCHASED_KEY,
                    periods = PurchaseTracking.Periods.YEARLY
                ),
                IAPProduct(
                    productType = IAPProductType.InApp,
                    productId = getString(R.string.billing_sub_mini_scan_pack),
                    true,
                    adjustTrackingId = AdjustTokenConstants.MINIPACK_PURCHASED_KEY,
                    periods = PurchaseTracking.Periods.MINI
                ),
                IAPProduct(
                    productType = IAPProductType.Subscription,
                    productId = getString(R.string.billing_sub_week_free_trial),
                    adjustTrackingId = AdjustTokenConstants.WEEKLY_PURCHASED_KEY,
                    periods = PurchaseTracking.Periods.WEEKLY
                ),
                IAPProduct(
                    productType = IAPProductType.Subscription,
                    productId = getString(R.string.billing_sub_month_free_trial),
                    adjustTrackingId = AdjustTokenConstants.MONTHLY_PURCHASED_KEY,
                    periods = PurchaseTracking.Periods.MONTHLY,
                ),
            )
        )

        Fox.ads.configure(
            adsConstants = AdsConstants,
            disableAppOpenAdActivities = listOf(
                SplashActivity::class.java,
                SubscriptionActivity::class.java,
                SubscriptionFreeTrialActivity::class.java,
                StartActivity::class.java,
                ScanCoinActivity::class.java,
                ScanStampActivity::class.java,
                CameraActivity::class.java
            ),
            deferAutoConsentActivities = listOf(SplashActivity::class.java)
        )
    }

    private fun configureAdsDebugKit() {
        AdsDebugKit.initialize(this)
    }

    private fun initFcm() {
        val countryCode = AppUtils.getCountryCodeFromNetwork(this)
        val topic =
            "a285" + if (countryCode.isNotEmpty()) "-$countryCode" else "" // Ví dụ: A123-vn hoặc A123 nếu countryCode is empty
        Timber.d("$TAG Subscribing to topic: $topic")
        Firebase.messaging.subscribeToTopic(topic)
            .addOnCompleteListener { task ->
                var msg = "Subscribed"
                if (!task.isSuccessful) {
                    msg = "Subscribe failed"
                }
                Timber.d("$TAG $msg")
            }
    }

    private fun updateState() {
        if (!Fox.timeAccess.hasActiveAccess()) {
            Fox.premium.updateSubscribeAdsState(false)
        } else {
            Fox.premium.updateSubscribeAdsState(true)
        }
    }

    companion object {
        lateinit var instance: MainApplication
            private set
        private const val TAG = "MainApplication"
    }
}
