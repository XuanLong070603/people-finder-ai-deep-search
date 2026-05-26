package fxc.dev.app.utils

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.annotation.LayoutRes
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.updateLayoutParams
import fxc.dev.app.R
import fxc.dev.app.databinding.LayoutNativeInAppAdBinding
import fxc.dev.fox_ads.nativeAd.view.ViewNativeAd

fun ViewNativeAd.resolveInAppFallbackLayoutRes(
    @LayoutRes defaultLayoutRes: Int = R.layout.layout_native_in_app_ad
): Int {
    return inAppFallbackLayoutRes.takeIf { it != 0 } ?: defaultLayoutRes
}

fun LayoutNativeInAppAdBinding.applyNativeInAppAdLayout(isNativeFull: Boolean = false) {
    root.applyNativeInAppAdLayout(isNativeFull)
}

fun View.applyNativeInAppAdLayout(isNativeFull: Boolean = false) {
    val isLtr = resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_LTR
    findViewById<ImageView>(R.id.ivBackground)?.scaleX = if (isLtr) 1f else -1f

    if (!isNativeFull) return

    layoutParams = FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT
    )
    findViewById<View>(R.id.ivAppIcon)?.updateLayoutParams<ConstraintLayout.LayoutParams> {
        topMargin = resources.getDimensionPixelSize(R.dimen.dimen_92)
    }
}
