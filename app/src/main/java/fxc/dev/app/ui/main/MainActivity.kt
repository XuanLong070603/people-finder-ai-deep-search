package fxc.dev.app.ui.main

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.graphics.Insets
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivityMainBinding
import fxc.dev.app.extensions.fadeStartActivity
import fxc.dev.app.extensions.gone
import fxc.dev.app.extensions.gotoSettingPermission
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.showMessageConfirm
import fxc.dev.app.extensions.visible
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.scan.ScanActivity
import fxc.dev.app.ui.search.SearchActivity
import fxc.dev.app.ui.setting.SettingActivity
import fxc.dev.app.ui.subscription.SubscriptionActivity
import fxc.dev.app.ui.tip.TipActivity
import fxc.dev.app.utils.AppPref
import fxc.dev.app.widgets.dialog.ExitDialog

@AndroidEntryPoint
class MainActivity : BaseActivity<ActivityMainBinding, MainVM>() {

    override val viewModel: MainVM by viewModels()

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

    private val pagerAdapter by lazy(LazyThreadSafetyMode.NONE) {
        MainViewpagerAdapter(this)
    }

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted -> }

    override fun setupViewBinding(inflater: LayoutInflater) = ActivityMainBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        onBackPressedDispatcher.addCallback(this) {
            ExitDialog(this@MainActivity).show()
        }
        initView()
        initListener()
        bindVM()
        askNotificationPermission()
    }

    override fun applyInsets(insets: Insets) {
        super.applyInsets(insets)
        binding.root.setPadding(insets.left, insets.top, insets.right, 0)
    }

    private fun initView() {
        binding.vpMain.apply {
            adapter = pagerAdapter
            offscreenPageLimit = 4
            isUserInputEnabled = false
        }
    }

    private fun initListener() {
        binding.ivPremium.safeClickListener {
            startActivity(Intent(this, SubscriptionActivity::class.java))
        }

        binding.btnSearch.safeClickListener {
            showInterstitialAd {
                startActivity(Intent(this, SearchActivity::class.java))
            }
        }

        binding.btnSetting.safeClickListener {
            showInterstitialBackwardAd {
                startActivity(Intent(this, SettingActivity::class.java))
            }
        }

        binding.btnScan.safeClickListener {
            checkPermissionScan()
        }

        binding.bottomNavView.setOnItemSelectedListener {
            when (it.itemId) {
                R.id.itemHome -> {
                    binding.vpMain.setCurrentItem(0, false)
                    binding.root.setBackgroundResource(R.drawable.bg_home)
                    binding.btnSearch.visible()
                    true
                }

                R.id.itemDummy -> {
                    false
                }

                R.id.itemCoinCollection -> {
                    binding.vpMain.setCurrentItem(2, false)
                    binding.root.setBackgroundResource(R.drawable.bg_main)
                    binding.btnSearch.gone()
                    true
                }

                else -> false
            }
        }
    }

    private fun bindVM() {
        viewModel.hasPurchased.asLiveData().observe(this) {
            binding.ivPremium.isVisible = !it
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
            fadeStartActivity(
                Intent(
                    this,
                    ScanActivity::class.java
                )
            )
            AppPref.isFirstContainAdClick = false
        } else {
            showInterstitialAd {
                startActivity(
                    Intent(
                        this,
                        TipActivity::class.java
                    )
                )
            }
        }
    }

    fun goToCollection(){
        binding.bottomNavView.selectedItemId = R.id.itemCoinCollection
    }

    private fun askNotificationPermission() {
        // This is only necessary for API level >= 33 (TIRAMISU)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                // FCM SDK (and your app) can post notifications.
            } else if (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                // TODO: display an educational UI explaining to the user the features that will be enabled
                //       by them granting the POST_NOTIFICATION permission. This UI should provide the user
                //       "OK" and "No thanks" buttons. If the user selects "OK," directly request the permission.
                //       If the user selects "No thanks," allow the user to continue without notifications.
            } else {
                // Directly ask for the permission
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
