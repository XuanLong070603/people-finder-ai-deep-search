package fxc.dev.app.widgets.dialog.grade_coin

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import androidx.annotation.StyleRes
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import fxc.dev.app.R
import fxc.dev.app.databinding.DialogGradeCoinBinding
import fxc.dev.app.extensions.safeClickListener

class GradeCoinDialog(
    context: Context,
    @StyleRes theme: Int = R.style.CustomBottomSheetDialogTheme
) : BottomSheetDialog(context, theme) {
    private val binding = DialogGradeCoinBinding.inflate(LayoutInflater.from(context))

    private val gradeCoinAdapter by lazy(LazyThreadSafetyMode.NONE) {
        GradeCoinAdapter(::onItemClick)
    }

    private var onGradeSelected: ((GradeCoin) -> Unit)? = null

    init {
        setContentView(binding.root)

        val bottomSheet = findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
        bottomSheet?.let {
            val behavior = BottomSheetBehavior.from(it)
            behavior.isDraggable = false
            behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }

        setCanceledOnTouchOutside(false)
        initView()
        initListener()
    }

    private fun initView() {
        binding.rvGrade.run {
            setHasFixedSize(true)
            adapter = gradeCoinAdapter
            itemAnimator = null
        }
    }

    private fun initListener() {
        binding.btnClose.safeClickListener {
            safeDismiss()
        }

        gradeCoinAdapter.submitList(GradeCoin.entries.dropLast(1))
    }

    private fun onItemClick(item: GradeCoin) {
        onGradeSelected?.invoke(item)
    }

    fun setOnGradeSelectedListener(listener: (GradeCoin) -> Unit) {
        onGradeSelected = listener
    }

    fun safeDismiss() {
        if (isShowing) dismiss()
    }

}
