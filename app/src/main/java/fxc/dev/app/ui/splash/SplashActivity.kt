package fxc.dev.app.ui.splash

import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.view.LayoutInflater
import android.view.animation.DecelerateInterpolator
import androidx.activity.addCallback
import androidx.activity.viewModels
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.ads_debug_kit.DebugComboGestureHelper
import fxc.dev.app.MainApplication
import fxc.dev.app.databinding.ActivitySplashBinding
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.language.LanguageActivity
import fxc.dev.app.ui.main.MainActivity
import fxc.dev.app.ui.start.StartActivity
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.app.utils.WindowUtils
import fxc.dev.common.Fox
import fxc.dev.fox_ads.AdsManager
import fxc.dev.fox_ads.ads
import fxc.dev.fox_ads.nativeAd.native2FAd.Native2FType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@AndroidEntryPoint
class SplashActivity : BaseActivity<ActivitySplashBinding, SplashVM>() {
    override val viewModel: SplashVM by viewModels()

    private lateinit var networkMonitor: NetworkMonitor
    private var isFetchedRemoteConfig = false
    private var hasGatherConsent = false
    private var isAwaitingConsent = false
    private var isStopTimer = false
    private var isNetworkAvailable = true
    private var counterTimeShowAd = COUNTER_TIME_SHOW_OPEN_AD
    private var countDownTimer: CountDownTimer? = null
    private var objectAnimator: ObjectAnimator? = null
    private val adsDebugGestureHelper = DebugComboGestureHelper()

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivitySplashBinding.inflate(inflater)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowUtils.setLightStatusBar(window, true)
    }

    override fun init(savedInstanceState: Bundle?) {
        onBackPressedDispatcher.addCallback(this) {}

        networkMonitor = NetworkMonitor(this) { available ->
            if (available) {
                onNetworkRestored()
            } else {
                onNetworkLost()
            }
        }

        adsDebugGestureHelper.setup(binding.ivAppIcon)

        objectAnimator = ObjectAnimator.ofInt(binding.progressBar, "progress", 0, 100).apply {
            duration = counterTimeShowAd.inWholeMilliseconds
            interpolator = DecelerateInterpolator()
        }

        binding.tvAds.isVisible = !viewModel.isSubscribed && !viewModel.isSubscribedAds

        MainApplication.instance.isFetchedRemoteConfig.asLiveData().observe(this) { isFetched ->
            isFetchedRemoteConfig = isFetched
        }
    }

    override fun onResume() {
        super.onResume()
        WindowUtils.setLightStatusBar(window, true)
        if (!isAwaitingConsent) {
            if (viewModel.isSubscribed && !viewModel.isSubscribedAds) {
                goToMain()
            } else {
                createTimer()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        countDownTimer?.cancel()
        objectAnimator?.pause()
        countDownTimer = null
    }

    override fun onDestroy() {
        countDownTimer?.cancel()
        objectAnimator?.cancel()
        countDownTimer = null
        objectAnimator = null
        networkMonitor.unregister()
        super.onDestroy()
    }

    private fun onNetworkRestored() {
        if (isNetworkAvailable) return

        isNetworkAvailable = true

        startActivity(Intent(this, SplashActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
        })
        finish()
    }

    private fun onNetworkLost() {
        cancelCountdown()
        isNetworkAvailable = false
    }

    private fun gatherConsentIfNeeded(onCompleted: () -> Unit) {
        if (viewModel.isSubscribed && !viewModel.isSubscribedAds) {
            onCompleted()
        } else {
            isAwaitingConsent = true
            Fox.ads.gatherConsent(
                this,
                object : AdsManager.OnGatherConsentListener {
                    override fun onCompletion(error: String?) {
                        isAwaitingConsent = false
                        hasGatherConsent = true
                        onCompleted()
                    }
                }
            )
        }
    }

    private fun createTimer() {
        if (!isNetworkAvailable || isStopTimer || countDownTimer != null) return
        if (objectAnimator?.isPaused == true) {
            objectAnimator?.resume()
        } else if (counterTimeShowAd == COUNTER_TIME_SHOW_OPEN_AD) {
            objectAnimator?.start()
        }
        countDownTimer = object : CountDownTimer(counterTimeShowAd.inWholeMilliseconds, 1000) {
            override fun onTick(millisUntilFinished: Long) {

                counterTimeShowAd = millisUntilFinished.milliseconds

                when {
                    (isFetchedRemoteConfig || millisUntilFinished < 5.seconds.inWholeMilliseconds) && !hasGatherConsent -> {
                        countDownTimer?.cancel()
                        objectAnimator?.pause()
                        countDownTimer = null
                        isStopTimer = true
                        gatherConsentIfNeeded {
                            isStopTimer = false
                            createTimer()
                        }
                    }

                    viewModel.isSubscribedAds -> {
                        goToMain()
                    }

                    Fox.ads.isOpenHighInterstitialLoadFailed() && Fox.ads.isOpenMediumInterstitialLoadFailed() -> {
                        isStopTimer = true
                        cancelCountdown()
                        goToStart()
                    }

                    Fox.ads.isOpenHighInterstitialAvailable() -> {
                        cancelCountdown()
                        isStopTimer = true
                        showOpenInterstitialHighAd(
                            onAdShowed = { preloadAds() },
                            onAdClosed = { isAdClosed ->
                                isStopTimer = isAdClosed
                                if (isAdClosed) goToLanguage()
                            }
                        )
                    }

                    Fox.ads.isOpenMediumInterstitialAvailable() && millisUntilFinished < 2.seconds.inWholeMilliseconds -> {
                        cancelCountdown()
                        isStopTimer = true
                        showOpenInterstitialMediumAd(
                            onAdShowed = { preloadAds() },
                            onAdClosed = { isAdClosed ->
                                isStopTimer = isAdClosed
                                if (isAdClosed) goToLanguage()
                            }
                        )
                    }
                }
            }

            override fun onFinish() {
                if (!hasGatherConsent) {
                    gatherConsentIfNeeded {
                        lifecycleScope.launch {
                            delay(2.seconds)
                            goToStart()
                        }
                    }
                } else {
                    goToStart()
                }
            }
        }.start()
    }

    private fun cancelCountdown() {
        countDownTimer?.cancel()
        objectAnimator?.cancel()
        countDownTimer = null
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

        preloadNative2FAds(
            native2FAds = nativeLanguage2FAds,
        )

        preloadNative2FAds(
            native2FAds = nativeIntro2FAds,
        )
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun goToStart() {
        lifecycleScope.launch {
            binding.progressBar.setProgress(100, true)
            delay(1.seconds)
            startActivity(Intent(this@SplashActivity, StartActivity::class.java))
            finish()
        }
    }

    private fun goToLanguage() {
        lifecycleScope.launch {
            binding.progressBar.setProgress(100, true)
            delay(0.5.seconds)
            val intent = Intent(this@SplashActivity, LanguageActivity::class.java).apply {
                putExtra(LanguageActivity.IS_FROM_SPLASH, true)
            }
            startActivity(intent)
            finish()
        }
    }

    companion object {
        private val COUNTER_TIME_SHOW_OPEN_AD = 10.seconds
    }
}
