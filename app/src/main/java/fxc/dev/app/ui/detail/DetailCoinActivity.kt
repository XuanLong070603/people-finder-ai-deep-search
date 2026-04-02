package fxc.dev.app.ui.detail

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.TableRow
import android.widget.TextView
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivityDetailCoinBinding
import fxc.dev.app.extensions.gone
import fxc.dev.app.extensions.loadCircleImage
import fxc.dev.app.extensions.openWebPage
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.shareMyAppStore
import fxc.dev.app.extensions.showAddCoinSnackBar
import fxc.dev.app.extensions.showShortToast
import fxc.dev.app.extensions.visible
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.sale_offer.SaleOfferActivity
import fxc.dev.app.ui.scan.ScanCoinActivity
import fxc.dev.app.utils.LanguageUtils
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.app.utils.state.FetchApiState
import fxc.dev.app.widgets.dialog.AddCoinDetailDialog
import fxc.dev.app.widgets.dialog.AddToCollectionDialog
import fxc.dev.app.widgets.dialog.grade_coin.GradeCoin
import fxc.dev.core.domain.model.coin.CoinDetail
import fxc.dev.core.domain.model.coin.CollectionCoin
import fxc.dev.core.domain.model.coin.Pricing
import fxc.dev.core.domain.model.coin.ScanCoin
import kotlinx.coroutines.flow.combine

@AndroidEntryPoint
class DetailCoinActivity : BaseActivity<ActivityDetailCoinBinding, DetailCoinVM>() {

    private var coinDetail: CoinDetail? = null

    private var dialogAddCoinDetail: AddCoinDetailDialog? = null

    private var dialogAddToCollectionDialog: AddToCollectionDialog? = null

    private val detectedCoin by lazy {
        IntentCompat.getParcelableExtra(
            intent,
            DETECTED_COIN_KEY,
            ScanCoin::class.java,
        )
    }

    private val collectionCoin by lazy {
        IntentCompat.getParcelableExtra(
            intent,
            COLLECTION_COIN_KEY,
            CollectionCoin::class.java
        )
    }

    private val priceAdapter by lazy { PriceAdapter(::goToPlatform) }

    private var pricingList = listOf<Pricing>()

    private var coin: CollectionCoin? = null

