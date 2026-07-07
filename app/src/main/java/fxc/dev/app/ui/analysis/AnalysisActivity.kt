package fxc.dev.app.ui.analysis

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StyleSpan
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.activity.addCallback
import androidx.activity.viewModels
import androidx.core.graphics.Insets
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivityAnalysisBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.detail.DetailInformationActivity
import fxc.dev.app.ui.loading.LoadingActivity
import fxc.dev.app.widgets.dialog.StopResearchDialogFragment
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@AndroidEntryPoint
class AnalysisActivity : BaseActivity<ActivityAnalysisBinding, AnalysisVM>() {

    override val viewModel: AnalysisVM by viewModels()

    private var analysisJob: Job? = null

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityAnalysisBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        onBackPressedDispatcher.addCallback(this) {
            handleBackPressed()
        }
        supportFragmentManager.setFragmentResultListener(
            StopResearchDialogFragment.REQUEST_KEY,
            this
        ) { _, result ->
            if (result.getBoolean(StopResearchDialogFragment.RESULT_LEAVE)) {
                leaveAnalysis()
            }
        }
        initView()
        initListener()
        startAnalysisProgress()
    }

    override fun applyInsets(insets: Insets) {
        super.applyInsets(insets)
        binding.root.setPadding(insets.left, insets.top, insets.right, 0)
    }

    private fun initView() {
        val personName = intent.getStringExtra(EXTRA_PERSON_NAME).orEmpty()
            .ifBlank { DEFAULT_PERSON_NAME }
        val title = getString(R.string.analysis_deep_search_on, personName)
        binding.tvTitle.text = SpannableString(title).apply {
            val start = title.indexOf(personName)
            if (start >= 0) {
                setSpan(
                    StyleSpan(Typeface.BOLD),
                    start,
                    start + personName.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }
        resetSteps()
    }

    private fun initListener() {
        binding.btnBack.safeClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun handleBackPressed() {
        if (analysisJob?.isActive == true) {
            showStopResearchDialog()
        } else {
            finish()
        }
    }

    private fun showStopResearchDialog() {
        if (supportFragmentManager.findFragmentByTag(StopResearchDialogFragment.TAG) != null) return
        StopResearchDialogFragment().show(
            supportFragmentManager,
            StopResearchDialogFragment.TAG
        )
    }

    private fun leaveAnalysis() {
        analysisJob?.cancel()
        analysisJob = null
        finish()
    }

    override fun onDestroy() {
        analysisJob?.cancel()
        analysisJob = null
        super.onDestroy()
    }

    private fun resetSteps() {
        stepIconViews().forEach { icon ->
            icon.setImageResource(R.drawable.ic_analysis_step_pending)
        }
        stepRowViews().forEach { row ->
            row.alpha = PENDING_STEP_ALPHA
        }
    }

    private fun startAnalysisProgress() {
        analysisJob?.cancel()
        analysisJob = lifecycleScope.launch {
            val icons = stepIconViews()
            val rows = stepRowViews()
            icons.indices.forEach { index ->
                delay(STEP_DELAY_MS)
                if (!isActive) return@launch
                icons[index].setImageResource(R.drawable.ic_analysis_step_done)
                rows[index].alpha = DONE_STEP_ALPHA
            }
            openLoadingActivity()
        }
    }

    private fun openLoadingActivity() {
        if (isFinishing || isDestroyed) return
        startActivity(Intent(this, DetailInformationActivity::class.java))
        finish()
    }

    private fun stepIconViews(): List<ImageView> {
        return listOf(
            binding.ivStepStarting,
            binding.ivStepConcise,
            binding.ivStepStructuring,
            binding.ivStepCompiling,
            binding.ivStepExporting
        )
    }

    private fun stepRowViews(): List<LinearLayout> {
        return listOf(
            binding.rowStepStarting,
            binding.rowStepConcise,
            binding.rowStepStructuring,
            binding.rowStepCompiling,
            binding.rowStepExporting
        )
    }

    companion object {
        const val EXTRA_PERSON_NAME = "extra_person_name"
        const val EXTRA_CATEGORY = "extra_category"
        const val EXTRA_QUESTION = "extra_question"

        private const val DEFAULT_PERSON_NAME = "Elon Muck"
        private const val STEP_DELAY_MS = 5_000L
        private const val PENDING_STEP_ALPHA = 0.6F
        private const val DONE_STEP_ALPHA = 1F

        fun newIntent(
            context: Context,
            category: String,
            question: String,
            personName: String = DEFAULT_PERSON_NAME
        ): Intent {
            return Intent(context, AnalysisActivity::class.java).apply {
                putExtra(EXTRA_PERSON_NAME, personName)
                putExtra(EXTRA_CATEGORY, category)
                putExtra(EXTRA_QUESTION, question)
            }
        }
    }
}
