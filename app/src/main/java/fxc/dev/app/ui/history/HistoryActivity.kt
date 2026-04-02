package fxc.dev.app.ui.history

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.viewModels
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivityHistoryBinding
import fxc.dev.app.ui.base.ListNativeAdActivity
import fxc.dev.app.ui.detail.DetailCoinActivity
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.app.utils.state.LocalState
import fxc.dev.core.domain.model.coin.CollectionCoin
import fxc.dev.fox_ads.nativeAd.sufferList
import kotlinx.coroutines.flow.combine
import java.util.Locale

@AndroidEntryPoint
class HistoryActivity : ListNativeAdActivity<ActivityHistoryBinding, HistoryVM>() {

    private val mySingleCollectionAdapter by lazy {
        HistoryAdapter(this, ::onItemClicked, ::onDeleteClicked)
    }

    override val viewModel: HistoryVM by viewModels()

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityHistoryBinding.inflate(inflater)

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
        binding.rvHistory.run {
            itemAnimator = null
            adapter = mySingleCollectionAdapter
        }
    }

    private fun initListener() {
        binding.btnBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun bindVM() {
        viewModel.historyState.combine(
            nativeAdsFlow
        ) { state, ads ->
            Pair(state, ads)
        }.asLiveData().observe(this) { (state, ads) ->
            when (state) {
                is LocalState.Success -> {
                    mySingleCollectionAdapter.submitList(
                        sufferList(state.data, emptyList(), startAdIndex = 3, offset = 3)
                    )

                    //initAds(getAdsLoad(state.data.size, 3, 3))

                    binding.tvAllHistoryCoins.text =
                        getString(R.string.all_coins_s, state.data.size.formatMinTwoDigits())

                    val isEmpty = state.data.isEmpty()
                    binding.tvAllHistoryCoins.isVisible = !isEmpty
                    binding.llEmpty.isVisible = isEmpty
                    binding.rvHistory.isVisible = !isEmpty
                }

                else -> {}
            }
        }

        viewModel.hasPurchased.asLiveData().observe(this) {
            binding.viewNativeAd.isVisible = !it && !viewModel.isSubscribedAds
        }
    }

    private fun onItemClicked(item: CollectionCoin) {
        startActivity(Intent(this, DetailCoinActivity::class.java).apply {
            putExtra(DetailCoinActivity.DETECTED_COIN_KEY, item.coin)
        })
    }

    private fun onDeleteClicked(item: CollectionCoin) {
        viewModel.deleteHistory(item)
    }

    fun Int.formatMinTwoDigits(): String {
        return String.format(Locale.getDefault(), "%02d", this)
    }
}
