package fxc.dev.fox_tracking.tiktok

import android.app.Application
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import com.tiktok.TikTokBusinessSdk
import com.tiktok.TikTokBusinessSdk.TTConfig
import com.tiktok.appevents.base.TTAdRevenueEvent
import com.tiktok.appevents.base.TTBaseEvent
import fxc.dev.fox_tracking.BuildConfig
import fxc.dev.fox_tracking.EventTracking
import fxc.dev.fox_tracking.EventTypeConstants
import fxc.dev.fox_tracking.TrackingActivityLifecycleCallbacks
import fxc.dev.fox_tracking.entity.AdRevenueTracking
import fxc.dev.fox_tracking.entity.PurchaseTracking
import org.json.JSONException
import org.json.JSONObject
import timber.log.Timber

/**
 * AdjustEventTracking is a class that implements event tracking using the Adjust SDK.
 *
 * @param application The application instance.
 */
class TiktokEventTracking internal constructor(
    application: Application,
    appId: String,
    accessToken: String
) : EventTracking {

    private var activityLifecycleCallbacks = TrackingActivityLifecycleCallbacks()

    init {
        application.registerActivityLifecycleCallbacks(activityLifecycleCallbacks)
        val ttConfig = TTConfig(application, accessToken)
            .setAppId(application.packageName)
            .setTTAppId(appId)

        if (BuildConfig.DEBUG) {
            ttConfig
                .openDebugMode()
                .setLogLevel(TikTokBusinessSdk.LogLevel.DEBUG)
        }

        TikTokBusinessSdk.initializeSdk(ttConfig, object : TikTokBusinessSdk.TTInitCallback {
            override fun success() {
                Timber.d("TikTokBusinessSdk: Initialized OK")

                // Thường sau init (và sau khi user consent nếu app cần) thì startTrack
                Handler(Looper.getMainLooper()).post {
                    TikTokBusinessSdk.startTrack()
                }
            }

            override fun fail(code: Int, msg: String) {
                Timber.e("TikTokBusinessSdk: Init fail code=$code msg=$msg")
            }
        })
    }

    override fun logPurchaseEvent(purchaseTracking: PurchaseTracking) {
        // SDK auto log purchase event
    }

    override fun logAdRevenueEvent(adRevenueTracking: AdRevenueTracking) {
        val adRevenueJson = JSONObject()
        try {
            adRevenueJson.put("value", adRevenueTracking.revenue)
            adRevenueJson.put("currency_code", adRevenueTracking.currencyCode)
            adRevenueJson.put("ad_source_name", adRevenueTracking.network)
            adRevenueJson.put("device_ad_mediation_platform", "admob_sdk")
        } catch (e: JSONException) {
            e.printStackTrace()
        }

        val adRevenueInfo = TTAdRevenueEvent.newBuilder(adRevenueJson).build()
        TikTokBusinessSdk.trackTTEvent(adRevenueInfo)
    }

    override fun logCustomEvent(event: Bundle) {
        val eventName = event.getString(EventTypeConstants.TIKTOK)
        if (eventName?.isNotEmpty() == true) {
            val ttEvent = TTBaseEvent.newBuilder(eventName).build()
            TikTokBusinessSdk.trackTTEvent(ttEvent)
        }
    }
}
