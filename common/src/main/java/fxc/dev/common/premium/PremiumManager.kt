package fxc.dev.common.premium

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PremiumManager private constructor() : IPremiumManager {
    private val subscribedStateTrigger = MutableStateFlow(value = isSubscribed())

    override fun updateUnlockByCodeState(isUnlocked: Boolean) {
        PremiumPrefs.isUnlockByCode = isUnlocked
        subscribedStateTrigger.tryEmit(isSubscribed())
    }

    override fun updateSubscribedState(isSubscribed: Boolean) {
        PremiumPrefs.isSubscribed = isSubscribed
        subscribedStateTrigger.tryEmit(isSubscribed())
    }

    override fun updateSubscribeAdsState(isSubscribedAds: Boolean) {
        PremiumPrefs.isSubscribeAds = isSubscribedAds
    }

    override fun isSubscribed(): Boolean {
        return PremiumPrefs.isSubscribed || PremiumPrefs.isUnlockByCode
    }

    override fun isSubscribedAds(): Boolean {
        return PremiumPrefs.isSubscribeAds
    }

    override fun getSubscribedStateFlow(): StateFlow<Boolean> {
        return subscribedStateTrigger.asStateFlow()
    }

    companion object {
        val INSTANCE: PremiumManager by lazy { PremiumManager() }
    }
}
