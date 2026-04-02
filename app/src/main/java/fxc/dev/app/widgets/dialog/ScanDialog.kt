package fxc.dev.app.widgets.dialog

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import androidx.annotation.StyleRes
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import fxc.dev.app.R
import fxc.dev.app.databinding.DialogScanBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.main.MainActivity
import fxc.dev.app.ui.scan.ScanObject

class ScanDialog(
    private val context: Context,
    @StyleRes theme: Int = R.style.CustomBottomSheetDialogTheme
) :
    BottomSheetDialog(context, theme) {
    private val binding = DialogScanBinding.inflate(LayoutInflater.from(context))

    init {
        setContentView(binding.root)

        val bottomSheet = findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
        bottomSheet?.let {
            val behavior = BottomSheetBehavior.from(it)
            behavior.isDraggable = false
            behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
        setCanceledOnTouchOutside(true)
        initView()
        initListener()
    }

    private fun initView() {

    }

    private fun initListener() {
        binding.btnScanCoin.safeClickListener {
            (context as? MainActivity)?.checkPermissionScan(ScanObject.COIN)
            safeDismiss()
        }

        binding.btnMetalDetector.safeClickListener {
            (context as? MainActivity)?.goToMetalDetector()
            safeDismiss()
        }

        binding.btnScanStamp.safeClickListener {
            (context as? MainActivity)?.checkPermissionScan(ScanObject.STAMP)
            safeDismiss()
        }

        binding.btnScanEverything.safeClickListener {
            (context as? MainActivity)?.checkPermissionScan(ScanObject.EVERYTHING)
            safeDismiss()
        }
    }

    fun safeDismiss() {
        if (isShowing) dismiss()
    }
}


