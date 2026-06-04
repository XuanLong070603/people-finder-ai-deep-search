package fxc.dev.app.ui.onboard

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.addCallback
import androidx.activity.viewModels
import androidx.core.graphics.Insets
import androidx.core.view.isInvisible
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.widget.ViewPager2
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.databinding.ActivityOnboardBinding
import fxc.dev.app.extensions.gone
import fxc.dev.app.extensions.invisible
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.main.MainActivity
import fxc.dev.app.ui.onboard.adapter.OnboardPagerAdapter
import fxc.dev.common.Fox
import fxc.dev.fox_ads.ads
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@AndroidEntryPoint
class OnboardActivity : BaseActivity<ActivityOnboardBinding, OnboardVM>(), OnTabChangeListener {

    override val viewModel: OnboardVM by viewModels()

    private var timeoutJob: Job? = null

    private val onboardFragmentList = listOf(
        OnboardFragment.newInstance(0),
        OnboardFragment.newInstance(1),
        OnboardNativeFragment.newInstance(),
        OnboardFragment.newInstance(2)
    )

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityOnboardBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        onBackPressedDispatcher.addCallback(this) {
            if (binding.vpOnboard.currentItem == 0) {
                finish()
            } else {
                binding.vpOnboard.setCurrentItem(binding.vpOnboard.currentItem - 1, true)
            }
        }
        initView()
        initListener()
        bindVM()
    }

    override fun applyInsets(insets: Insets) {
        super.applyInsets(insets)
        binding.root.setPadding(insets.left, 0, insets.right, insets.bottom)
    }

    override fun onChangeTab() {
        timeoutJob?.cancel()
        if (binding.vpOnboard.currentItem == onboardFragmentList.size - 1) {
            goToMain()
        } else {
            binding.vpOnboard.setCurrentItem(binding.vpOnboard.currentItem + 1, true)
        }
    }

    override fun enableUserInput() {
        lifecycleScope.launch {
            binding.vpOnboard.isUserInputEnabled = true
        }
    }

    private fun initView() {
        binding.vpOnboard.apply {
            adapter = OnboardPagerAdapter(this@OnboardActivity, onboardFragmentList)
            isUserInputEnabled = false
            offscreenPageLimit = onboardFragmentList.size
            registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    timeoutJob?.cancel()
                    if (position == 2) {
                        timeoutJob = lifecycleScope.launch {
                            delay(10000)
                            onChangeTab()
                        }
                    }
                    lifecycleScope.launch {
                        binding.dotIndicator.isInvisible = position == 2

                        binding.viewNativeAdDummy.apply {
                            when (position) {
                                1 -> gone()
                                else -> invisible()
                            }
                        }

                        val pendingShowBackgroundAd = position == 2

                        Fox.ads.setBackgroundInterstitialPending(
                            pendingShowBackgroundAd
                        )

                        if (pendingShowBackgroundAd) {
                            binding.vpOnboard.isUserInputEnabled = false
                            delay(700)
                            binding.vpOnboard.isUserInputEnabled = true
                        }
                    }
                }
            })

            binding.dotIndicator.attachTo(binding.vpOnboard)
        }
    }

    private fun initListener() {}

    private fun bindVM() {}

    override fun onInAppPurchaseSuccess() {
        super.onInAppPurchaseSuccess()
        goToMain()
    }

    private fun goToMain() {
        if (isFinishing || isDestroyed) return
        Fox.ads.updateIsAfterFlow2f(true)
        startActivity(Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        })
        finish()
    }
}
