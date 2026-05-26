package fxc.dev.fox_tracking.facebook

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.facebook.FacebookSdk
import com.facebook.LoggingBehavior
import com.facebook.appevents.AppEventsConstants
import com.facebook.appevents.AppEventsLogger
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
import java.util.ArrayDeque
import java.util.Currency
import fxc.dev.ads_debug_kit.AdsDebugLogFormat as AdsLog


/**
 * AdjustEventTracking is a class that implements event tracking using the Adjust SDK.
 *
 * @param application The application instance.
 */
class FacebookEventTracking internal constructor(
    application: Application,
) : EventTracking {

    private var activityLifecycleCallbacks = TrackingActivityLifecycleCallbacks()
    private var appLogger: AppEventsLogger
    private val isExternalDebugEnabled = BuildConfig.DEBUG || AdsDebugKit.isDebugEnabled()
    private val pendingEvents = ArrayDeque<String>()
    private val facebookFlushReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != AppEventsLogger.ACTION_APP_EVENTS_FLUSHED) return
            val numEvents = intent.getIntExtra(AppEventsLogger.APP_EVENTS_EXTRA_NUM_EVENTS_FLUSHED, 0)
            @Suppress("DEPRECATION")
            val result = intent.getSerializableExtra(AppEventsLogger.APP_EVENTS_EXTRA_FLUSH_RESULT)
                ?.toString()
                .orEmpty()
            val events = drainPendingEvents(numEvents)
            val suffix = if (events.isBlank()) "" else " events=$events"
            logExternalRawTimber("Facebook Flush completed result=$result numEvents=$numEvents$suffix")
        }
    }

    init {
        application.registerActivityLifecycleCallbacks(activityLifecycleCallbacks)
        if (isExternalDebugEnabled) {
            FacebookSdk.setIsDebugEnabled(true)
            FacebookSdk.addLoggingBehavior(LoggingBehavior.APP_EVENTS)
            LocalBroadcastManager.getInstance(application).registerReceiver(
                facebookFlushReceiver,
                IntentFilter(AppEventsLogger.ACTION_APP_EVENTS_FLUSHED)
            )
        }
        logFacebookSdkInitState()
        appLogger = AppEventsLogger.newLogger(application)
    }

    override fun logPurchaseEvent(purchaseTracking: PurchaseTracking) {
        val params = Bundle()
        params.putString(AppEventsConstants.EVENT_PARAM_CONTENT_ID, purchaseTracking.productId)
        params.putString(AppEventsConstants.EVENT_PARAM_ORDER_ID, purchaseTracking.orderId)
        params.putString(AppEventsConstants.EVENT_PARAM_CONTENT_TYPE, purchaseTracking.contentType)
        getLogger().logPurchase(
            (purchaseTracking.price / 1000000).toBigDecimal(),
            Currency.getInstance(purchaseTracking.currencyCode),
            params
        )
        rememberPendingEvent("purchase:${purchaseTracking.productId}")
    }

    override fun logAdRevenueEvent(adRevenueTracking: AdRevenueTracking) {
        val params = Bundle().apply {
            putString(AppEventsConstants.EVENT_PARAM_CURRENCY, adRevenueTracking.currencyCode)
            putString("ad_network", adRevenueTracking.network)
        }
        getLogger().logEvent(
            AppEventsConstants.EVENT_NAME_AD_IMPRESSION,
            0.2,
            params
        )
        rememberPendingEvent("ad_revenue:${adRevenueTracking.network}")
    }

    override fun logCustomEvent(event: Bundle) {
        val eventName = event.getString(EventTypeConstants.FACEBOOK)
        if (eventName?.isNotEmpty() == true) {
            getLogger().logEvent(eventName)
            rememberPendingEvent("custom:$eventName")
        }
    }

    private fun getLogger(): AppEventsLogger {
        return if (activityLifecycleCallbacks.currentActivity?.get() != null) {
            AppEventsLogger.newLogger(activityLifecycleCallbacks.currentActivity!!.get() as Context)
        } else {
            appLogger
        }
    }

    private fun logFacebookSdkInitState() {
        if (!isExternalDebugEnabled) return
        runCatching {
            if (FacebookSdk.isInitialized()) {
                logExternalDebugTimber(
                    provider = ExternalDebugProvider.FACEBOOK,
                    event = ExternalDebugEvent.INIT,
                    status = AdsLog.Status.SUCCESS,
                    message = "fully_initialized=${FacebookSdk.isFullyInitialized()}"
                )
            } else {
                logExternalDebugTimber(
                    provider = ExternalDebugProvider.FACEBOOK,
                    event = ExternalDebugEvent.INIT,
                    status = AdsLog.Status.FAILED,
                    message = "not_initialized"
                )
            }
        }.onFailure { throwable ->
            logExternalDebugTimber(
                provider = ExternalDebugProvider.FACEBOOK,
                event = ExternalDebugEvent.INIT,
                status = AdsLog.Status.FAILED,
                message = throwable.message ?: throwable.javaClass.simpleName
            )
        }
    }

    private fun rememberPendingEvent(event: String) {
        synchronized(pendingEvents) {
            pendingEvents.addLast(event.replace(Regex("\\s+"), "_"))
            while (pendingEvents.size > MAX_PENDING_EVENTS) {
                pendingEvents.removeFirst()
            }
        }
    }

    private fun drainPendingEvents(count: Int): String {
        return synchronized(pendingEvents) {
            if (count <= 0 || pendingEvents.isEmpty()) return@synchronized ""
            buildList {
                repeat(minOf(count, pendingEvents.size)) {
                    add(pendingEvents.removeFirst())
                }
            }.joinToString(",")
        }
    }

    private companion object {
        const val MAX_PENDING_EVENTS = 30
    }
}
