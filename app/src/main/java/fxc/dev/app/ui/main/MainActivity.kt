package fxc.dev.app.ui.main

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.graphics.Insets
import androidx.lifecycle.asLiveData
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.databinding.ActivityMainBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.subscription.SubscriptionActivity
import fxc.dev.app.widgets.dialog.ExitDialog
import fxc.dev.common.utils.inAppUpdate.checkInAppUpdate

@AndroidEntryPoint
class MainActivity : BaseActivity<ActivityMainBinding, MainVM>() {

    override val viewModel: MainVM by viewModels()

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun setupViewBinding(inflater: LayoutInflater) = ActivityMainBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        onBackPressedDispatcher.addCallback(this) {
            ExitDialog(this@MainActivity).show()
        }
        checkInAppUpdate()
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
    }

    private fun initListener() {
        binding.ivPremium.safeClickListener {
            showSaleOffInApp(
                applyExtra = {
                    it.putExtra(SubscriptionActivity.IS_OPEN_FUNCTION, false)
                }
            )
        }
    }

    private fun bindVM() {
        viewModel.hasPurchased.asLiveData().observe(this) {
            binding.ivPremium.visibility = if (it) android.view.View.GONE else android.view.View.VISIBLE
        }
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
