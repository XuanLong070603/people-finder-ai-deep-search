package fxc.dev.app.ui.main.collection.history

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.asLiveData
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.FragmentHistoryBinding
import fxc.dev.app.ui.base.ListNativeAdFragment
import fxc.dev.app.ui.detail.DetailActivity
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.app.utils.state.LocalState
import fxc.dev.core.domain.model.CollectionCoin
import fxc.dev.fox_ads.nativeAd.sufferList
import kotlinx.coroutines.flow.combine
import java.util.Locale

@AndroidEntryPoint

class HistoryFragment : ListNativeAdFragment<FragmentHistoryBinding, HistoryVM>() {

    override val viewModel: HistoryVM by viewModels()

    private val mySingleCollectionAdapter by lazy {
        HistoryAdapter(requireActivity(), ::onItemClicked, ::onDeleteClicked)
    }

    override fun setupViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ) = FragmentHistoryBinding.inflate(inflater, container, false)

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

    private fun initListener() {}

    private fun bindVM() {
        viewModel.historyState.combine(
            nativeAdsFlow
        ) { state, ads ->
            Pair(state, ads)
        }.asLiveData().observe(this) { (state, ads) ->
            when (state) {
                is LocalState.Success -> {
                    mySingleCollectionAdapter.submitList(
                        sufferList(state.data, ads, startAdIndex = 3, offset = 3)
                    )

                    //initAds(getAdsLoad(state.data.size, 3, 3))

                    binding.tvAllHistoryCoins.text =
                        getString(R.string.all_coins_s, state.data.size.formatMinTwoDigits())
                }

                else -> {}
            }
        }

        viewModel.hasPurchased.asLiveData().observe(this) {
            binding.viewNativeAd.isVisible = !it
        }
    }

    private fun onItemClicked(item: CollectionCoin) {
        startActivity(Intent(requireActivity(), DetailActivity::class.java).apply {
            putExtra(DetailActivity.DETECTED_COIN_KEY, item.coin)
        })
    }

    private fun onDeleteClicked(item: CollectionCoin) {
        viewModel.deleteHistory(item)
    }

    fun Int.formatMinTwoDigits(): String {
        return String.format(Locale.getDefault(), "%02d", this)
    }

    companion object {
        @JvmStatic
        fun newInstance() = HistoryFragment()
    }
}
