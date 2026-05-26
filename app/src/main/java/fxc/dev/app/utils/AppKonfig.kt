package fxc.dev.app.utils

import com.chibatching.remotekonfig.KonfigModel
import com.chibatching.remotekonfig.konfig
import fxc.dev.app.utils.helper.IapPriceResolver

object AppKonfig : KonfigModel {
    val isShowWeek by konfig("a285_is_show_week", true)
    val isShowMonth by konfig("a285_is_show_month", true)
    val isShowYear by konfig("a285_is_show_year", true)
    val isShowMiniPack by konfig("a285_is_show_year", true)
    val isShowOnetime by konfig("a285_is_show_onetime", true)
    val isShowAdLanguage by konfig("a285_is_show_ad_language", true)
    val isShowAdTheme by konfig("a285_is_show_ad_theme", true)
    val isShowAdIntro by konfig("a285_is_show_ad_intro", true)
    val isShowInterstitialAd by konfig("a285_is_show_interstitial_ad", true)
    val isShowAppOpenAd by konfig("a285_is_show_app_open_ad", true)
    val isShowOpenNativeBackground by konfig("a285_is_show_open_native_background", false)
    val delayShowInternalInterstitial by konfig("a285_delay_show_interval_interstitial", 30000)
    val navigateReinstallingId by konfig("a285_navigate_reinstalling", "")
    val abBilling by konfig("a285_ab_billing", false)
    val iapPriceProfile by konfig(
        "a285_iap_price_profile",
        IapPriceResolver.DEFAULT_IAP_PRICE_PROFILE_JSON
    )

    //    in-app new
    val isShowInappFreeTrial by konfig("a285_is_show_inapp_free_trial", false)
}
