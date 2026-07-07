package fxc.dev.app.ui.loading

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.addCallback
import androidx.activity.viewModels
import androidx.core.graphics.Insets
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.databinding.ActivitySearchBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.base.BaseActivity

@AndroidEntryPoint
class LoadingActivity : BaseActivity<ActivitySearchBinding, LoadingVM>() {

    override val viewModel: LoadingVM by viewModels()

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivitySearchBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        onBackPressedDispatcher.addCallback(this) {
            finish()
        }
        initListener()
    }

    override fun applyInsets(insets: Insets) {
        super.applyInsets(insets)
        binding.root.setPadding(insets.left, insets.top, insets.right, 0)
    }

    private fun initListener() {
        binding.btnBack.safeClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    companion object {
        const val EXTRA_CATEGORY = "extra_category"
        const val EXTRA_QUESTION = "extra_question"

        fun newIntent(
            context: Context,
            category: String,
            question: String
        ): Intent {
            return Intent(context, LoadingActivity::class.java).apply {
                putExtra(EXTRA_CATEGORY, category)
                putExtra(EXTRA_QUESTION, question)
            }
        }
    }
}
