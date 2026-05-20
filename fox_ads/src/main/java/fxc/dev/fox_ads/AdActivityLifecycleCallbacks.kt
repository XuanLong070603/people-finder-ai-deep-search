package fxc.dev.fox_ads

import android.app.Activity
import android.app.Application
import android.os.Bundle
import fxc.dev.ads_debug_kit.AdsDebugLogFormat.Tag as AdDebugTags
import timber.log.Timber

class AdActivityLifecycleCallbacks : Application.ActivityLifecycleCallbacks {
    var currentActivity: Activity? = null

    override fun onActivityCreated(
        activity: Activity,
        bundle: Bundle?,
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
        bundle: Bundle,
    ) {
    }

    override fun onActivityDestroyed(activity: Activity) {
        Timber.tag(AdDebugTags.LIFECYCLE).d("event=activity_destroyed activity=${activity::class.java.name}")
        currentActivity = null
    }
}
