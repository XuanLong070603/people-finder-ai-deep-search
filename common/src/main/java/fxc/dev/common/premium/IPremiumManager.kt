package fxc.dev.common.premium

import kotlinx.coroutines.flow.StateFlow

interface IPremiumManager {
    fun updateUnlockByCodeState(isUnlocked: Boolean)
    fun updateSubscribedState(isSubscribed: Boolean)
    fun updateSubscribeAdsState(isSubscribedAds: Boolean)
    fun isSubscribed(): Boolean
    fun isSubscribedAds(): Boolean
    fun getSubscribedStateFlow(): StateFlow<Boolean>
}
