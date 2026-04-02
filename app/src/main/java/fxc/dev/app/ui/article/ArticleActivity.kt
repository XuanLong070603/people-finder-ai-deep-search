package fxc.dev.app.ui.article

import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.viewModels
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import androidx.recyclerview.widget.LinearLayoutManager
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.databinding.ActivityArticlesBinding
import fxc.dev.app.extensions.openWebPage
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.utils.NativeAdIdUtils

@AndroidEntryPoint
class ArticleActivity : BaseActivity<ActivityArticlesBinding, ArticleVM>() {

    override val viewModel: ArticleVM by viewModels()

    private val articleAdapter by lazy {
        ArticleAdapter { article ->
            showInterstitialAd {
                showWarningLeaving {
                    openWebPage(article.url)
                }
            }
        }
    }

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityArticlesBinding.inflate(inflater)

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
        binding.rvArticles.apply {
            layoutManager = LinearLayoutManager(this@ArticleActivity)
            adapter = articleAdapter
        }
    }

    private fun initListener() {
        binding.btnBack.safeClickListener {
            finish()
        }
    }

    private fun bindVM() {
        viewModel.articles.asLiveData().observe(this) {
            articleAdapter.submitList(it)
        }

        viewModel.hasPurchased.asLiveData().observe(this) {
            binding.viewNativeAd.isVisible = !it && !viewModel.isSubscribedAds
        }
    }
}
