package fxc.dev.app.ui.splash

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.view.LayoutInflater
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.databinding.ActivitySplashBinding
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.main.MainActivity
import fxc.dev.app.ui.subscription.SubscriptionActivity
import fxc.dev.app.utils.AppKonfig
import fxc.dev.common.Fox
import fxc.dev.fox_ads.AdsManager
import fxc.dev.fox_ads.ads
import fxc.dev.fox_ads.appOpenAd.OnShowAdCompleteListener
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@AndroidEntryPoint
class SplashActivity : BaseActivity<ActivitySplashBinding, SplashVM>() {
    override val viewModel: SplashVM by viewModels()

    private var countDownTimer: CountDownTimer? = null
    private var secondsRemaining: Long = 0L
    private val subscriptionResultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            lifecycleScope.launch {
                goToMain()
            }
        }

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivitySplashBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        onBackPressedDispatcher.addCallback {
            finishAffinity()
            exitProcess(0)
        }

        gatherConsentIfNeeded {
            if (!viewModel.isSubscribed && AppKonfig.isShowAppOpenAd) {
                createTimer()
            } else {
                goToNextScreen()
            }
        }
    }

    private fun gatherConsentIfNeeded(onCompleted: () -> Unit) {
        if (viewModel.isSubscribed) {
            onCompleted()
        } else {
            Fox.ads.gatherConsent(
                this,
                object : AdsManager.OnGatherConsentListener {
                    override fun onCompletion(error: String?) {
                        onCompleted()
                    }
                }
            )
        }
    }

    private fun createTimer() {
        countDownTimer =
            object : CountDownTimer(COUNTER_TIME_SHOW_OPEN_AD.inWholeMilliseconds, 1000) {
                override fun onTick(millisUntilFinished: Long) {
                    secondsRemaining = TimeUnit.MILLISECONDS.toSeconds(millisUntilFinished) + 1

                    if (Fox.ads.appOpenAdUtils.isAdAvailable()) {
                        cancel()
                        Fox.ads.appOpenAdUtils.showAdIfAvailable(
                            this@SplashActivity,
                            object : OnShowAdCompleteListener {
                                override fun onShowAdComplete() {
                                    goToNextScreen()
                                }
                            }
                        )
                    }
                }

                override fun onFinish() {
                    secondsRemaining = 0
                    goToNextScreen()
                }
            }
        countDownTimer?.start()
    }

    private fun goToNextScreen() {
        lifecycleScope.launch {
            delay(1.seconds)
            if (viewModel.isSubscribed) {
                goToMain()
            } else {
                subscriptionResultLauncher.launch(
                    Intent(
                        this@SplashActivity,
                        SubscriptionActivity::class.java
                    )
                )
            }
        }
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    override fun onDestroy() {
        countDownTimer?.cancel()
        countDownTimer = null
        super.onDestroy()
    }

    companion object {
        private val COUNTER_TIME_SHOW_OPEN_AD = 10.seconds
    }
}
