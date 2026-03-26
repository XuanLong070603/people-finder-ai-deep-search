package fxc.dev.app.ui.add

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.databinding.ActivityAddBinding
import fxc.dev.app.extensions.loadImage
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.result.ResultActivity
import fxc.dev.app.ui.scan.ScanActivity.Companion.KEY_URI_IMAGE_FRONT
import fxc.dev.app.ui.scan.ScanActivity.Companion.KEY_URI_IMAGE_REVERSE
import fxc.dev.app.ui.subscription.SubscriptionActivity
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.app.utils.state.FetchApiState
import fxc.dev.app.widgets.dialog.RewardAdsDialog
import fxc.dev.core.domain.model.response.ScanCoinResponse
import kotlinx.coroutines.launch
import java.io.File

@AndroidEntryPoint
class AddActivity : BaseActivity<ActivityAddBinding, AddVM>() {

    private var rewardAdsDialog: RewardAdsDialog? = null
    private val imageFrontPath by lazy { intent.getStringExtra(KEY_URI_IMAGE_FRONT) ?: "" }
    private val imageAfterPath by lazy { intent.getStringExtra(KEY_URI_IMAGE_REVERSE) ?: "" }

    private val subscriptionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                lifecycleScope.launch {
                    rewardAdsDialog?.safeDismiss()
                    detectCoin()
                }
            }
        }

    override val viewModel: AddVM by viewModels()

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityAddBinding.inflate(inflater)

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
        if (imageFrontPath.isNotEmpty()) {
            binding.imgFront.loadImage(imageFrontPath)
        }

        if (imageAfterPath.isNotEmpty()) {
            binding.imgReverse.loadImage(imageAfterPath)
        }
    }

    private fun initListener() {
        binding.btnScan.safeClickListener {
            if (viewModel.isSubscribed) {
                detectCoin()
            } else {
                showRewardAdsDialog()
            }
        }

        binding.btnBack.safeClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun bindVM() {
        viewModel.scanState.asLiveData().observe(this) { state ->
            when (state) {
                FetchApiState.Init -> {
                    updateUIScan(false)
                }

                FetchApiState.Start -> {
                    updateUIScan(true)
                }

                is FetchApiState.Success -> {
                    if (state.data.result.success && state.data.result.data.isNotEmpty()) {
                        navigateToResult(state.data.result)
                    } else {
                        navigateToResult()
                    }
                }

                is FetchApiState.Failure -> {
                    navigateToResult()
                }
            }
        }

        viewModel.hasPurchased.asLiveData().observe(this) { isSubscribed ->
            binding.viewNativeAd.isVisible = !isSubscribed
        }
    }

    private fun detectCoin() {
        viewModel.detectCoin(this, File(imageFrontPath), File(imageAfterPath))
    }

    private fun updateUIScan(isScanning: Boolean) {
        binding.btnScan.isVisible = !isScanning
        binding.llLoading.isVisible = isScanning
        binding.cstFront.isVisible = !isScanning
        binding.cstReverse.isVisible = !isScanning
        binding.tvTitle.isInvisible = isScanning
    }

    private fun navigateToResult(response: ScanCoinResponse? = null) {
        val intent = Intent(this, ResultActivity::class.java).apply {
            response?.let {
                putExtra(ResultActivity.RESPONSE_COIN, it)
            }
        }
        startActivity(intent)
        finish()
    }

    private fun showRewardAdsDialog() {
        if (rewardAdsDialog?.isVisible == true) {
            return
        }
        if (rewardAdsDialog == null || rewardAdsDialog?.isAdded == true) {
            rewardAdsDialog = RewardAdsDialog().apply {
                setOnPremiumClickListener {
                    subscriptionLauncher.launch(
                        Intent(
                            this@AddActivity,
                            SubscriptionActivity::class.java
                        )
                    )
                }

                setOnRewardClickListener {
                    showRewardedAd { detectCoin() }
                    safeDismiss()
                }
            }
        }
        rewardAdsDialog?.show(supportFragmentManager)
    }
}
