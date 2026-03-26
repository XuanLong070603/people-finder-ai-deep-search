package fxc.dev.fox_ads.nativeAd.native2FAd

enum class NativeAdStatusType {
    LOADED,
    SHOWED,
    FAILED
}

data class NativeAdStatus(
    val statusCounts: Map<NativeAdStatusType, Int> = emptyMap(),
    val lastStatus: NativeAdStatusType? = null
) {
    fun getCount(type: NativeAdStatusType): Int = statusCounts[type] ?: 0

    fun increment(
        type: NativeAdStatusType,
        lastStatusOverride: NativeAdStatusType? = type
    ): NativeAdStatus {
        val newCounts = statusCounts.toMutableMap()
        newCounts[type] = (newCounts[type] ?: 0) + 1
        return copy(statusCounts = newCounts, lastStatus = lastStatusOverride)
    }
}
