package fxc.dev.app.ui.start

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.view.LayoutInflater
import androidx.activity.addCallback
import androidx.activity.viewModels
import androidx.core.graphics.Insets
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.databinding.ActivityStartBinding
import fxc.dev.app.extensions.invisible
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.visible
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.language.LanguageActivity
import fxc.dev.app.ui.main.MainActivity
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.app.utils.WindowUtils
import fxc.dev.app.widgets.dialog.ExitDialog
import fxc.dev.common.Fox
import fxc.dev.fox_ads.ads
import fxc.dev.fox_ads.nativeAd.native2FAd.Native2FType
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@AndroidEntryPoint
class StartActivity : BaseActivity<ActivityStartBinding, StartVM>() {

    override val viewModel: StartVM by viewModels()

    private var counterTimeShowAd = COUNTER_TIME_SHOW_OPEN_AD

    private var countDownTimer: CountDownTimer? = null

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityStartBinding.inflate(inflater)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowUtils.setLightStatusBar(window, true)
    }

    override fun onResume() {
        super.onResume()
        WindowUtils.setLightStatusBar(window, true)
    }

    override fun init(savedInstanceState: Bundle?) {
        onBackPressedDispatcher.addCallback(this) {
            ExitDialog(this@StartActivity).show()
        }
        initView()
        initListener()
        bindVM()
    }

    override fun applyInsets(insets: Insets) {
        super.applyInsets(insets)
        binding.root.setPadding(insets.left, 0, insets.right, insets.bottom)
    }

    private fun initView() {}

    private fun initListener() {
        if (Fox.ads.isOpenInterstitialLoadFailed()) {
            lifecycleScope.launch {
                Fox.ads.loadOpenInterstitialAd()
            }
        }

        binding.btnStart.safeClickListener {
            preloadAds()
            createTimer()
        }
    }

    private fun bindVM() {}

    private fun createTimer() {
        binding.btnStart.isEnabled = false

        binding.btnStart.invisible()

        binding.progressBar.visible()

        countDownTimer = object : CountDownTimer(counterTimeShowAd.inWholeMilliseconds, 1000) {
            override fun onTick(millisUntilFinished: Long) {

                counterTimeShowAd = millisUntilFinished.milliseconds

                if (Fox.ads.isOpenHighInterstitialAvailable()) {
                    cancel()
                    showOpenInterstitialHighAd(
                        onAdShowed = { },
                        onAdClosed = { goToNextScreen() }
                    )
                }

                if (Fox.ads.isOpenInterstitialAvailable() && millisUntilFinished < 5.seconds.inWholeMilliseconds) {
                    cancel()
                    showOpenInterstitialAd {
                        goToNextScreen()
                    }
                }
            }

            override fun onFinish() {
                showOpenInterstitialAd {
                    goToNextScreen()
                }
            }
        }.start()
    }

    private fun preloadAds() {
        Fox.ads.preloadNativeAd(NativeAdIdUtils.hasMediaId)
        preloadBackgroundOpenNativeAd()

        val nativeLanguage2FAds = listOf(
            createNative2FAd(Native2FType.NATIVE_2F, NativeAdIdUtils.languageHighId, true),
            createNative2FAd(Native2FType.NATIVE_MF, NativeAdIdUtils.languageMediumId),
            createNative2FAd(Native2FType.NATIVE_ALL_PRICE, NativeAdIdUtils.languageId)
        )

        val nativeIntro2FAds = listOf(
            createNative2FAd(Native2FType.NATIVE_2F, NativeAdIdUtils.firstIntroHighId),
            createNative2FAd(Native2FType.NATIVE_2F, NativeAdIdUtils.secondIntroHighId),
            createNative2FAd(Native2FType.NATIVE_2F, NativeAdIdUtils.fullscreenIntroHighId),
            createNative2FAd(Native2FType.NATIVE_MF, NativeAdIdUtils.firstIntroMidId),
            createNative2FAd(Native2FType.NATIVE_MF, NativeAdIdUtils.secondIntroMidId),
            createNative2FAd(Native2FType.NATIVE_MF, NativeAdIdUtils.fullscreenIntroMidId),
            createNative2FAd(Native2FType.NATIVE_ALL_PRICE, NativeAdIdUtils.firstIntroId),
            createNative2FAd(Native2FType.NATIVE_ALL_PRICE, NativeAdIdUtils.secondIntroId),
            createNative2FAd(Native2FType.NATIVE_ALL_PRICE, NativeAdIdUtils.fullscreenIntroId),
        )


        preloadNative2FAds(native2FAds = nativeLanguage2FAds)

        preloadNative2FAds(native2FAds = nativeIntro2FAds)
    }

    private fun goToNextScreen() {
        if (!viewModel.isSubscribed) {
            startActivity(Intent(this, LanguageActivity::class.java).apply {
                putExtra(LanguageActivity.IS_FROM_SPLASH, true)
            })
        } else {
            startActivity(Intent(this, MainActivity::class.java))
        }
        finish()
    }

    companion object {
        private val COUNTER_TIME_SHOW_OPEN_AD = 10.seconds
    }
}
