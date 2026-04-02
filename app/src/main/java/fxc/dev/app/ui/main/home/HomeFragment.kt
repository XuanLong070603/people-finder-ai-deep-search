package fxc.dev.app.ui.main.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.asLiveData
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.FragmentHomeBinding
import fxc.dev.app.extensions.openWebPage
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.article.ArticleActivity
import fxc.dev.app.ui.base.BaseFragment
import fxc.dev.app.ui.main.MainActivity
import fxc.dev.app.ui.scan.ScanObject
import fxc.dev.app.ui.subscription.SubscriptionActivity
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.app.utils.state.LocalState
import kotlinx.coroutines.flow.combine

@AndroidEntryPoint
class HomeFragment : BaseFragment<FragmentHomeBinding, HomeVM>() {


    override val viewModel: HomeVM by viewModels()

    private val articleAdapter by lazy {
        ArticleAdapter { article ->
            showInterstitialAd {
                showWarningLeaving {
                    requireActivity().openWebPage(article.url)
                }
            }
        }
    }

    override fun setupViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ) = FragmentHomeBinding.inflate(inflater, container, false)

    override fun init(savedInstanceState: Bundle?) {
        initView()
        initListener()
        bindVM()
    }

    override fun onResume() {
        super.onResume()
        loadSingleNative(binding.viewNativeAd, NativeAdIdUtils.hasMediaId)
        viewModel.reloadIfLanguageChanged()
    }

    private fun initView() {
        binding.rvArticle.apply {
            layoutManager =
                LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            adapter = articleAdapter

            addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    super.onScrolled(recyclerView, dx, dy)
                    val layoutManager = recyclerView.layoutManager as LinearLayoutManager
                    val visibleItemCount = layoutManager.childCount
                    val totalItemCount = layoutManager.itemCount
                    val firstVisibleItemPosition = layoutManager.findFirstVisibleItemPosition()

                    if ((visibleItemCount + firstVisibleItemPosition) >= totalItemCount && firstVisibleItemPosition >= 0) {
                        viewModel.getArticles()
                    }
                }
            })
        }
    }

    private fun initListener() {
        binding.btnIdentify.safeClickListener {
            (activity as? MainActivity)?.checkPermissionScan(ScanObject.COIN)
        }

        binding.lPremium.root.safeClickListener {
            showSaleOffInApp(
                applyExtra = {
                    it.putExtra(SubscriptionActivity.IS_OPEN_FUNCTION, false)
                }
            )
        }

        binding.tvArticle.safeClickListener {
            showInterstitialAd {
                startActivity(Intent(requireActivity(), ArticleActivity::class.java))
            }
        }

        binding.mcvCollectionValue.safeClickListener {
            (activity as? MainActivity)?.goToCollection()
        }
    }

    private fun bindVM() {
        viewModel.articles.asLiveData().observe(this) { articles ->
            articleAdapter.submitList(articles.take(5))
        }

        viewModel.hasPurchased
            .combine(viewModel.coinCollectionState) { hasPurchased, state ->
                Pair(hasPurchased, state)
            }
            .asLiveData().observe(this) { (hasPurchased, state) ->
                when (state) {
                    is LocalState.Success -> {
                        val allCoins = state.data.flatMap { it.coins }
                        binding.tvCollectionValue.text =
                            viewModel.getTotalCollectionValues(allCoins)
                        binding.tvCoins.text = getString(R.string.d_coins_color, allCoins.size)
                        binding.tvIssuer.text = getString(R.string.d_issuer_color, state.data.size)
                        binding.mcvCollectionValue.isVisible = allCoins.isNotEmpty()
                        binding.ivCoin.isVisible = allCoins.isEmpty()
                        binding.tvDesc.isVisible = allCoins.isEmpty()
                    }

                    else -> {}
                }

                binding.viewNativeAd.isVisible = !hasPurchased && !viewModel.isSubscribedAds

                binding.lPremium.root.isVisible = !hasPurchased
            }
    }
}
