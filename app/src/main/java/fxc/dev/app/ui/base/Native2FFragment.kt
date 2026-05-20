package fxc.dev.app.ui.base

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import androidx.viewbinding.ViewBinding
import com.google.android.gms.ads.nativead.NativeAd
import fxc.dev.app.extensions.showShortToast
import fxc.dev.app.utils.AppPref
import fxc.dev.common.Fox
import fxc.dev.fox_ads.ads
import fxc.dev.fox_ads.nativeAd.view.ViewNativeAd

abstract class Native2FFragment<B : ViewBinding, T : BaseViewModel> : BaseFragment<B, T>() {

    abstract val adIdNormal: Int

    abstract fun getNativeAdContainer(): ViewNativeAd

    open val adIdHigh: Int? = null
    open val adIdMid: Int? = null
    open val isNativeFull: Boolean = false

    private var isFirstResume = true

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel.hasPurchased.asLiveData().observe(viewLifecycleOwner) { isSubscribed ->
            getNativeAdContainer().isVisible = !isSubscribed && !viewModel.isSubscribedAds
        }
        configNativeAd()
    }

    override fun onResume() {
        super.onResume()
        configNativeAd()
    }

    private fun configNativeAd() {
        if (isFirstResume) {
            isFirstResume = false
            return
        }

        val loadNativeCallback = {
            if (!viewModel.isSubscribed) {
                val nativeAd = getAvailableNativeAd()
                if (nativeAd != null) {
                    getNativeAdContainer().populate(nativeAd)
                } else {
                    loadSingleNative(
                        getNativeAdContainer(),
                        adIdNormal,
                        isNativeFull = isNativeFull
                    )
                }
            }
        }

        loadNativeCallback.invoke()

        startNativeAutoRefreshTimer(loadNativeCallback)
    }

    private fun getAvailableNativeAd(): NativeAd? {
        adIdHigh?.let { id ->
            val tag = resources.getResourceEntryName(id)

            if (Fox.ads.isNative2FAvailable(tag)) {
                toastDebug("Show 2f ad")
                return Fox.ads.getNative2FAd(tag)
            }
        }

        adIdMid?.let { id ->
            val tag = resources.getResourceEntryName(id)

            if (Fox.ads.isNative2FAvailable(tag)) {
                toastDebug("Show mf ad")
                return Fox.ads.getNative2FAd(tag)
            }
        }

        adIdNormal.let { id ->
            val tag = resources.getResourceEntryName(id)

            if (Fox.ads.isNative2FAvailable(tag)) {
                toastDebug("Show ap ad")
                return Fox.ads.getNative2FAd(tag)
            }
        }

        return null
    }

    private fun toastDebug(string: String) {
        if (AppPref.debugToast2F) {
            showShortToast(string)
        }
    }

}
