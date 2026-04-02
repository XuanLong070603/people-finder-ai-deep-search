package fxc.dev.common

import fxc.dev.common.premium.PremiumManager
import fxc.dev.common.timeAccess.TimeAccessManager

object Fox

val Fox.premium: PremiumManager
    get() = PremiumManager.INSTANCE

val Fox.timeAccess: TimeAccessManager
    get() = TimeAccessManager.INSTANCE
