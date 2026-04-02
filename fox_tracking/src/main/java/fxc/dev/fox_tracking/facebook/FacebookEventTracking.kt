package fxc.dev.fox_tracking.facebook

import android.app.Application
import android.content.Context
import android.os.Bundle
import com.facebook.appevents.AppEventsConstants
import com.facebook.appevents.AppEventsLogger
import fxc.dev.fox_tracking.EventTracking
import fxc.dev.fox_tracking.EventTypeConstants
import fxc.dev.fox_tracking.TrackingActivityLifecycleCallbacks
import fxc.dev.fox_tracking.entity.AdRevenueTracking
import fxc.dev.fox_tracking.entity.PurchaseTracking
import java.util.Currency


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

    init {
        application.registerActivityLifecycleCallbacks(activityLifecycleCallbacks)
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
    }

    override fun logAdRevenueEvent(adRevenueTracking: AdRevenueTracking) {
        val params = Bundle()
        params.putString("ad_network", adRevenueTracking.network)
        getLogger().logPurchase(
            adRevenueTracking.revenue.toBigDecimal(),
            Currency.getInstance(adRevenueTracking.currencyCode),
            params
        )
    }

    override fun logCustomEvent(event: Bundle) {
        val firebaseBundle = event.getString(EventTypeConstants.FACEBOOK)
        if (firebaseBundle?.isNotEmpty() == true) {
            getLogger().logEvent(firebaseBundle)
        }
    }

    private fun getLogger(): AppEventsLogger {
        return if (activityLifecycleCallbacks.currentActivity?.get() != null) {
            AppEventsLogger.newLogger(activityLifecycleCallbacks.currentActivity!!.get() as Context)
        } else {
            appLogger
        }
    }
}
