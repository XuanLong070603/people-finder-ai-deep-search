package fxc.dev.app.widgets.dialog

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.Window
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.gms.ads.nativead.NativeAd
import fxc.dev.ads_debug_kit.AdsDebugLogFormat as AdsLog
import fxc.dev.ads_debug_kit.AdsDebugLogFormat.Tag as AdDebugTags
import fxc.dev.app.R
import fxc.dev.app.databinding.DialogOpenNativeAdBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.fox_ads.nativeAd.NativeAdCalculator
import fxc.dev.fox_ads.nativeAd.NativeAdDebugMetadataStore
import timber.log.Timber

class OpenNativeAdDialog(
    activity: AppCompatActivity,
    private val nativeAd: NativeAd,
    private val onDismissed: () -> Unit
) : Dialog(activity, R.style.Dialog_Fullscreen) {
    private val binding = DialogOpenNativeAdBinding.inflate(LayoutInflater.from(activity))
    private var hasCompleted = false

    init {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setCancelable(false)
        setContentView(binding.root)
        window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        setupInsets()
        populateNativeAd()
        initListeners()
    }

    private fun setupInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(insets.left, insets.top, insets.right, insets.bottom)
            windowInsets
        }
    }

    private fun populateNativeAd() {
        NativeAdDebugMetadataStore.get(nativeAd)?.let { metadata ->
            Timber.tag(AdDebugTags.NATIVE).d("${AdsLog.MARKER} event=${AdsLog.Event.POPULATE} unit=${AdsLog.Unit.NATIVE} placement=${metadata.placement} adUnit=${metadata.adUnitId} screen=open_native_background network=${nativeAd.responseInfo?.loadedAdapterResponseInfo?.adSourceName}")
            Timber.tag(AdDebugTags.NATIVE).d("${AdsLog.MARKER} event=${AdsLog.Event.SHOW_START} unit=${AdsLog.Unit.NATIVE} placement=${metadata.placement} adUnit=${metadata.adUnitId} screen=open_native_background")
        }
        NativeAdCalculator.populateNativeAdView(nativeAd, binding.nativeView)
        NativeAdDebugMetadataStore.get(nativeAd)?.let { metadata ->
            Timber.tag(AdDebugTags.NATIVE).d("${AdsLog.MARKER} event=${AdsLog.Event.SHOW_SUCCESS} unit=${AdsLog.Unit.NATIVE} placement=${metadata.placement} adUnit=${metadata.adUnitId} screen=open_native_background")
        }
    }

    private fun initListeners() {
        binding.btnContinue.safeClickListener {
            dismiss()
        }
        setOnDismissListener {
            completeOnce()
        }
    }

    override fun show() {
        super.show()
        window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
    }

    private fun completeOnce() {
        if (hasCompleted) return
        hasCompleted = true
        NativeAdDebugMetadataStore.get(nativeAd)?.let { metadata ->
            Timber.tag(AdDebugTags.NATIVE).d("${AdsLog.MARKER} event=${AdsLog.Event.SHOW_DISMISSED} unit=${AdsLog.Unit.NATIVE} placement=${metadata.placement} adUnit=${metadata.adUnitId} screen=open_native_background")
        }
        nativeAd.destroy()
        onDismissed()
    }
}
