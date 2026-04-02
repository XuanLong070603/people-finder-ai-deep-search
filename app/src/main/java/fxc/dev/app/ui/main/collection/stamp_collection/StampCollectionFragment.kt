package fxc.dev.app.ui.main.collection.stamp_collection

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.asLiveData
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.databinding.FragmentStampCollectionBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.base.ListNativeAdFragment
import fxc.dev.app.ui.detail.DetailStampActivity
import fxc.dev.app.ui.main.MainActivity
import fxc.dev.app.ui.scan.ScanObject
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.app.utils.state.LocalState
import fxc.dev.core.domain.model.stamp.Stamp
import fxc.dev.fox_ads.nativeAd.sufferList
import kotlinx.coroutines.flow.combine

@AndroidEntryPoint
class StampCollectionFragment :
    ListNativeAdFragment<FragmentStampCollectionBinding, StampCollectionVM>() {

    private val collectionAdapter by lazy {
        StampCollectionAdapter(requireActivity(), ::onClick, ::onDeleteClicked)
    }

    override val viewModel: StampCollectionVM by viewModels()

    override fun setupViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ) = FragmentStampCollectionBinding.inflate(inflater, container, false)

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
        binding.rvStampCollection.run {
            itemAnimator = null
            adapter = collectionAdapter
        }
    }

    private fun initListener() {
        binding.mcvAddStamp.safeClickListener {
            (activity as? MainActivity)?.checkPermissionScan(ScanObject.STAMP)
        }
    }

    private fun bindVM() {
        viewModel.stampCollectionState
            .combine(nativeAdsFlow) { state, ads ->
                Pair(state, ads)
            }
            .asLiveData().observe(this) {
                val (state, nativeAds) = it
                when (state) {
                    is LocalState.Success -> {
                        val collectiblesWithAds =
                            sufferList(state.data, emptyList(), startAdIndex = 3, offset = 3)
                        collectionAdapter.submitList(collectiblesWithAds)
                        initAds(getAdsLoad(state.data.size, 3, 3))
                        //initAds(getAdsLoad(state.data.size, 3, 3))

                        binding.llEmpty.isVisible = state.data.isEmpty()
                    }

                    else -> {}
                }
            }

        viewModel.hasPurchased
            .combine(viewModel.stampCollectionState) { hasPurchased, state ->
                Pair(hasPurchased, state)
            }.asLiveData().observe(this) {
                val (hasPurchased, _) = it
                binding.viewNativeAd.isVisible = !hasPurchased && !viewModel.isSubscribedAds
            }
    }

    private fun onClick(stamp: Stamp) {
        showInterstitialAd {
            startActivity(Intent(requireActivity(), DetailStampActivity::class.java).apply {
                putExtra(DetailStampActivity.COLLECTION_STAMP_KEY, stamp)
            })
        }
    }

    private fun onDeleteClicked(stamp: Stamp) {
        viewModel.deleteStamp(stamp)
    }

    companion object {
        @JvmStatic
        fun newInstance() = StampCollectionFragment()
    }
}
