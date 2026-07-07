package fxc.dev.app.ui.setting

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.addCallback
import androidx.activity.viewModels
import androidx.core.graphics.Insets
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivitySettingBinding
import fxc.dev.app.extensions.linkToChPlay
import fxc.dev.app.extensions.openWebPage
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.shareMyAppStore
import fxc.dev.app.ui.base.Native2FActivity
import fxc.dev.app.ui.history.HistoryActivity
import fxc.dev.app.ui.language.LanguageActivity
import fxc.dev.app.ui.subscription.SubscriptionActivity
import fxc.dev.app.utils.NativeAdIdUtils

@AndroidEntryPoint
class SettingActivity : Native2FActivity<ActivitySettingBinding, SettingVM>() {

    override val viewModel: SettingVM by viewModels()

    override val adIdNormal: Int = NativeAdIdUtils.hasMediaId

    override fun getNativeAdContainer() = binding.viewNativeAd

    override fun shouldShowNativeAd() = true

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivitySettingBinding.inflate(inflater)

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

        binding.layoutPremium.safeClickListener {
            openPremium()
        }
        binding.btnUpgrade.safeClickListener {
            openPremium()
        }

        binding.layoutLanguage.safeClickListener {
            startActivity(Intent(this, LanguageActivity::class.java))
        }
        binding.layoutHistory.safeClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }
        binding.layoutReviewApp.safeClickListener {
            linkToChPlay()
        }
        binding.layoutShareWithFriends.safeClickListener {
            shareMyAppStore()
        }
        binding.layoutTermsOfUse.safeClickListener {
            openWebPage(getString(R.string.term_of_use_url))
        }
        binding.layoutPrivacyPolicy.safeClickListener {
            openWebPage(getString(R.string.privacy_policy_url))
        }
    }

    private fun openPremium() {
        showSaleOffInApp(
            applyExtra = {
                it.putExtra(SubscriptionActivity.IS_OPEN_FUNCTION, false)
            }
        )
    }
}
