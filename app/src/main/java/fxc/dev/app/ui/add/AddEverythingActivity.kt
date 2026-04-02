package fxc.dev.app.ui.add

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.viewModels
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivityAddEverythingBinding
import fxc.dev.app.extensions.loadImage
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.showShortToast
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.detail.DetailEverythingActivity
import fxc.dev.app.ui.scan.ScanEverythingActivity.Companion.KEY_URI_IMAGE_EVERYTHING
import fxc.dev.app.ui.scan.ScanObject
import fxc.dev.app.utils.DeviceUtils
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.app.utils.state.FetchApiState
import fxc.dev.app.widgets.dialog.RewardAdsDialog
import fxc.dev.core.domain.model.response.DetailEverythingResponse
import java.io.File

@AndroidEntryPoint
class AddEverythingActivity : BaseActivity<ActivityAddEverythingBinding, AddEverythingVM>() {

    private var rewardAdsDialog: RewardAdsDialog? = null

    private val image by lazy { intent.getStringExtra(KEY_URI_IMAGE_EVERYTHING) ?: "" }


    override val viewModel: AddEverythingVM by viewModels()

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityAddEverythingBinding.inflate(inflater)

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
        if (image.isNotEmpty()) {
            binding.img.loadImage(image)
        }
    }

    private fun initListener() {
        binding.btnScan.safeClickListener {
            if (viewModel.isSubscribed) {
                detectEverything()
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
                    if (state.data.result.success && !state.data.result.data.isEmptyData()) {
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

    private fun detectEverything() {
        viewModel.detectEverything(this, File(image))
    }

    private fun updateUIScan(isScanning: Boolean) {
        binding.btnScan.isVisible = !isScanning
        binding.llLoading.isVisible = isScanning
        binding.cstFront.isVisible = !isScanning
        binding.tvTitle.isInvisible = isScanning
    }

    private fun navigateToResult(response: DetailEverythingResponse? = null) {
        val intent = Intent(this, DetailEverythingActivity::class.java).apply {
            response?.let {
                putExtra(DetailEverythingActivity.RESPONSE_EVERYTHING, it)
                putExtra(KEY_URI_IMAGE_EVERYTHING, image)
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
                type = ScanObject.EVERYTHING

                setOnPremiumClickListener {
                    showSaleOffInApp {
                        safeDismiss()
                        detectEverything()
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
                            safeDismiss()
                            showRewardedAd { detectEverything() }
                        }
                    )
                }
            }
        }
        rewardAdsDialog?.show(supportFragmentManager)
    }
}
