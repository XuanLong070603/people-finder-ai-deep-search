package fxc.dev.app.ui.detail

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TableLayout
import android.widget.TableRow
import android.widget.TextView
import androidx.activity.viewModels
import androidx.core.content.IntentCompat
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivityDetailStampBinding
import fxc.dev.app.extensions.dp
import fxc.dev.app.extensions.dpToPx
import fxc.dev.app.extensions.gone
import fxc.dev.app.extensions.loadImageStamp
import fxc.dev.app.extensions.resourceColor
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.scan.ScanStampActivity
import fxc.dev.app.utils.LanguageUtils
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.app.utils.state.FetchApiState
import fxc.dev.core.domain.model.stamp.Features
import fxc.dev.core.domain.model.stamp.ScanStamp
import fxc.dev.core.domain.model.stamp.Stamp

@AndroidEntryPoint
class DetailStampActivity : BaseActivity<ActivityDetailStampBinding, DetailStampVM>() {

    private val detectedStamp by lazy {
        IntentCompat.getParcelableExtra(
            intent,
            DETECTED_STAMP_KEY,
            ScanStamp::class.java,
        )
    }

    private val collectionStamp by lazy {
        IntentCompat.getParcelableExtra(
            intent,
            COLLECTION_STAMP_KEY,
            Stamp::class.java
        )
    }

    private var isExist = false

    private var stamp: Stamp? = null

    override val viewModel: DetailStampVM by viewModels()

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityDetailStampBinding.inflate(inflater)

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
        if (detectedStamp == null && collectionStamp == null) {
            finish()
            return
        }

        detectedStamp?.let {
            binding.imgFront.loadImageStamp(it.image)
            viewModel.fetchApiDetails(it.id)
        }

        collectionStamp?.let {
            binding.frameScanAgain.gone()
            binding.imgFront.loadImageStamp(it.image)
            viewModel.fetchApiDetails(it.id)
        }
    }

    private fun initListener() {
        binding.tvScanAgain.safeClickListener {
            showInterstitialAd {
                val intent = Intent(this, ScanStampActivity::class.java)
                startActivity(intent)
                finish()
            }
        }

        binding.btnBack.safeClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.btnAddCollection.safeClickListener {
            stamp?.let {
                if (isExist) {
                    viewModel.deleteStamp(it)
                } else {
                    viewModel.insertStamp(it)
                }
            }
        }
    }

    private fun bindVM() {
        viewModel.detailsApiFlowS.asLiveData().observe(this) { state ->
            when (state) {

                FetchApiState.Init -> {}

                FetchApiState.Start -> {
                    binding.nsDetail.isInvisible = true
                    binding.sflLoading.isVisible = true
                    binding.sflLoading.startShimmer()
                }

                is FetchApiState.Success -> {
                    binding.nsDetail.isInvisible = false
                    binding.sflLoading.isVisible = false
                    binding.sflLoading.stopShimmer()

                    val detail = state.data.result.data

                    detail.let {
                        binding.tvStampName.text = it.title
                        binding.tvStampCountry.text = getString(R.string.country_s, it.country)
                        binding.tvStampIssuedOn.text = getString(R.string.issued_on_s, it.issuedOn)

                        binding.tvStampSize.isVisible = !it.size.isNullOrEmpty()
                        binding.tvStampYear.isVisible = !it.year.isNullOrEmpty()

                        binding.tvStampSize.text = it.size
                        binding.tvStampYear.text = it.year

                        setDataFeature(it.featureData(this))

                        stamp = viewModel.stampDetailToObject(it)
                    }
                }

                is FetchApiState.Failure -> {

                }
            }
        }

        detectedStamp?.let {
            viewModel.checkExist(it.id)
        }

        collectionStamp?.let {
            viewModel.checkExist(it.id)
        }

        viewModel.existItemFlowS.asLiveData().observe(this) {
            val buttonText = if (it) {
                isExist = true
                getString(R.string.remove_from_collection)
            } else {
                isExist = false
                getString(R.string.add_to_my_collection)
            }

            binding.btnAddCollection.text = buttonText
        }

        viewModel.hasPurchased.asLiveData().observe(this) {
            binding.viewNativeAd.isVisible = !it && !viewModel.isSubscribedAds
        }
    }

    private fun setDataFeature(features: List<Features>) {

        val validFeatures = features.filter {
            LanguageUtils.isTextMatchLanguage(
                text = it.value.orEmpty(),
                languageCode = LanguageUtils.getCurrentAppLanguage()
            )
        }

        validFeatures.forEachIndexed { index, feature ->

            val tblRow = TableRow(this)

            val rowParams = TableLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )

            if (index != validFeatures.lastIndex) {
                rowParams.setMargins(0, 0, 0, 12.dpToPx(this))
            }
            tblRow.layoutParams = rowParams

            // Title
            val tvTitle = TextView(this).apply {
                layoutParams = TableRow.LayoutParams(120.dp, TableRow.LayoutParams.MATCH_PARENT)
                text = feature.title
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTextColor(resourceColor(R.color.neutral1))
                typeface = Typeface.create("inter_extra_bold.ttf", Typeface.BOLD)
            }

            // Content
            val tvContent = TextView(this).apply {
                layoutParams = TableRow.LayoutParams(0, TableRow.LayoutParams.WRAP_CONTENT, 1f)
                text = feature.value
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTextColor(resourceColor(R.color.neutral1))
                typeface = Typeface.create("inter_regular.ttf", Typeface.NORMAL)
            }

            tblRow.addView(tvTitle)
            tblRow.addView(tvContent)
            binding.tblFeatureContent.addView(tblRow)
        }
    }

    companion object {
        const val DETECTED_STAMP_KEY = "DETECTED_STAMP_KEY"
        const val COLLECTION_STAMP_KEY = "COLLECTION_STAMP_KEY"
    }
}
