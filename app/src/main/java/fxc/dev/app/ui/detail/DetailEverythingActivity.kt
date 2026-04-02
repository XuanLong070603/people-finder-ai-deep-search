package fxc.dev.app.ui.detail

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.viewModels
import androidx.core.content.IntentCompat
import androidx.core.graphics.Insets
import androidx.core.net.toUri
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivityDetailEverythingBinding
import fxc.dev.app.extensions.dpToPx
import fxc.dev.app.extensions.gone
import fxc.dev.app.extensions.loadImage
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.setMargin
import fxc.dev.app.extensions.showShortToast
import fxc.dev.app.extensions.visible
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.chat.ChatEverythingActivity
import fxc.dev.app.ui.chat.ChatEverythingActivity.Companion.IMAGE_URI
import fxc.dev.app.ui.chat.ChatEverythingActivity.Companion.LIST_SUGGESTION
import fxc.dev.app.ui.scan.ScanEverythingActivity
import fxc.dev.app.ui.scan.ScanEverythingActivity.Companion.KEY_URI_IMAGE_EVERYTHING
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.core.domain.model.everything.EverythingDetail
import fxc.dev.core.domain.model.response.DetailEverythingResponse
import kotlinx.coroutines.flow.flowOf

@AndroidEntryPoint
class DetailEverythingActivity :
    BaseActivity<ActivityDetailEverythingBinding, DetailEverythingVM>() {

    private val responseEverything by lazy {
        IntentCompat.getParcelableExtra(
            intent,
            RESPONSE_EVERYTHING,
            DetailEverythingResponse::class.java
        )
    }

    private var listSuggestion: List<String> = emptyList()

    private var imageUrl: String = ""

    override val viewModel: DetailEverythingVM by viewModels()

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityDetailEverythingBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        initView()
        initListener()
        bindVM()
    }

    override fun onResume() {
        super.onResume()
        loadSingleNative(binding.viewNativeAd, NativeAdIdUtils.hasMediaId)
    }

    override fun applyInsets(insets: Insets) {
        super.applyInsets(insets)
        binding.root.setPadding(insets.left, 0, insets.right, 0)

        binding.btnBack.setMargin(top = insets.top + 4.dpToPx(this))

        binding.cvFeat.setMargin(bottom = insets.bottom)
    }

    private fun initView() {
        val uriPath =
            intent.extras?.getString(KEY_URI_IMAGE_EVERYTHING)?.toUri()?.path.toString()

        binding.sivObject.loadImage(uriPath)
    }

    private fun initListener() {
        binding.btnScanAgain.safeClickListener {
            showInterstitialAd {
                val intent = Intent(this, ScanEverythingActivity::class.java)
                startActivity(intent)
                finish()
            }
        }

        binding.btnBack.safeClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.btnAIDeepExplore.setOnClickListener {
            if (responseEverything != null) {
                startActivity(Intent(this, ChatEverythingActivity::class.java).apply {
                    putStringArrayListExtra(LIST_SUGGESTION, ArrayList(listSuggestion))
                    putExtra(IMAGE_URI, imageUrl)
                })
            } else {
                showShortToast(getString(R.string.available_after_successful_scan))
            }
        }
    }

    private fun bindVM() {
        responseEverything?.let {
            flowOf(it.data).asLiveData().observe(this) { data ->
                binding.nsvResult.visible()
                binding.llNoResult.gone()
                loadData(data)
            }
        }

        viewModel.hasPurchased.asLiveData().observe(this) {
            binding.viewNativeAd.isVisible = !it && !viewModel.isSubscribedAds
        }
    }

    private fun loadData(scanEverythingDetail: EverythingDetail) {
        binding.tvTitle.text = scanEverythingDetail.title
        binding.tvDescription.text = scanEverythingDetail.introduction
        listSuggestion = scanEverythingDetail.suggestedQuestions
        imageUrl = scanEverythingDetail.imageUrl
    }

    companion object {
        const val RESPONSE_EVERYTHING = "response_everything"
    }
}
