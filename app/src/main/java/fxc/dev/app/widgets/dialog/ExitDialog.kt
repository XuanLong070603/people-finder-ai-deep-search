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
import fxc.dev.app.utils.AdsConstants
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.common.Fox
import fxc.dev.common.premium
import fxc.dev.fox_ads.ads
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

        val preloadNativeAd = Fox.ads.getPreloadNativeAdById(adId)

        if (preloadNativeAd != null) {
            preparePopulateNativeAdView(preloadNativeAd)
        } else {
            Fox.ads.preloadNativeAd(adId, onAdLoaded = {
                preparePopulateNativeAdView(it)
            })
        }
    }

    private fun preparePopulateNativeAdView(nativeAd: NativeAd) {
        lastTimeLoadNativeAd = System.currentTimeMillis()
        binding.viewNativeAd.populate(nativeAd)
    }
}