    override val viewModel: DetailCoinVM by viewModels()

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityDetailCoinBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        initView()
        initListener()
        bindVM()
    }

    override fun onResume() {
        super.onResume()
        loadSingleNative(
            listOf(
                Triple(binding.viewNativeAdTop, NativeAdIdUtils.hasMediaId, false),
                Triple(binding.viewNativeAdBottom, NativeAdIdUtils.hasMediaId, false)
            )
        )
    }

    private fun initView() {
        if (detectedCoin == null && collectionCoin == null) {
            finish()
            return
        }

        detectedCoin?.let {
            viewModel.getDetailCoin(it.id)
        }

        collectionCoin?.let {
            binding.mcvEditInfo.visible()
            binding.mcvAddToCollection.gone()
            coin = it
            loadCoin(it.detail)
            coinDetail = it.detail
            loadEditCoin(it)
            //viewModel.getDetailCoin(it.coin.id)
        }
    }

    private fun initListener() {
        binding.mcvScanAgain.safeClickListener {
            showInterstitialAd {
                val intent = Intent(this, ScanCoinActivity::class.java)
                startActivity(intent)
                finish()
            }
        }

        binding.btnBack.safeClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.mcvShare.safeClickListener {
            shareMyAppStore()
        }

        binding.rvPrice.run {
            adapter = priceAdapter
            itemAnimator = null
        }

        binding.tvSeeAll.safeClickListener {
            startActivity(Intent(this, SaleOfferActivity::class.java).apply {
                putParcelableArrayListExtra(SaleOfferActivity.PRICING_LIST, ArrayList(pricingList))
            })
        }

        binding.mcvAddToCollection.safeClickListener {
            if (dialogAddCoinDetail == null) {
                dialogAddCoinDetail = coin?.let { it ->
                    AddCoinDetailDialog(this, it).apply {
                        setOnAddCoinDetailListener {
                            if (dialogAddToCollectionDialog == null) {
                                dialogAddToCollectionDialog =
                                    AddToCollectionDialog(
                                        this@DetailCoinActivity,
                                        this@DetailCoinActivity,
                                        it
                                    ).apply {
                                        setOnNewCollectionListener {
                                            safeDismiss()
                                            binding.root.showAddCoinSnackBar()
                                        }
                                    }
                            }
                            dialogAddToCollectionDialog?.show()
                            safeDismiss()
                        }
                    }
                }
            }
            dialogAddCoinDetail?.show()
        }

        binding.mcvEditInfo.safeClickListener {
            if (dialogAddCoinDetail == null) {
                dialogAddCoinDetail = coin?.let { it ->
                    AddCoinDetailDialog(this, it).apply {
                        setOnAddCoinDetailListener {
                            viewModel.updateCoinInCollection(it.collectionId, it) {
                                loadEditCoin(it)
                                safeDismiss()
                            }
                        }
                    }
                }
            }
            dialogAddCoinDetail?.show()
        }
    }

    private fun bindVM() {
        viewModel.detailState.asLiveData().observe(this) { state ->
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
                    coin = detectedCoin?.let {
                        viewModel.getCollectionCoinByScanCoinDetail(
                            state.data.result.data,
                            it
                        )
                    }
                    coin?.let { viewModel.addCoinToHistory(it) }
                    loadCoin(state.data.result.data)

                    coinDetail = state.data.result.data
                }

                is FetchApiState.Failure -> {
                    showShortToast(getString(R.string.check_internet))
                    finish()
                    return@observe
                }
            }
        }

        viewModel.hasPurchased.combine(
            viewModel.detailState
        ) { isPurchased, state ->
            Pair(isPurchased, state)
        }.asLiveData().observe(this) {

            val fetchResultSuccess = it.second is FetchApiState.Success

            binding.viewNativeAdTop.isVisible = !it.first && fetchResultSuccess

            binding.viewNativeAdBottom.isVisible = !it.first && fetchResultSuccess
        }
    }

    private fun loadCoin(scanCoinDetail: CoinDetail) {
        binding.tvCoinName.text = scanCoinDetail.coinName

        binding.imgFront.loadCircleImage(scanCoinDetail.images[0])

        binding.imgReverse.loadCircleImage(scanCoinDetail.images[1])

        binding.tvCoinValue.text =
            viewModel.getTotalCollectionValues(listOf(scanCoinDetail.pricingReference.toString()))

        binding.tvSaleOffer.isVisible = scanCoinDetail.isPricing

        binding.tvSeeAll.isVisible = scanCoinDetail.isPricing

        binding.tvYear.text = scanCoinDetail.year

        pricingList = scanCoinDetail.prices

        priceAdapter.submitList(scanCoinDetail.prices)

        binding.tvInfo.isVisible = !scanCoinDetail.pricingExplanation.isNullOrBlank()

        binding.frameInfo.isVisible = !scanCoinDetail.pricingExplanation.isNullOrBlank()

        binding.tvInfoValue.text = scanCoinDetail.pricingExplanation

        binding.tvCountry.text = scanCoinDetail.origin.country

        setGrade(GradeCoin.fromAbbrev(scanCoinDetail.gradingLevel))

        addDynamicRows(scanCoinDetail)
    }

    private fun loadEditCoin(collectionCoin: CollectionCoin){
        binding.tvCoinName.text = collectionCoin.title

        binding.tvYear.text = collectionCoin.year

        binding.tvInfoValue.text = collectionCoin.description

        binding.tvCoinValue.text =
            viewModel.getTotalCollectionValues(listOf(collectionCoin.pricingReference))

        setGrade(GradeCoin.fromAbbrev(collectionCoin.gradingLevel))
    }

    private fun addDynamicRows(scanCoinDetail: CoinDetail) {
        val features = mapOf(
            getString(R.string.minted_by) to scanCoinDetail.origin.mintedBy,
            getString(R.string.obverse_design) to scanCoinDetail.origin.observeDesign,
            getString(R.string.inscription) to scanCoinDetail.origin.inscription,

            getString(R.string.standard_composition) to scanCoinDetail.materialAndComposition.standardComposition,
            getString(R.string.weight) to scanCoinDetail.materialAndComposition.weight,
            getString(R.string.diameter) to scanCoinDetail.materialAndComposition.diameter,

            getString(R.string.face_value) to scanCoinDetail.collectorValue.faceValue,
            getString(R.string.circulated_value) to scanCoinDetail.collectorValue.circulatedValue,
            getString(R.string.uncirculated_value_or_proof_condition)
                    to scanCoinDetail.collectorValue.unCirculatedValueOrProofCondition
        )

        val table = binding.tlOrigin

        if (table.childCount > 3) {
            table.removeViews(3, table.childCount - 3)
        }

        val validFeatures = features.filter { (_, value) ->
            !value.isNullOrBlank() &&
                    LanguageUtils.isTextMatchLanguage(
                        text = value,
                        languageCode = LanguageUtils.getCurrentAppLanguage()
                    )
        }

        validFeatures.forEach { (title, value) ->

            val row = TableRow(this).apply {
                setPadding(0, resources.getDimensionPixelSize(R.dimen.dimen_12), 0, 0)
            }

            val tvTitle = TextView(this).apply {
                layoutParams = TableRow.LayoutParams(0, TableRow.LayoutParams.WRAP_CONTENT, 4f)
                text = title
                setTextColor(
                    ContextCompat.getColor(
                        this@DetailCoinActivity,
                        R.color.neutral1
                    )
                )
                textSize = 14f
                typeface =
                    ResourcesCompat.getFont(this@DetailCoinActivity, R.font.inter_bold)
            }

            val tvValue = TextView(this).apply {
                layoutParams = TableRow.LayoutParams(0, TableRow.LayoutParams.WRAP_CONTENT, 6f)
                text = value
                setTextColor(
                    ContextCompat.getColor(
                        this@DetailCoinActivity,
                        R.color.neutral1
                    )
                )
                textSize = 14f
                typeface =
                    ResourcesCompat.getFont(this@DetailCoinActivity, R.font.inter_regular)
            }

            row.addView(tvTitle)
            row.addView(tvValue)

            table.addView(row)
        }
    }

    fun setGrade(gradeCoin: GradeCoin) {
        binding.mcvGrade.setCardBackgroundColor(resources.getColor(gradeCoin.color, null))
        binding.tvGrade.text = gradeCoin.abbrev
    }

    private fun goToPlatform(pricing: Pricing) {
        pricing.platform?.let {
            showWarningLeaving {
                openWebPage(it)
            }
        }
    }

    companion object {
        const val DETECTED_COIN_KEY = "DETECTED_COIN_KEY"
        const val COLLECTION_COIN_KEY = "COLLECTION_COIN_KEY"
    }
}
