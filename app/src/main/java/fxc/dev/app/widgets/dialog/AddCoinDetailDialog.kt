package fxc.dev.app.widgets.dialog

import android.content.Context
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import androidx.annotation.StyleRes
import androidx.appcompat.app.AlertDialog
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import fxc.dev.app.R
import fxc.dev.app.databinding.DialogAddCoinDetailBinding
import fxc.dev.app.extensions.loadCircleImage
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.widgets.dialog.choose_year.ChooseYearDialog
import fxc.dev.app.widgets.dialog.grade_coin.GradeCoin
import fxc.dev.app.widgets.dialog.grade_coin.GradeCoinDialog
import fxc.dev.core.domain.model.coin.CollectionCoin
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.apply
import kotlin.collections.getOrNull
import kotlin.let
import kotlin.text.isBlank
import kotlin.text.matches
import kotlin.text.replace
import kotlin.text.split
import kotlin.text.startsWith
import kotlin.text.substring
import kotlin.text.toDouble
import kotlin.text.toDoubleOrNull
import kotlin.text.trim

class AddCoinDetailDialog(
    private val context: Context,
    private val collectionCoin: CollectionCoin,
    @StyleRes theme: Int = R.style.CustomBottomSheetDialogTheme

) :
    BottomSheetDialog(context, theme) {
    private val binding = DialogAddCoinDetailBinding.inflate(LayoutInflater.from(context))

    private var gradeCoinDialog: GradeCoinDialog? = null

    private var chooseYearDialog: ChooseYearDialog? = null

    private var onAddCoinDetail: ((CollectionCoin) -> Unit)? = null

    private var coin = collectionCoin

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
        binding.imgFront.loadCircleImage(coin.detail.images[0])

        binding.imgReverse.loadCircleImage(coin.detail.images[1])

        binding.tvName.text = coin.title

        binding.tvYear.text = coin.year

        binding.tvPrice.text = coin.pricingReference

        setGrade(GradeCoin.fromAbbrev(coin.gradingLevel))

        val currentDate = LocalDate.now()
        val formattedDate = currentDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))

        binding.tvDate.text = formattedDate
    }

    private fun initListener() {
        binding.btnClose.safeClickListener {
            safeDismiss()
        }

        binding.tvName.safeClickListener {
            showEditTextDialog(
                context = context,
                initialText = binding.tvName.text.toString(),
                onConfirm = {
                    binding.tvName.text = it
                    coin.title = it
                }
            )
        }

        binding.tvYear.safeClickListener {
            if (chooseYearDialog == null) {
                chooseYearDialog = ChooseYearDialog(context).apply {
                    setOnYearSelectedListener {
                        binding.tvYear.text = it
                        coin.year = it
                        safeDismiss()
                    }
                }
            }
            chooseYearDialog?.show()
        }

        binding.tvPrice.safeClickListener {
            showRangeEditDialog(
                context = context,
                initialText = coin.pricingReference,
                onConfirm = {
                    binding.tvPrice.text = it
                    coin.pricingReference = it
                }
            )
        }

        binding.llGrade.safeClickListener {
            if (gradeCoinDialog == null) {
                gradeCoinDialog = GradeCoinDialog(context).apply {
                    setOnGradeSelectedListener {
                        coin.gradingLevel = it.abbrev
                        setGrade(it)
                        safeDismiss()
                    }
                }
            }
            gradeCoinDialog?.show()
        }

        coin.createdAt = System.currentTimeMillis()

        binding.tvDesc.safeClickListener {
            showEditTextDialog(
                context = context,
                initialText = coin.description,
                isLarge = true,
                onConfirm = {
                    coin.description = it
                }
            )
        }

        binding.btnContinue.safeClickListener {
            onAddCoinDetail?.invoke(coin)
        }
    }

    fun showEditTextDialog(
        context: Context,
        initialText: String = "",
        isLarge: Boolean = false,
        onConfirm: (String) -> Unit
    ) {
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 40, 50, 0)
            setBackgroundColor(resources.getColor(R.color.neutral13,null))
        }

        val editText = EditText(context).apply {
            setText(initialText)
            setSelection(initialText.length)
            setTextColor(resources.getColor(R.color.neutral1,null))
            setHintTextColor(resources.getColor(R.color.neutral7,null))
            setBackgroundColor(resources.getColor(R.color.neutral13,null))
            if (isLarge) {
                minLines = 4
                maxLines = 6
                gravity = Gravity.TOP
                isSingleLine = false
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
                setHorizontallyScrolling(false)
            }
        }

        container.addView(editText)

        val dialog = AlertDialog.Builder(context)
            .setView(container)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.ok, null)
            .create()

        dialog.show()

        dialog.findViewById<View>(
            com.google.android.material.R.id.buttonPanel
        )?.apply {
            setBackgroundColor(resources.getColor(R.color.neutral13,null))
        }

        dialog.getButton(BUTTON_POSITIVE)?.apply {
            setTextColor(resources.getColor(R.color.neutral7,null))
        }

        dialog.getButton(BUTTON_NEGATIVE)?.apply {
            setTextColor(resources.getColor(R.color.coin6,null))
        }

        dialog.getButton(BUTTON_POSITIVE)?.setOnClickListener {
            val input = editText.text.toString()
            if (input.isBlank()) {
                editText.error = context.getString(R.string.input_must_not_be_empty)
            } else {
                onConfirm(input)
                dialog.dismiss()
            }
        }
    }

    fun showRangeEditDialog(
        context: Context,
        initialText: String = "",
        onConfirm: (String) -> Unit
    ) {
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 40, 50, 0)
            setBackgroundColor(resources.getColor(R.color.neutral13,null))
        }

        val parts = initialText.replace("$", "").split("-")
        val minInit = parts.getOrNull(0)?.trim() ?: ""
        val maxInit = parts.getOrNull(1)?.trim() ?: ""

        val decimalFilter = InputFilter { source, start, end, dest, dstart, dend ->
            val newText = dest.toString().substring(0, dstart) +
                    source.substring(start, end) +
                    dest.toString().substring(dend)

            if (newText.matches(Regex("^\\d*(\\.\\d{0,2})?$"))) {
                null
            } else {
                ""
            }
        }

        val etMin = EditText(context).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            filters = arrayOf(decimalFilter)
            setText(minInit)
            setTextColor(resources.getColor(R.color.neutral1,null))
            setHintTextColor(resources.getColor(R.color.neutral7,null))
            setBackgroundColor(resources.getColor(R.color.neutral13,null))
        }

        val etMax = EditText(context).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            filters = arrayOf(decimalFilter)
            setText(maxInit)
            setTextColor(resources.getColor(R.color.neutral1,null))
            setHintTextColor(resources.getColor(R.color.neutral7,null))
            setBackgroundColor(resources.getColor(R.color.neutral13,null))
        }

        container.addView(etMin)
        container.addView(etMax)

        val dialog = AlertDialog.Builder(context)
            .setView(container)
            .setNegativeButton(R.string.cancel) { d, _ -> d.dismiss() }
            .setPositiveButton(R.string.ok, null)
            .show()

        dialog.findViewById<View>(
            com.google.android.material.R.id.buttonPanel
        )?.apply {
            setBackgroundColor(resources.getColor(R.color.neutral13,null))
        }

        dialog.getButton(BUTTON_POSITIVE)
            ?.setTextColor(context.getColor(R.color.coin6))
        dialog.getButton(BUTTON_NEGATIVE)
            ?.setTextColor(context.getColor(R.color.neutral7))

        dialog.getButton(BUTTON_POSITIVE)?.setOnClickListener {
            var minVal = etMin.text.toString()
            var maxVal = etMax.text.toString()

            if (minVal.startsWith(".")) minVal = "0$minVal"
            if (maxVal.startsWith(".")) maxVal = "0$maxVal"

            when {
                minVal.isBlank() -> etMin.error = context.getString(R.string.required)
                maxVal.isBlank() -> etMax.error = context.getString(R.string.required)
                minVal.toDoubleOrNull() == null -> etMin.error =
                    context.getString(R.string.invalid_number)

                maxVal.toDoubleOrNull() == null -> etMax.error =
                    context.getString(R.string.invalid_number)

                else -> {
                    val minD = minVal.toDouble()
                    val maxD = maxVal.toDouble()

                    if (minD < Int.MIN_VALUE) {
                        etMin.error = context.getString(R.string.invalid_number)
                        return@setOnClickListener
                    }
                    if (minD > Int.MAX_VALUE) {
                        etMin.error = context.getString(R.string.invalid_number)
                        return@setOnClickListener
                    }
                    if (maxD < Int.MIN_VALUE) {
                        etMax.error = context.getString(R.string.invalid_number)
                        return@setOnClickListener
                    }
                    if (maxD > Int.MAX_VALUE) {
                        etMax.error = context.getString(R.string.invalid_number)
                        return@setOnClickListener
                    }

                    if (minD >= maxD) {
                        etMax.error = context.getString(R.string.max_must_greater_min)
                        return@setOnClickListener
                    }

                    val result = "$${minVal}-$${maxVal}"
                    onConfirm(result)
                    dialog.dismiss()
                }
            }
        }


    }

    fun setGrade(gradeCoin: GradeCoin) {
        binding.mcvGrade.setCardBackgroundColor(context.resources.getColor(gradeCoin.color, null))
        binding.tvGrade.text = gradeCoin.abbrev
    }

    fun setOnAddCoinDetailListener(listener: (CollectionCoin) -> Unit) {
        onAddCoinDetail = listener
    }

    fun safeDismiss() {
        if (isShowing) dismiss()
    }
}
