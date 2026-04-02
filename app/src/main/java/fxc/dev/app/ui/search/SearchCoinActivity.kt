package fxc.dev.app.ui.search

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.AdapterView
import androidx.activity.viewModels
import androidx.appcompat.widget.SearchView
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivitySearchCoinBinding
import fxc.dev.app.extensions.gone
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.touchHideKeyboard
import fxc.dev.app.extensions.visible
import fxc.dev.app.ui.base.ListNativeAdActivity
import fxc.dev.app.ui.detail.DetailCoinActivity
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.app.utils.state.FetchApiState
import fxc.dev.core.domain.model.coin.Coin
import fxc.dev.core.domain.model.country.Countries
import fxc.dev.fox_ads.nativeAd.sufferList
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

@AndroidEntryPoint
class SearchCoinActivity : ListNativeAdActivity<ActivitySearchCoinBinding, SearchCoinVM>() {

    private lateinit var manager: LinearLayoutManager

    private var page = 0

    private var title = ""

    private var country = ""

    private var isLoadMore = false

    private val searchCoinAdapter by lazy {
        SearchCoinAdapter(this@SearchCoinActivity, ::onClick)
    }

    override val viewModel: SearchCoinVM by viewModels()

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivitySearchCoinBinding.inflate(inflater)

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
        setDataSpinner()
        binding.root.touchHideKeyboard(true)
        binding.rvSearch.apply {
            setHasFixedSize(true)
            adapter = searchCoinAdapter
            itemAnimator = null
            manager = LinearLayoutManager(this@SearchCoinActivity)
            layoutManager = manager
        }
    }

    private fun initListener() {
        binding.run {
            btnBack.safeClickListener {
                onBackPressedDispatcher.onBackPressed()
            }

            svSearch.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
                override fun onQueryTextSubmit(query: String?): Boolean {
                    svSearch.clearFocus()
                    query?.let {
                        viewModel.searchCoins(it, country, 0)
                        manager.scrollToPosition(0)
                        title = it
                    }
                    return true
                }

                override fun onQueryTextChange(newText: String?): Boolean {
                    if (newText.isNullOrEmpty()) {
                        title = ""
                        page = 0
                        viewModel.searchCoins(title, country, page)
                        manager.scrollToPosition(0)
                        return true
                    }
                    return false
                }
            })

            spnCountry.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long,
                ) {
                    val item = parent?.getItemAtPosition(position) as Countries
                    country = if (position == 0) "" else item.country
                    viewModel.searchCoins(svSearch.query.toString(), country, 0)
                    manager.scrollToPosition(0)
                }

                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }

            rvSearch.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                    super.onScrollStateChanged(recyclerView, newState)
                    if (!recyclerView.canScrollVertically(RecyclerView.VERTICAL) &&
                        newState == RecyclerView.SCROLL_STATE_IDLE &&
                        viewModel.hasNextPage
                    ) {
                        isLoadMore = true
                        page += 1
                        viewModel.searchCoins(
                            title = title,
                            country = country,
                            page = page,
                        )
                    }
                }
            })
        }
    }

    private fun bindVM() {
        viewModel.run {
            viewModel.searchState
                .combine(nativeAdsFlow) { state, ads ->
                    Pair(state, ads)
                }
                .asLiveData().observe(this@SearchCoinActivity) {
                    val (state, nativeAds) = it
                    when (state) {
                        FetchApiState.Start -> {
                            binding.rvSearch.gone()
//                            if (!isLoadMore) {
                            showShimmer()
//                                binding.tvNoResult.gone()
//                            } else {
//                                binding.rlProgress.visible()
//                            }
                        }

                        is FetchApiState.Success -> {
                            closeShimmer()
                            binding.rvSearch.visible()
//                            binding.rlProgress.gone()
//                            binding.connection.cslConnection.gone()
                            isLoadMore = false
                            state.data.let { coins ->
                                val list = sufferList(coins, emptyList(), 3, 3, 5)
                                searchCoinAdapter.submitList(list)
                                //initAds(getAdsLoad(coins.size, 3, 3, 5))
                                //binding.tvNoResult.isVisible = list.isEmpty()
                            }
                        }

                        is FetchApiState.Failure -> {
                            closeShimmer()
                            // binding.rlProgress.gone()
                        }

                        FetchApiState.Init -> {
                        }
                    }
                }
        }

        viewModel.hasPurchased.asLiveData().observe(this) {
            binding.viewNativeAd.isVisible = !it && !viewModel.isSubscribedAds
        }
    }

    private fun showShimmer() {
        binding.sflLoading.run {
            startShimmer()
            visible()
        }
    }

    private fun closeShimmer() {
        binding.sflLoading.run {
            stopShimmer()
            gone()
        }
    }

    private fun setDataSpinner() {
        viewModel.getCountries(this).onEach {
            val list = it.toMutableList()
            list.add(
                Countries(
                    countryId = "0",
                    country = getString(R.string.all_countries),
                    image = ""
                )
            )
            binding.spnCountry.run {
                adapter = SpinnerAdapter(
                    list.sortedBy { item ->
                        item.countryId.toInt()
                    },
                )
            }
        }.launchIn(lifecycleScope)
    }

    private fun onClick(coin: Coin) {
        showInterstitialAd {
            startActivity(Intent(this, DetailCoinActivity::class.java).apply {
                putExtra(DetailCoinActivity.DETECTED_COIN_KEY, viewModel.getScanCoinFromCoin(coin))
            })
        }
        binding.svSearch.clearFocus()
    }

}
