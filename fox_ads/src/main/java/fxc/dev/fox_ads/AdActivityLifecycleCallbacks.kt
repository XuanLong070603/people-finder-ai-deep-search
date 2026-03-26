package fxc.dev.fox_ads

import android.app.Activity
import android.app.Application
import android.os.Bundle
import timber.log.Timber

class AdActivityLifecycleCallbacks : Application.ActivityLifecycleCallbacks {
    var currentActivity: Activity? = null

    override fun onActivityCreated(
        activity: Activity,
        bundle: Bundle?,
    ) {
    }

    override fun onActivityStarted(activity: Activity) {
        Timber.Forest.d("onActivityStarted: $activity")
        currentActivity = activity
    }

    override fun onActivityResumed(activity: Activity) {
    }

    override fun onActivityPaused(activity: Activity) {
    }

    override fun onActivityStopped(activity: Activity) {
        Timber.Forest.d("onActivityStopped: $activity")
    }

    override fun onActivitySaveInstanceState(
        activity: Activity,
        bundle: Bundle,
    ) {
    }

    override fun onActivityDestroyed(activity: Activity) {
        Timber.Forest.d("onActivityDestroyed: $activity")
        currentActivity = null
    }
}
