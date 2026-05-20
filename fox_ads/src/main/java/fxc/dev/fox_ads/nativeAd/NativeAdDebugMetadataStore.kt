package fxc.dev.fox_ads.nativeAd

import com.google.android.gms.ads.nativead.NativeAd
import java.util.WeakHashMap

object NativeAdDebugMetadataStore {
    private val metadataMap = WeakHashMap<NativeAd, NativeAdDebugMetadata>()

    @Synchronized
    fun record(nativeAd: NativeAd, placement: String, adUnitId: String) {
        metadataMap[nativeAd] = NativeAdDebugMetadata(placement, adUnitId)
    }

    @Synchronized
    fun get(nativeAd: NativeAd): NativeAdDebugMetadata? = metadataMap[nativeAd]
}

data class NativeAdDebugMetadata(
    val placement: String,
    val adUnitId: String
)
