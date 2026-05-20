package fxc.dev.app.utils

import android.content.res.Resources
import fxc.dev.app.MainApplication
import fxc.dev.app.R
import fxc.dev.fox_ads.constants.AbstractAdsConstants
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

object AdsConstants : AbstractAdsConstants() {
    private val resources: Resources
        get() = MainApplication.instance.resources

    val TIME_INTERVAL_LOAD_NATIVE_AD: Duration = 5.seconds

    override val ADMOB_NATIVE_NO_MEDIA_VIEW_ID = resources.getString(R.string.ads_native_no_media_view_id)
    override val ADMOB_NATIVE_HAS_MEDIA_VIEW_ID = resources.getString(R.string.ads_native_has_media_view_id)
    override val ADMOB_INTERSTITIAL_ID = resources.getString(R.string.ads_interstitial_id)
    override val ADMOB_BACKWARD_INTERSTITIAL_ID = resources.getString(R.string.ads_interstitial_backward_id)
    override val ADMOB_INTERSTITIAL_OPEN_ID = resources.getString(R.string.ads_interstitial_open_id)
    override val ADMOB_INTERSTITIAL_BACKGROUND_ID = resources.getString(R.string.ads_interstitial_background_id)
    override val ADMOB_INTERSTITIAL_OPEN_HIGH_ID = resources.getString(R.string.ads_interstitial_open_2F_id)
    override val ADMOB_INTERSTITIAL_OPEN_MEDIUM_ID = resources.getString(R.string.ads_interstitial_open_MF_id)
    override val ADMOB_INTERSTITIAL_ADMOB_ONLY_ID = resources.getString(R.string.ads_interstitial_admob_only_id)
    override val ADMOB_REWARDED_ID = resources.getString(R.string.ads_rewarded_id)
    override val ADMOB_REWARDED_ADMOB_ONLY_ID = resources.getString(R.string.ads_rewarded_admob_only_id)
}
