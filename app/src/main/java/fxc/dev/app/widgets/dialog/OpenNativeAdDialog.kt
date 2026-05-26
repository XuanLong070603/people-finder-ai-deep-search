package fxc.dev.app.widgets.dialog

import android.app.Dialog
import android.graphics.Color
import android.os.Build
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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
        initWindow()
        populateNativeAd()
        initListeners()
    }

    private fun initWindow() {
        window?.let { window ->
            WindowCompat.setDecorFitsSystemWindows(window, false)

            val decorView = window.decorView
            ViewCompat.setOnApplyWindowInsetsListener(decorView) { _, insets ->
                val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                binding.root.setPadding(
                    systemBars.left,
                    0,
                    systemBars.right,
                    systemBars.bottom
                )
                insets
            }
            ViewCompat.requestApplyInsets(decorView)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }

            val controller = WindowInsetsControllerCompat(window, window.decorView)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false

            window.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            window.setGravity(Gravity.CENTER)
            window.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
            window.decorView.setPadding(0, 0, 0, 0)
        }
    }

    private fun populateNativeAd() {
        NativeAdDebugMetadataStore.get(nativeAd)?.let { metadata ->
            Timber.tag(AdDebugTags.NATIVE).d("${AdsLog.MARKER} event=${AdsLog.Event.POPULATE} unit=${AdsLog.Unit.NATIVE} placement=${metadata.placement} adUnit=${metadata.adUnitId} screen=open_native_background network=${nativeAd.responseInfo?.loadedAdapterResponseInfo?.adSourceName}")
            Timber.tag(AdDebugTags.NATIVE).d("${AdsLog.MARKER} event=${AdsLog.Event.SHOW_START} unit=${AdsLog.Unit.NATIVE} placement=${metadata.placement} adUnit=${metadata.adUnitId} screen=open_native_background")
        }
        NativeAdCalculator.populateNativeAdView(nativeAd, binding.nativeView)
        nativeAd.icon?.drawable?.let(binding.adAppIcon::setImageDrawable)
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
