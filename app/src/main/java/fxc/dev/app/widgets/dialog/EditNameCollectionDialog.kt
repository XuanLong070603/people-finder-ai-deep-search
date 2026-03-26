package fxc.dev.app.widgets.dialog

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import androidx.annotation.StyleRes
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import fxc.dev.app.R
import fxc.dev.app.databinding.DialogEditNameCollectionBinding
import fxc.dev.app.extensions.hideSoftKeyboard
import fxc.dev.app.extensions.safeClickListener
import kotlin.let
import kotlin.text.isBlank

class EditNameCollectionDialog(
    private val context: Context,
    private val name: String,
    @StyleRes theme: Int = R.style.CustomBottomSheetDialogTheme
) :
    BottomSheetDialog(context, theme) {
    private val binding = DialogEditNameCollectionBinding.inflate(LayoutInflater.from(context))

    private var onEditName: ((String) -> Unit)? = null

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
        binding.edtName.setText(name)
    }

    private fun initListener() {
        binding.btnClose.safeClickListener {
            safeDismiss()
        }

        binding.btnContinue.safeClickListener {
            val name = binding.edtName.text.toString()
            if (name.isBlank()) {
                binding.edtName.error = context.getString(R.string.input_must_not_be_empty)
                return@safeClickListener
            }
            binding.edtName.setText("")
            onEditName?.invoke(name)
        }
    }

    fun setOnEditNameListener(listener: (String) -> Unit) {
        onEditName = listener
    }

    fun safeDismiss() {
        binding.root.hideSoftKeyboard()
        if (isShowing) dismiss()
    }
}
