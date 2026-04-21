package fxc.dev.app.ui.setting

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.viewModels
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivitySettingBinding
import fxc.dev.app.extensions.linkToChPlay
import fxc.dev.app.extensions.openWebPage
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.shareMyAppStore
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.history.HistoryActivity
import fxc.dev.app.ui.language.LanguageActivity
import fxc.dev.app.ui.subscription.SubscriptionActivity
import fxc.dev.app.utils.NativeAdIdUtils

@AndroidEntryPoint
class SettingActivity : BaseActivity<ActivitySettingBinding, SettingVM>() {

    override val viewModel: SettingVM by viewModels()

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivitySettingBinding.inflate(inflater)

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
            showInterstitialBackwardAd {
                onBackPressedDispatcher.onBackPressed()
            }
        }

        binding.llHistory.safeClickListener {
            showInterstitialAd {
                startActivity(Intent(this, HistoryActivity::class.java))
            }
        }

        binding.lPremium.root.safeClickListener {
            showSaleOffInApp(
                applyExtra = {
                    it.putExtra(SubscriptionActivity.IS_OPEN_FUNCTION, false)
                }
            )
        }

        binding.llLanguage.safeClickListener {
            showInterstitialAd {
                startActivity(Intent(this, LanguageActivity::class.java))
            }
        }

        binding.llShare.safeClickListener {
            shareMyAppStore()
        }

        binding.llRate.safeClickListener {
            linkToChPlay()
        }

        binding.llPrivacy.safeClickListener {
            openWebPage(getString(R.string.privacy_policy_url))
        }

        binding.llTerm.safeClickListener {
            openWebPage(getString(R.string.term_of_use_url))
        }
    }

    private fun bindVM() {
        viewModel.hasPurchased.asLiveData().observe(this) {
            binding.viewNativeAd.isVisible = !it && !viewModel.isSubscribedAds
            binding.lPremium.root.isVisible = !it
        }
    }
}
