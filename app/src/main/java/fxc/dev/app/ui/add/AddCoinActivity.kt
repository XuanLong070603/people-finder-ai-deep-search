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
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivityAddCoinBinding
import fxc.dev.app.extensions.loadCircleImage
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.showShortToast
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.result.ResultCoinActivity
import fxc.dev.app.ui.scan.ScanCoinActivity.Companion.KEY_URI_IMAGE_FRONT
import fxc.dev.app.ui.scan.ScanCoinActivity.Companion.KEY_URI_IMAGE_REVERSE
import fxc.dev.app.ui.scan.ScanObject
import fxc.dev.app.utils.DeviceUtils
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.app.utils.state.FetchApiState
import fxc.dev.app.widgets.dialog.RewardAdsDialog
import fxc.dev.core.domain.model.response.ScanCoinResponse
import kotlinx.coroutines.launch
import java.io.File

@AndroidEntryPoint
class AddCoinActivity : BaseActivity<ActivityAddCoinBinding, AddCoinVM>() {

    private var rewardAdsDialog: RewardAdsDialog? = null
    private val imageFrontPath by lazy { intent.getStringExtra(KEY_URI_IMAGE_FRONT) ?: "" }
    private val imageAfterPath by lazy { intent.getStringExtra(KEY_URI_IMAGE_REVERSE) ?: "" }

    override val viewModel: AddCoinVM by viewModels()

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityAddCoinBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        initView()
        initListener()
        bindVM()
    }

    override fun onResume() {
        super.onResume()
        loadSingleNative(binding.viewNativeAd, NativeAdIdUtils.hasMediaId)
    }

    override fun onDestroy() {
        super.onDestroy()
        rewardAdsDialog?.safeDismiss()
        rewardAdsDialog = null
    }

    private fun initView() {
        if (imageFrontPath.isNotEmpty()) {
            binding.imgFront.loadCircleImage(imageFrontPath)
        }

        if (imageAfterPath.isNotEmpty()) {
            binding.imgReverse.loadCircleImage(imageAfterPath)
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
                    DeviceUtils.incScan()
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
            binding.viewNativeAd.isVisible = !isSubscribed && !viewModel.isSubscribedAds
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
        val intent = Intent(this, ResultCoinActivity::class.java).apply {
            response?.let {
                putExtra(ResultCoinActivity.RESPONSE_COIN, it)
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
                type = ScanObject.COIN

                setOnPremiumClickListener {
                    showSaleOffInApp {
                        safeDismiss()
                        detectCoin()
                    }
                }

                setOnRewardClickListener {
                    DeviceUtils.checkUsageScan(
                        onNotAvailable = {
                            showShortToast(getString(R.string.this_feature_is_not_available_please_restart_your_app_with_better_internet_connection))
                        },
                        onLimit = {
                            showShortToast(getString(R.string.limit_reached_message_premium))
                        },
                        onAvailable = {
                            showRewardedAd { detectCoin() }
                            safeDismiss()
                        }
                    )
                }
            }
        }
        rewardAdsDialog?.show(supportFragmentManager)
    }
}
