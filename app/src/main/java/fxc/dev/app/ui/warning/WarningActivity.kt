package fxc.dev.app.ui.warning

import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.viewModels
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.databinding.ActivityWarningBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.base.BaseActivity

@AndroidEntryPoint
class WarningActivity : BaseActivity<ActivityWarningBinding, WarningVM>() {

    override val viewModel: WarningVM by viewModels()

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityWarningBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        initView()
        initListener()
        bindVM()
    }

    private fun initView() {}

    private fun initListener() {
        binding.btnBack.safeClickListener {
            finish()
        }

        binding.btnCancel.safeClickListener {
            finish()
        }

        binding.btnContinue.safeClickListener {
            setResult(RESULT_OK)
            finish()
        }
    }

    private fun bindVM() {}
}
