package fxc.dev.app.widgets.dialog

import android.app.Dialog
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.core.app.ActivityCompat.finishAffinity
import androidx.core.graphics.drawable.toDrawable
import com.google.android.gms.ads.nativead.NativeAd
import fxc.dev.app.databinding.DialogExitBinding
import fxc.dev.app.extensions.gone
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.visible
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.utils.AdsConstants
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.app.utils.applyNativeInAppAdLayout
import fxc.dev.app.utils.resolveInAppFallbackLayoutRes
import fxc.dev.common.Fox
import fxc.dev.common.premium
import fxc.dev.ads_debug_kit.AdsDebugLogFormat.Tag as AdDebugTags
import fxc.dev.fox_ads.ads
import timber.log.Timber
import kotlin.system.exitProcess

class ExitDialog(private val activity: ComponentActivity) : Dialog(activity) {
    private lateinit var binding: DialogExitBinding

    private var lastTimeLoadNativeAd = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DialogExitBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setCanceledOnTouchOutside(false)
        setCancelable(false)
        initView()
        initListener()
    }

    override fun onStart() {
        super.onStart()
        if (!Fox.premium.isSubscribed() && !Fox.premium.isSubscribedAds()) {
            loadNativeAd(NativeAdIdUtils.hasMediaId)
            binding.viewNativeAd.visible()
        } else {
            binding.viewNativeAd.gone()
        }

        binding.btnExit.isSelected = true
        binding.btnCancel.isSelected = true
    }

    private fun initView() {
        window?.let { window ->
            window.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            window.setGravity(Gravity.CENTER)
            window.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
            window.decorView.setPadding(0, 0, 0, 0)
        }
    }

    private fun initListener() {
        binding.btnCancel.safeClickListener {
            dismiss()
        }

        binding.btnExit.safeClickListener {
            finishAffinity(activity)
            exitProcess(0)
        }
    }

    private fun loadNativeAd(@StringRes adId: Int) {
        if (System.currentTimeMillis() - lastTimeLoadNativeAd <= AdsConstants.TIME_INTERVAL_LOAD_NATIVE_AD.inWholeMilliseconds) return

        val preloadNativeAd = Fox.ads.consumePreloadNativeAdOrLast(adId)

        if (preloadNativeAd != null) {
            preparePopulateNativeAdView(preloadNativeAd)
        } else {
            Fox.ads.refreshNativeAd(
                adId = adId,
                onAdLoaded = {
                    preparePopulateNativeAdView(it)
                },
                onAdFailed = {
                    if (!binding.viewNativeAd.hasNativeAd()) {
                        showNativeInAppAd()
                    }
                },
                admobOnlyAdId = NativeAdIdUtils.hasMediaAdmobOnlyId
            )
        }
    }

    private fun preparePopulateNativeAdView(nativeAd: NativeAd) {
        lastTimeLoadNativeAd = System.currentTimeMillis()
        Timber.tag(AdDebugTags.NATIVE).d("event=single_populate_native host=${this::class.java.simpleName} adapter=${nativeAd.responseInfo?.loadedAdapterResponseInfo?.adSourceName}")
        binding.viewNativeAd.populate(nativeAd)
    }

    private fun showNativeInAppAd() {
        Timber.tag(AdDebugTags.NATIVE).d("event=single_in_app_fallback_show host=${this::class.java.simpleName}")
        val inAppAdView = layoutInflater.inflate(
            binding.viewNativeAd.resolveInAppFallbackLayoutRes(),
            binding.viewNativeAd,
            false
        )
        inAppAdView.applyNativeInAppAdLayout()
        inAppAdView.setOnClickListener {
            (activity as? BaseActivity<*, *>)?.showSaleOffInApp()
        }
        binding.viewNativeAd.populateCustomAd(inAppAdView)
    }
}
