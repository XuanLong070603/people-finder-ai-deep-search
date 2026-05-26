package fxc.dev.app.ui.base

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import androidx.viewbinding.ViewBinding
import com.google.android.gms.ads.nativead.NativeAd
import fxc.dev.common.Fox
import fxc.dev.fox_ads.ads
import fxc.dev.fox_ads.nativeAd.view.ViewNativeAd

abstract class MultiNative2FFragment<B : ViewBinding, T : BaseViewModel> : BaseFragment<B, T>() {

    abstract val adConfigs: List<AdConfig>

    abstract fun getNativeAdContainer(): ViewNativeAd

    abstract fun shouldShowNativeAd(): Boolean

    private var pos: Int? = null

    override fun onResume() {
        super.onResume()
        pos?.let { configNativeAd(it) }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel.hasPurchased.asLiveData().observe(viewLifecycleOwner) { isSubscribed ->
            getNativeAdContainer().isVisible = !isSubscribed && shouldShowNativeAd() && !viewModel.isSubscribedAds
        }
    }

    fun configNativeAd(position: Int) {
        if (pos == null) {
            pos = position
            return
        }

        val loadNativeCallback = {
            if (!viewModel.isSubscribed && shouldShowNativeAd()) {
                if (position in adConfigs.indices) {
                    val config = adConfigs[position]

                    val nativeAd = getAvailableNativeAd(config)
                    if (nativeAd != null) {
                        getNativeAdContainer().populate(nativeAd)
                    } else {
                        loadSingleNative(getNativeAdContainer(), config.adIdNormal)
                    }
                }
            }
        }

        loadNativeCallback.invoke()

        startNativeAutoRefreshTimer(loadNativeCallback)
    }

    private fun getAvailableNativeAd(config: AdConfig): NativeAd? {
        config.adIdHigh?.let { id ->
            val tag = resources.getResourceEntryName(id)

            if (Fox.ads.isNative2FAvailable(tag)) {
                return Fox.ads.getNative2FAd(tag)
            }
        }

        config.adIdMid?.let { id ->
            val tag = resources.getResourceEntryName(id)

            if (Fox.ads.isNative2FAvailable(tag)) {
                return Fox.ads.getNative2FAd(tag)
            }
        }

        config.adIdNormal.let { id ->
            val tag = resources.getResourceEntryName(id)

            if (Fox.ads.isNative2FAvailable(tag)) {
                return Fox.ads.getNative2FAd(tag)
            }
        }

        return null
    }

    data class AdConfig(
        val adIdNormal: Int,
        val adIdHigh: Int? = null,
        val adIdMid: Int? = null
    )
}
