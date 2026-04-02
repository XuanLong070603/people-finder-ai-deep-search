package fxc.dev.app.utils

import fxc.dev.fox_tracking.adjust.IAdjustTokenConstants

object AdjustTokenConstants : IAdjustTokenConstants {
    // Key Adjust Token
    override val ADJUST_TOKEN = "lx0ft226c6io"

    // Key tracking billing event
    override val PURCHASE_KEY = ""
    override val RESTORE_PURCHASE_KEY = ""

    // Key tracking ads event
    override val AD_REVENUE = ""
    override val BANNER_AD_CLICK = ""
    override val BANNER_AD_IMPRESSION = ""
    override val INTER_AD_CLICK = ""
    override val INTER_AD_IMPRESSION = ""
    override val NATIVE_AD_CLICK = ""
    override val NATIVE_AD_IMPRESSION = ""
    override val OPEN_AD_CLICK = ""
    override val OPEN_AD_IMPRESSION = ""
    override val REWARDED_AD_CLICK = ""
    override val REWARDED_AD_IMPRESSION = ""

    // Key tracking in app event
    override val WEEKLY_PURCHASED_KEY = "26yf49"
    override val MONTHLY_PURCHASED_KEY = ""
    override val YEARLY_PURCHASED_KEY = "tcmzve"
    override val ONETIME_PURCHASED_KEY = ""

    // Key custom event
    override val FIRST_OPEN_ADJUST_KEY = ""
    override val SALE_OFF_PURCHASED_KEY = "6pb2sg"
    const val MINIPACK_PURCHASED_KEY = "7c2jai"
}
