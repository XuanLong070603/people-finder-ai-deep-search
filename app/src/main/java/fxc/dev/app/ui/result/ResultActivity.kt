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
import fxc.dev.app.databinding.ActivityResultBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.base.ListNativeAdActivity
import fxc.dev.app.ui.detail.DetailActivity
import fxc.dev.app.ui.detail.DetailActivity.Companion.DETECTED_COIN_KEY
import fxc.dev.app.ui.scan.ScanActivity
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.core.domain.model.response.ScanCoinResponse
import fxc.dev.fox_ads.nativeAd.sufferList
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf

@AndroidEntryPoint
class ResultActivity : ListNativeAdActivity<ActivityResultBinding, ResultVM>() {

    override val viewModel: ResultVM by viewModels()

    private val responseCoin by lazy {
        IntentCompat.getParcelableExtra(
            intent,
            RESPONSE_COIN,
            ScanCoinResponse::class.java
        )
    }

    private val scanAdapter by lazy {
        ResultAdapter(this) {
            showInterstitialAd {
                val intent = Intent(this, DetailActivity::class.java).apply {
                    putExtra(DETECTED_COIN_KEY, it)
                }
                detailLauncher.launch(intent)
            }
        }
    }

    private val detailLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                startActivity(Intent(this, ScanActivity::class.java))
                finish()
            }
        }

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityResultBinding.inflate(inflater)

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
        responseCoin?.let {
            flowOf(it.data).combine(nativeAdsFlow) { data, nativeAds ->
                data to nativeAds
            }.asLiveData().observe(this) { (data, nativeAds) ->
                val coinWithAds = sufferList(data, nativeAds, 1, 3, 5)
                scanAdapter.submitList(coinWithAds)
                //initAds(getAdsLoad(data.size, 1, 3, 3))
                binding.llNoResult.isVisible = data.isEmpty()
            }
        }

        viewModel.hasPurchased.asLiveData().observe(this) {
            binding.viewNativeAd.isVisible = !it
        }
    }

    companion object {
        const val RESPONSE_COIN = "response_coin"
    }
}
