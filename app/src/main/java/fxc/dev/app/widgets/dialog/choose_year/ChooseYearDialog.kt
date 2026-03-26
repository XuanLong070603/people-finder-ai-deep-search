package fxc.dev.app.widgets.dialog.choose_year

import android.content.Context
import android.graphics.Color
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import androidx.annotation.StyleRes
import androidx.appcompat.app.AlertDialog
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import fxc.dev.app.R
import fxc.dev.app.databinding.DialogChooseYearBinding
import fxc.dev.app.extensions.safeClickListener
import java.util.Calendar

class ChooseYearDialog(
    context: Context,
    @StyleRes theme: Int = R.style.CustomBottomSheetDialogTheme
) : BottomSheetDialog(context, theme) {
    private val binding = DialogChooseYearBinding.inflate(LayoutInflater.from(context))

    private val chooseYearAdapter by lazy(LazyThreadSafetyMode.NONE) {
        ChooseYearAdapter(::onItemClick)
    }

    private var onYearSelected: ((String) -> Unit)? = null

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
        binding.rvYear.run {
            setHasFixedSize(true)
            adapter = chooseYearAdapter
            itemAnimator = null
        }
    }

    private fun initListener() {
        binding.btnClose.safeClickListener {
            safeDismiss()
        }

        val currentYear = Calendar.getInstance().get(Calendar.YEAR)

        val list = mutableListOf<String>().apply {
            add(context.getString(R.string.other_years))
            addAll((1990..currentYear).map { it.toString() })
        }

        chooseYearAdapter.submitList(list)
    }

    private fun onItemClick(item: String) {
        if (item == context.getString(R.string.other_years)) {
            showInputYearDialog()
        } else {
            onYearSelected?.invoke(item)
            safeDismiss()
        }
    }

    private fun showInputYearDialog() {
        val editText = EditText(context).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setPadding(50, 40, 50, 40)
        }

        val currentYear = Calendar.getInstance().get(Calendar.YEAR)

        val dialog = AlertDialog.Builder(context)
            .setView(editText)
            .setPositiveButton(android.R.string.ok) { dialog, _ ->
                val input = editText.text.toString()
                val year = input.toIntOrNull()

                when {
                    input.isBlank() -> {
                        editText.error = context.getString(R.string.required)
                    }

                    year == null -> {
                        editText.error = context.getString(R.string.invalid_number)
                    }

                    year !in 1500..currentYear -> {
                        editText.error =
                            context.getString(R.string.error_year_range, 1500, currentYear)
                    }

                    else -> {
                        onYearSelected?.invoke(year.toString())
                        dialog.dismiss()
                        safeDismiss()
                    }
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()

        dialog.getButton(BUTTON_POSITIVE)
            ?.setTextColor(context.getColor(R.color.colorPrimary))
        dialog.getButton(BUTTON_NEGATIVE)
            ?.setTextColor(Color.BLACK)
    }

    fun setOnYearSelectedListener(listener: (String) -> Unit) {
        onYearSelected = listener
    }

    fun safeDismiss() {
        if (isShowing) dismiss()
    }

}
