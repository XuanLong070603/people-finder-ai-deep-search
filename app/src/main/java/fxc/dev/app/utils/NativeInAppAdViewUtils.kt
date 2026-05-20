package fxc.dev.app.utils

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.updateLayoutParams
import fxc.dev.app.R
import fxc.dev.app.databinding.LayoutNativeInAppAdBinding

fun LayoutNativeInAppAdBinding.applyNativeInAppAdLayout(isNativeFull: Boolean = false) {
    val isLtr = root.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_LTR
    ivBackground.scaleX = if (isLtr) 1f else -1f

    if (!isNativeFull) return

    root.layoutParams = FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT
    )
    ivAppIcon.updateLayoutParams<ConstraintLayout.LayoutParams> {
        topMargin = root.resources.getDimensionPixelSize(R.dimen.dimen_92)
    }
}
