package fxc.dev.app.ui.result

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.IntentCompat
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.databinding.ActivityResultStampBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.base.ListNativeAdActivity
import fxc.dev.app.ui.detail.DetailStampActivity
import fxc.dev.app.ui.detail.DetailStampActivity.Companion.DETECTED_STAMP_KEY
import fxc.dev.app.ui.scan.ScanCoinActivity
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.core.domain.model.response.ScanStampResponse
import fxc.dev.fox_ads.nativeAd.sufferList
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf

@AndroidEntryPoint
class ResultStampActivity : ListNativeAdActivity<ActivityResultStampBinding, ResultStampVM>() {

    private val responseStamp by lazy {
        IntentCompat.getParcelableExtra(
            intent,
            RESPONSE_STAMP,
            ScanStampResponse::class.java
        )
    }

    private val scanAdapter by lazy {
        ResultStampAdapter(this) {
            showInterstitialAd {
                val intent = Intent(this, DetailStampActivity::class.java).apply {
                    putExtra(DETECTED_STAMP_KEY, it)
                }
                detailLauncher.launch(intent)
            }
        }
    }

    private val detailLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                startActivity(Intent(this, ScanCoinActivity::class.java))
                finish()
            }
        }

    override val viewModel: ResultStampVM by viewModels()

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityResultStampBinding.inflate(inflater)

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
        binding.rvResult.run {
            setHasFixedSize(true)
            adapter = scanAdapter
        }
    }

    private fun initListener() {
        binding.btnBack.safeClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun bindVM() {
        responseStamp?.let {
            flowOf(it.data).combine(nativeAdsFlow) { data, nativeAds ->
                data to nativeAds
            }.asLiveData().observe(this) { (data, nativeAds) ->
                val stampWithAds = sufferList(data, emptyList(), 1, 3, 5)
                scanAdapter.submitList(stampWithAds)
                //initAds(getAdsLoad(data.size, 1, 3, 3))
                binding.llNoResult.isVisible = data.isEmpty()
            }
        }

        viewModel.hasPurchased.asLiveData().observe(this) {
            binding.viewNativeAd.isVisible = !it && !viewModel.isSubscribedAds
        }
    }

    companion object {
        const val RESPONSE_STAMP = "response_stamp"
    }
}
