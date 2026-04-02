package fxc.dev.app.ui.tip

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.viewModels
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.databinding.ActivityTipStampBinding
import fxc.dev.app.extensions.fadeStartActivity
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.scan.ScanStampActivity
import fxc.dev.app.utils.NativeAdIdUtils

@AndroidEntryPoint
class TipStampActivity : BaseActivity<ActivityTipStampBinding, TipStampVM>() {

    override val viewModel: TipStampVM by viewModels()

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityTipStampBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        initView()
        initListener()
        bindVM()
    }

    override fun onResume() {
        super.onResume()
        loadSingleNative(binding.viewNativeAd, NativeAdIdUtils.hasMediaId)
    }

    private fun initView() {}

    private fun initListener() {
        binding.btnBack.safeClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.btnGotIt.safeClickListener {
            fadeStartActivity(Intent(this, ScanStampActivity::class.java))
            finish()
        }
    }

    private fun bindVM() {
        viewModel.hasPurchased.asLiveData().observe(this) {
            binding.viewNativeAd.isVisible = !it && !viewModel.isSubscribedAds
        }
    }
}
