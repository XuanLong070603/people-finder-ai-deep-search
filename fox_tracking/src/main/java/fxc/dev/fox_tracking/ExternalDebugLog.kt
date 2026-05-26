package fxc.dev.fox_tracking

import fxc.dev.ads_debug_kit.AdsDebugLogFormat as AdsLog
import fxc.dev.ads_debug_kit.AdsDebugLogFormat.Tag as AdDebugTags
import timber.log.Timber

// DO NOT MODIFY this Timber format unless maintaining AndroidAdsDebugKit parser.
// DebugKit reads these external_debug Timber lines to show provider tracking status.
internal fun logExternalDebugTimber(
    provider: String,
    event: String,
    status: String,
    message: String? = null
) {
    val cleanMessage = message
        ?.replace(Regex("\\s+"), "_")
        ?.take(MAX_MESSAGE_LENGTH)
    val suffix = cleanMessage?.let { " message=$it" }.orEmpty()
    Timber.tag(AdDebugTags.EXTERNAL)
        .d("${AdsLog.EXTERNAL_MARKER} provider=$provider event=$event status=$status$suffix")
}

// DO NOT MODIFY this Timber tag. DebugKit shows this message as raw text in Externals.
internal fun logExternalRawTimber(message: String) {
    Timber.tag(AdDebugTags.EXTERNAL).d(message)
}

internal object ExternalDebugProvider {
    const val ADJUST = "adjust"
    const val FACEBOOK = "facebook"
    const val TIKTOK = "tiktok"
}

internal object ExternalDebugEvent {
    const val INIT = "init"
    const val AD_REVENUE = "ad_revenue"
    const val PURCHASE = "purchase"
    const val CUSTOM = "custom"
}

private const val MAX_MESSAGE_LENGTH = 160
