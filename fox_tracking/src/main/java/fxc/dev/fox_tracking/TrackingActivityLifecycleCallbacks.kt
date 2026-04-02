package fxc.dev.fox_tracking

import android.app.Activity
import android.app.Application
import android.os.Bundle
import timber.log.Timber
import java.lang.ref.WeakReference

class TrackingActivityLifecycleCallbacks : Application.ActivityLifecycleCallbacks {
    var currentActivity: WeakReference<Activity>? = null

    override fun onActivityCreated(
        activity: Activity,
        bundle: Bundle?
    ) {
    }

    override fun onActivityStarted(activity: Activity) {
        Timber.d("onActivityStarted: $activity")
        currentActivity = WeakReference(activity)
    }

    override fun onActivityResumed(activity: Activity) {
    }

    override fun onActivityPaused(activity: Activity) {
    }

    override fun onActivityStopped(activity: Activity) {
        Timber.d("onActivityStopped: $activity")
    }

    override fun onActivitySaveInstanceState(
        activity: Activity,
        bundle: Bundle
    ) {
    }

    override fun onActivityDestroyed(activity: Activity) {
        Timber.d("onActivityDestroyed: $activity")
        currentActivity = null
    }
}
