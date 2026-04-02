package fxc.dev.app.ui.base

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import fxc.dev.common.Fox
import fxc.dev.common.premium
import fxc.dev.fox_ads.ads
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
open class BaseViewModel
@Inject
constructor() : ViewModel() {
    val isSubscribed: Boolean
        get() = Fox.premium.isSubscribed()

    val hasPurchased by lazy {
        Fox.premium.getSubscribedStateFlow()
    }

    val isSubscribedAds: Boolean
        get() = Fox.premium.isSubscribedAds()

    val nativeAdsFlow by lazy {
        Fox.ads.nativeAdUtils.nativeAdsFlow
    }

    private val _hasSensor = MutableStateFlow(false)
    val hasSensor = _hasSensor.asStateFlow()

    fun setHasSensor(hasSensor: Boolean) {
        _hasSensor.value = hasSensor
    }
}
