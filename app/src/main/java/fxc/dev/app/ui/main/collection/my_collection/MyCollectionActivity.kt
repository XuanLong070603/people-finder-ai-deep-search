package fxc.dev.app.ui.main.collection.my_collection

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivityMyCollectionBinding
import fxc.dev.app.extensions.gotoSettingPermission
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.showMessageConfirm
import fxc.dev.app.ui.base.ListNativeAdActivity
import fxc.dev.app.ui.detail.DetailCoinActivity
import fxc.dev.app.ui.history.HistoryAdapter
import fxc.dev.app.ui.scan.ScanCoinActivity
import fxc.dev.app.ui.tip.TipCoinActivity
import fxc.dev.app.utils.AppPref
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.app.utils.state.LocalState
import fxc.dev.core.domain.model.coin.CollectionCoin
import fxc.dev.fox_ads.nativeAd.sufferList
import kotlinx.coroutines.flow.combine
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@AndroidEntryPoint
class MyCollectionActivity :
    ListNativeAdActivity<ActivityMyCollectionBinding, MySingleCollectionVM>() {

    override val viewModel: MySingleCollectionVM by viewModels()

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            showNextScreen()
        } else {
            showMessageConfirm(
                getString(R.string.rationale_camera), listenerYes = {
                    gotoSettingPermission()
                }
            )
        }
    }

    private val collectionId by lazy {
        intent.getLongExtra(COLLECTION_ID, -1)
    }

    private val mySingleCollectionAdapter by lazy {
        HistoryAdapter(this, ::onItemClicked, ::onDeleteClicked)
    }

    private val coinLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            viewModel.getCollectionById(collectionId)
        }

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityMyCollectionBinding.inflate(inflater)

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
        binding.rvCoins.run {
            itemAnimator = null
            adapter = mySingleCollectionAdapter
        }
    }

    private fun initListener() {
        binding.btnBack.safeClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.mcvAddCoin.safeClickListener {
            checkPermissionScan()
        }
    }

    private fun bindVM() {
        viewModel.getCollectionById(collectionId)

        viewModel.collectionState.combine(
            nativeAdsFlow
        ) { state, ads ->
            Pair(state, ads)
        }.asLiveData().observe(this) { (state, ads) ->
            when (state) {
                is LocalState.Success -> {
                    binding.tvTitle.text = state.data.name

                    mySingleCollectionAdapter.submitList(
                        sufferList(
                            state.data.coins,
                            emptyList(),
                            startAdIndex = 3,
                            offset = 3
                        )
                    )

//                    initAds(
//                        getAdsLoad(
//                            itemCount = state.data.coins.size,
//                            startAdIndex = 3,
//                            offset = 3
//                        )
//                    )

                    val formatted = Instant.ofEpochMilli(state.data.createdAt)
                        .atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("MMMM dd, yyyy", Locale.ENGLISH))

                    binding.tvDateCollection.text = formatted
                }

                else -> {}
            }
        }

        viewModel.hasPurchased.asLiveData().observe(this) {
            binding.viewNativeAd.isVisible = !it && !viewModel.isSubscribedAds
        }
    }

    fun checkPermissionScan() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) {
            showNextScreen()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun showNextScreen() {
        if (viewModel.isSubscribed || AppPref.isFirstContainAdClick) {
            startActivity(
                Intent(
                    this,
                    ScanCoinActivity::class.java
                )
            )
            AppPref.isFirstContainAdClick = false
        } else {
            showInterstitialAd {
                startActivity(
                    Intent(
                        this,
                        TipCoinActivity::class.java
                    )
                )
            }
        }
    }

    private fun onItemClicked(item: CollectionCoin) {
        coinLauncher.launch(
            Intent(this, DetailCoinActivity::class.java).apply {
                putExtra(DetailCoinActivity.COLLECTION_COIN_KEY, item)
            }
        )
    }

    private fun onDeleteClicked(item: CollectionCoin) {
        viewModel.deleteCoinInCollection(item.id)
    }

    companion object {
        const val COLLECTION_ID = "COLLECTION_ID"
    }
}
