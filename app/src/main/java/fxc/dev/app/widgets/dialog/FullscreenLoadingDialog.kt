package fxc.dev.app.widgets.dialog

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import androidx.core.graphics.drawable.toDrawable
import fxc.dev.app.R

class FullscreenLoadingDialog(
    context: Context,
) : Dialog(context) {
    private var closeButton: ImageButton? = null
    private val handler = Handler(Looper.getMainLooper())

    init {
        setContentView(R.layout.dialog_fullscreen_loading)
        window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        setCanceledOnTouchOutside(false)
        setCancelable(false)
        closeButton = findViewById(R.id.btnClose)
        closeButton?.setOnClickListener {
            dismiss()
        }
        handler.postDelayed({
            closeButton?.visibility = View.VISIBLE
        }, 10_000)
    }

    override fun dismiss() {
        super.dismiss()
        handler.removeCallbacksAndMessages(null)
    }

}
