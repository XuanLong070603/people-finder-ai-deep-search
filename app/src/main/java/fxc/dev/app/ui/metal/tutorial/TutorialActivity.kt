package fxc.dev.app.ui.metal.tutorial

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.viewModels
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.databinding.ActivityTutorialBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.subscription.SubscriptionActivity
import fxc.dev.app.utils.NativeAdIdUtils
import kotlinx.coroutines.flow.combine

@AndroidEntryPoint
class TutorialActivity : BaseActivity<ActivityTutorialBinding, TutorialVM>() {

    override val viewModel: TutorialVM by viewModels()

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityTutorialBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        initView()
        initListener()
        bindVM()
    }

    override fun onResume() {
        super.onResume()
        loadSingleNative(binding.viewNativeAd, NativeAdIdUtils.hasMediaId)
    }

    private fun initView() {
        binding.vpTutorial.run {
            adapter = TutorialPageAdapter(this@TutorialActivity)
            isUserInputEnabled = false
        }

        binding.dotsIndicator.attachTo(binding.vpTutorial)
    }

    private fun initListener() {
        binding.btnBack.safeClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.btnPremium.safeClickListener {
            startActivity(Intent(this, SubscriptionActivity::class.java))
        }

        binding.btnNext.setOnClickListener {
            if (binding.vpTutorial.currentItem != 2) {
                binding.vpTutorial.currentItem++
            } else {
                showInterstitialAd {
                    finish()
                }
            }
        }
    }

    private fun bindVM() {
        viewModel.hasPurchased.combine(
            viewModel.hasSensor
        ) { isSubscribed, hasSensor ->
            Pair(isSubscribed, hasSensor)
        }.asLiveData().observe(this) { (isSubscribed, hasSensor) ->
            binding.viewNativeAd.isVisible = !isSubscribed && !viewModel.isSubscribedAds
            binding.btnPremium.isVisible = !isSubscribed && hasSensor
        }
    }
}
