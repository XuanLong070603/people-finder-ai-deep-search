package fxc.dev.app.ui.language

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.addCallback
import androidx.activity.viewModels
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivityLanguageBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.showShortToast
import fxc.dev.app.ui.base.Native2FActivity
import fxc.dev.app.ui.onboard.OnboardActivity
import fxc.dev.app.utils.LanguageUtils
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.app.widgets.dialog.ExitDialog

@AndroidEntryPoint
class LanguageActivity : Native2FActivity<ActivityLanguageBinding, LanguageVM>() {

    override val viewModel: LanguageVM by viewModels()

    override val adIdNormal: Int = NativeAdIdUtils.languageId

    override val adIdHigh: Int?
        get() = NativeAdIdUtils.languageHighId

    override val adIdMid: Int?
        get() = NativeAdIdUtils.languageMediumId

    override fun getNativeAdContainer() = binding.viewNativeAd

    override fun shouldShowNativeAd() = true

    private val languageAdapter by lazy {
        LanguageAdapter(viewModel::selectionLanguage)
    }

    private val launchFromSplash by lazy {
        intent.getBooleanExtra(IS_FROM_SPLASH, false)
    }

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityLanguageBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        onBackPressedDispatcher.addCallback(this) {
            if (launchFromSplash) {
                ExitDialog(this@LanguageActivity).show()
            } else {
                showInterstitialBackwardAd {
                    finish()
                }
            }
        }
        initView()
        initListener()
        bindVM()
    }

    private fun initView() {
        LanguageUtils.languages
            .firstOrNull { it.languageCode == viewModel.getCurrentAppLanguage() }
            ?.let { viewModel.selectionLanguage(it) }

        isNeedRefreshAd = !viewModel.isConfirmSelectLanguage

        binding.rvLanguage.run {
            itemAnimator = null
            setHasFixedSize(true)
            adapter = languageAdapter
        }
    }

    private fun initListener() {
        binding.btnDone.safeClickListener {
            if (viewModel.confirmSelectLanguage()) {
                if (launchFromSplash) {
                    startActivity(Intent(this, OnboardActivity::class.java))
                } else {
                    showInterstitialAd {
                        finish()
                    }
                }
            } else {
                showShortToast(getString(R.string.choose_a_language))
            }
        }
    }

    private fun bindVM() {
        viewModel.languagesState.asLiveData().observe(this) { items ->
            languageAdapter.submitList(items.map { it.copy() })
        }

        viewModel.selectionLanguage.asLiveData().observe(this) {
            binding.ivGuide.isVisible = it.isNullOrEmpty()

            binding.btnDone.alpha = if (it.isNullOrEmpty()) 0.3f else 1f
        }
    }

    companion object {
        const val IS_FROM_SPLASH = "IS_FROM_SPLASH"
    }
}
