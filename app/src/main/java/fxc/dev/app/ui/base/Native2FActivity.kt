package fxc.dev.app.ui.base

import android.os.Bundle
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import androidx.viewbinding.ViewBinding
import com.google.android.gms.ads.nativead.NativeAd
import fxc.dev.app.extensions.showShortToast
import fxc.dev.app.utils.AppPref
import fxc.dev.common.Fox
import fxc.dev.fox_ads.ads
import fxc.dev.fox_ads.nativeAd.view.ViewNativeAd

abstract class Native2FActivity<B : ViewBinding, T : BaseViewModel> : BaseActivity<B, T>() {

    abstract val adIdNormal: Int

    abstract fun getNativeAdContainer(): ViewNativeAd

    abstract fun shouldShowNativeAd(): Boolean

    open val adIdHigh: Int? = null

    open val adIdMid: Int? = null

    var isNeedRefreshAd = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.hasPurchased.asLiveData().observe(this) {
            getNativeAdContainer().isVisible =
                !it && shouldShowNativeAd() && !viewModel.isSubscribedAds
        }
    }

    override fun onResume() {
        super.onResume()
        if (isNeedRefreshAd) {
            isNeedRefreshAd = false
            configNativeAd()
        }
    }

    override fun onStop() {
        super.onStop()
        isNeedRefreshAd = true
    }

    private fun configNativeAd() {
        val loadNativeCallback = {
            if (!viewModel.isSubscribed && shouldShowNativeAd()) {
                val nativeAd = getAvailableNativeAd()
                if (nativeAd != null) {
                    getNativeAdContainer().populate(nativeAd)
                } else {
                    loadSingleNative(getNativeAdContainer(), adIdNormal)
                }
            }
        }

        loadNativeCallback.invoke()

        startNativeAutoRefreshTimer(loadNativeCallback)
    }

    private fun getAvailableNativeAd(): NativeAd? {
        adIdHigh?.let { id ->
            val tag = resources.getResourceEntryName(id)

            if (Fox.ads.singleNativePreloadAdUtils.isAdAvailable(tag)) {
                toastDebug("Show 2f ad")
                return Fox.ads.singleNativePreloadAdUtils.getNative2FAd(tag)
            }
        }

        adIdMid?.let { id ->
            val tag = resources.getResourceEntryName(id)

            if (Fox.ads.singleNativePreloadAdUtils.isAdAvailable(tag)) {
                toastDebug("Show mf ad")
                return Fox.ads.singleNativePreloadAdUtils.getNative2FAd(tag)
            }
        }

        adIdNormal.let { id ->
            val tag = resources.getResourceEntryName(id)

            if (Fox.ads.singleNativePreloadAdUtils.isAdAvailable(tag)) {
                toastDebug("Show ap ad")
                return Fox.ads.singleNativePreloadAdUtils.getNative2FAd(tag)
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
