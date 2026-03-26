package fxc.dev.fox_ads.nativeAd.native2FAd

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

enum class Native2FType(val delayAfterLoad: Duration = 0.seconds) {
    NATIVE_2F(0.5.seconds),
    NATIVE_MF(1.seconds),
    NATIVE_ALL_PRICE
}
