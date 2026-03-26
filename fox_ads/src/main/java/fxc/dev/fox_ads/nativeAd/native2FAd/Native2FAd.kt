package fxc.dev.fox_ads.nativeAd.native2FAd

import com.google.android.gms.ads.nativead.NativeAd

data class Native2FAd(
    val tagName: String,
    val type: Native2FType,
    val adId: String,
    var ad: NativeAd? = null,
    var autoReload: Boolean = false
)


