package fxc.dev.fox_tracking.tiktok

import android.app.Application
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import com.tiktok.TikTokBusinessSdk
import com.tiktok.TikTokBusinessSdk.TTConfig
import com.tiktok.appevents.base.TTAdRevenueEvent
import com.tiktok.appevents.base.TTBaseEvent
import fxc.dev.ads_debug_kit.AdsDebugKit
import fxc.dev.fox_tracking.BuildConfig
import fxc.dev.fox_tracking.EventTracking
import fxc.dev.fox_tracking.EventTypeConstants
import fxc.dev.fox_tracking.ExternalDebugEvent
import fxc.dev.fox_tracking.ExternalDebugProvider
import fxc.dev.fox_tracking.TrackingActivityLifecycleCallbacks
import fxc.dev.fox_tracking.entity.AdRevenueTracking
import fxc.dev.fox_tracking.entity.PurchaseTracking
import fxc.dev.fox_tracking.logExternalDebugTimber
import fxc.dev.fox_tracking.logExternalRawTimber
import fxc.dev.ads_debug_kit.AdsDebugLogFormat as AdsLog
import org.json.JSONException
import org.json.JSONObject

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
    private val isExternalDebugEnabled = BuildConfig.DEBUG || AdsDebugKit.isDebugEnabled()

    init {
        application.registerActivityLifecycleCallbacks(activityLifecycleCallbacks)
        val ttConfig = TTConfig(application, accessToken)
            .setAppId(application.packageName)
            .setTTAppId(appId)

        if (isExternalDebugEnabled) {
            ttConfig
                .openDebugMode()
                .setLogLevel(TikTokBusinessSdk.LogLevel.DEBUG)
        }

        TikTokBusinessSdk.initializeSdk(ttConfig, object : TikTokBusinessSdk.TTInitCallback {
            override fun success() {
                if (isExternalDebugEnabled) {
                    logExternalDebugTimber(
                        provider = ExternalDebugProvider.TIKTOK,
                        event = ExternalDebugEvent.INIT,
                        status = AdsLog.Status.SUCCESS
                    )
                    logExternalRawTimber("TikTok Init success")
                    setupTikTokExternalDebugListeners()
                }
                // Thường sau init (và sau khi user consent nếu app cần) thì startTrack
                Handler(Looper.getMainLooper()).post {
                    TikTokBusinessSdk.startTrack()
                }
            }

            override fun fail(code: Int, msg: String) {
                if (isExternalDebugEnabled) {
                    val message = "code=$code message=${msg.replace(Regex("\\s+"), "_")}"
                    logExternalDebugTimber(
                        provider = ExternalDebugProvider.TIKTOK,
                        event = ExternalDebugEvent.INIT,
                        status = AdsLog.Status.FAILED,
                        message = message
                    )
                    logExternalRawTimber("TikTok Init failed $message")
                }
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
        if (isExternalDebugEnabled) {
            logExternalRawTimber("TikTok Track submitted event=${ExternalDebugEvent.AD_REVENUE} network=${adRevenueTracking.network.replace(Regex("\\s+"), "_")}")
        }
    }

    override fun logCustomEvent(event: Bundle) {
        val eventName = event.getString(EventTypeConstants.TIKTOK)
        if (eventName?.isNotEmpty() == true) {
            val ttEvent = TTBaseEvent.newBuilder(eventName).build()
            TikTokBusinessSdk.trackTTEvent(ttEvent)
            if (isExternalDebugEnabled) {
                logExternalRawTimber("TikTok Track submitted event=$eventName")
            }
        }
    }

    private fun setupTikTokExternalDebugListeners() {
        TikTokBusinessSdk.setUpSdkListeners(
            null,
            null,
            object : TikTokBusinessSdk.NetworkListener {
                override fun onNetworkChange(
                    toBeSentRequests: Int,
                    successfulRequest: Int,
                    failedRequests: Int,
                    totalRequests: Int,
                    totalSuccessRequests: Int
                ) {
                    logExternalRawTimber(
                        "TikTok Network toSend=$toBeSentRequests success=$successfulRequest " +
                                "failed=$failedRequests total=$totalRequests totalSuccess=$totalSuccessRequests"
                    )
                }
            },
            null
        )
    }
}
