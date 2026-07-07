package fxc.dev.app.widgets.bottomsheet

import android.app.Dialog
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.drawable.toDrawable
import androidx.fragment.app.FragmentManager
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import fxc.dev.app.R
import fxc.dev.app.databinding.BottomSheetPeopleQuestionsBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.analysis.AnalysisActivity
import fxc.dev.app.ui.category.PeopleCategory

class PeopleQuestionBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetPeopleQuestionsBinding? = null
    private val binding: BottomSheetPeopleQuestionsBinding
        get() = requireNotNull(_binding)

    private var onQuestionSelected: ((PeopleQuestion) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setStyle(STYLE_NORMAL, R.style.CustomBottomSheetDialogTheme)
        isCancelable = true
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return (super.onCreateDialog(savedInstanceState) as BottomSheetDialog).apply {
            setCanceledOnTouchOutside(true)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetPeopleQuestionsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initView()
        initListener()
    }

    override fun onStart() {
        super.onStart()
        val bottomSheetDialog = dialog as? BottomSheetDialog ?: return
        bottomSheetDialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        bottomSheetDialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            ?.let { sheet ->
                sheet.setBackgroundColor(Color.TRANSPARENT)
                sheet.layoutParams = sheet.layoutParams.apply {
                    width = ViewGroup.LayoutParams.MATCH_PARENT
                }
            }
        bottomSheetDialog.behavior.skipCollapsed = true
        bottomSheetDialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    override fun onDestroy() {
        onQuestionSelected = null
        super.onDestroy()
    }

    private fun initView() {
        val category = getCategory()
        binding.tvTitle.text = getString(category.titleRes).replace('\n', ' ')
        val questions = getDefaultQuestions()
        bindQuestion(binding.layoutMaritalStatus, questions[0])
        bindQuestion(binding.layoutLonely, questions[1])
        bindQuestion(binding.layoutGoals, questions[2])
    }

    private fun initListener() {
        binding.btnClose.safeClickListener {
            dismiss()
        }
    }

    private fun getCategory(): PeopleCategory {
        val categoryName = arguments?.getString(ARG_CATEGORY).orEmpty()
        return runCatching { PeopleCategory.valueOf(categoryName) }
            .getOrDefault(PeopleCategory.DATING_RELATIONSHIPS)
    }

    private fun bindQuestion(view: View, question: PeopleQuestion) {
        view.safeClickListener {
            onQuestionSelected?.invoke(question)
            startActivity(
                AnalysisActivity.newIntent(
                    context = requireContext(),
                    category = getString(getCategory().titleRes).replace('\n', ' '),
                    question = question.text
                )
            )
            dismiss()
        }
    }

    private fun getDefaultQuestions(): List<PeopleQuestion> {
        return listOf(
            PeopleQuestion(
                emoji = "\uD83D\uDE0D",
                text = getString(R.string.people_question_marital_status)
            ),
            PeopleQuestion(
                emoji = "\uD83D\uDE1E",
                text = getString(R.string.people_question_lonely)
            ),
            PeopleQuestion(
                emoji = "\uD83E\uDD14",
                text = getString(R.string.people_question_goals)
            )
        )
    }

    companion object {
        private const val ARG_CATEGORY = "arg_category"
        private const val TAG = "PeopleQuestionBottomSheet"

        fun show(
            fragmentManager: FragmentManager,
            category: PeopleCategory,
            onQuestionSelected: (PeopleQuestion) -> Unit = {}
        ): PeopleQuestionBottomSheet {
            val existingBottomSheet =
                fragmentManager.findFragmentByTag(TAG) as? PeopleQuestionBottomSheet
            if (existingBottomSheet != null) return existingBottomSheet

            return PeopleQuestionBottomSheet().apply {
                arguments = Bundle().apply {
                    putString(ARG_CATEGORY, category.name)
                }
                this.onQuestionSelected = onQuestionSelected
                if (!fragmentManager.isStateSaved) {
                    show(fragmentManager, TAG)
                }
            }
        }
    }
}

data class PeopleQuestion(
    val emoji: String,
    val text: String
)
