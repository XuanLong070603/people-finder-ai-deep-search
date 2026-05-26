package fxc.dev.fox_ads

import android.content.Context
import androidx.annotation.StringRes
import fxc.dev.ads_debug_kit.AdIdRequestRole
import fxc.dev.ads_debug_kit.AdsDebugKit

internal object AdsDebugBridge {
    fun resolveAdUnitId(
        placement: String,
        primaryAdUnitId: String,
        admobOnlyAdUnitId: String? = null,
        role: AdIdRequestRole = AdIdRequestRole.PRIMARY
    ): String {
        if (!AdsDebugKit.isInitialized()) return primaryAdUnitId
        return AdsDebugKit.resolveAdUnitId(
            placement = placement,
            primaryAdUnitId = primaryAdUnitId,
            admobOnlyAdUnitId = admobOnlyAdUnitId,
            role = role
        )
    }

    fun placementName(context: Context, @StringRes adId: Int): String {
        return runCatching { context.resources.getResourceEntryName(adId) }.getOrDefault(adId.toString())
    }
}
