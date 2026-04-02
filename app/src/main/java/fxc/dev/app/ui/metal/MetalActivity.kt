package fxc.dev.app.ui.metal

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.view.LayoutInflater
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.core.graphics.toColorInt
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivityMetalBinding
import fxc.dev.app.extensions.gotoSettingPermission
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.showMessageConfirm
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.metal.axis_detail.AxisDetailActivity
import fxc.dev.app.ui.metal.camera.CameraActivity
import fxc.dev.app.ui.metal.gauge_view.GaugeViewActivity
import fxc.dev.app.ui.metal.signal_graph.SignalGraphActivity
import fxc.dev.app.ui.metal.tutorial.TutorialActivity
import fxc.dev.app.ui.subscription.SubscriptionActivity
import fxc.dev.app.utils.NativeAdIdUtils
import kotlinx.coroutines.flow.combine

@AndroidEntryPoint
class MetalActivity : BaseActivity<ActivityMetalBinding, MetalVM>() {

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startActivity(Intent(this, CameraActivity::class.java))
        } else {
            showMessageConfirm(
                getString(R.string.rationale_camera), listenerYes = {
                    gotoSettingPermission()
                }
            )
        }
    }

    private var isNotSupportSensor = false

    override val viewModel: MetalVM by viewModels()

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityMetalBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        initView()
        initListener()
        bindVM()
    }

    override fun onStart() {
        super.onStart()
        viewModel.startDetection()
    }

    override fun onResume() {
        super.onResume()
        loadSingleNative(binding.viewNativeAd, NativeAdIdUtils.hasMediaId)
    }

    private fun initView() {}

    private fun initListener() {
        if (intent.getBooleanExtra(IS_SHOW_GUIDE, false) && !viewModel.isSubscribed) {
            startActivity(Intent(this, TutorialActivity::class.java))
        }

        binding.btnPremium.safeClickListener {
            startActivity(Intent(this, SubscriptionActivity::class.java))
        }

        binding.btnBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.ivFlash.setOnClickListener {
            viewModel.toggleFlash()
        }

        binding.ivSound.setOnClickListener {
            viewModel.toggleSound()
        }

        binding.ivVibrate.setOnClickListener {
            viewModel.toggleVibrate()
        }

        binding.ivTutorial.safeClickListener {
            startActivity(Intent(this, TutorialActivity::class.java))
        }

        binding.mcvAnalogMeter.safeClickListener {
            startActivity(Intent(this, GaugeViewActivity::class.java))
        }

        binding.mcvCamera.safeClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED
            ) {
                startActivity(Intent(this, CameraActivity::class.java))
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }

        binding.mcvDigitalMeter.safeClickListener {
            checkSubscription {
                startActivity(Intent(this, AxisDetailActivity::class.java))
            }
        }

        binding.mcvByGraph.safeClickListener {
            checkSubscription {
                startActivity(Intent(this, SignalGraphActivity::class.java))
            }
        }
    }

    private fun bindVM() {
        MetalState.flashState.asLiveData().observe(this) {
            binding.ivFlash.setImageResource(
                if (it) R.drawable.ic_bolt_slash_2 else R.drawable.ic_bolt_slash
            )
        }

        MetalState.soundState.asLiveData().observe(this) {
            binding.ivSound.setImageResource(
                if (it) R.drawable.ic_volume else R.drawable.ic_volume_slash
            )
        }

        MetalState.vibrateState.asLiveData().observe(this) {
            binding.ivVibrate.setImageResource(
                if (it) R.drawable.ic_vibrate_5 else R.drawable.ic_vibrate_6
            )
        }

        MetalState.score.asLiveData().observe(this) {
            binding.magneticDetectorView.updateValueSmoother(it.toFloat())
        }

        MetalState.magnitude.asLiveData().observe(this) {
            binding.tvTotalValue.text = getString(R.string.total_value_s_t, it.toString())
        }

        MetalState.isMetalFound.asLiveData().observe(this) {
            binding.tvDetected.text =
                getString(if (it) R.string.metal_detected else R.string.no_metal_detected)
            binding.tvDetected.setTextColor(if (it) "#089D39".toColorInt() else "#D2212B".toColorInt())
        }

        viewModel.hasPurchased.combine(
            viewModel.hasSensor
        ) { isSubscribed, hasSensor ->
            Pair(isSubscribed, hasSensor)
        }.asLiveData().observe(this) { (isSubscribed, hasSensor) ->
            binding.viewNativeAd.isVisible = !isSubscribed && !viewModel.isSubscribedAds
            binding.btnPremium.isVisible = !isSubscribed && hasSensor
            binding.tvDigitalMeter.showDrawableEnd(!isSubscribed && hasSensor)
            binding.tvByGraph.showDrawableEnd(!isSubscribed && hasSensor)
            if (!hasSensor) {
                showNoMagnetSensorDialog()
            }
        }
    }

    fun TextView.showDrawableEnd(
        isShow: Boolean
    ) {
        setCompoundDrawablesRelativeWithIntrinsicBounds(
            0,
            0,
            if (isShow) R.drawable.ic_pro else 0,
            0
        )
    }

    private fun showNoMagnetSensorDialog() {
        val title = SpannableString(getString(R.string.metal_detector)).apply {
            setSpan(
                ForegroundColorSpan(getColor(R.color.neutral1)),
                0,
                length,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }

        val message = SpannableString(getString(R.string.no_magnet_sensor_message)).apply {
            setSpan(
                ForegroundColorSpan(getColor(R.color.neutral6)),
                0,
                length,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setCancelable(false)
            .setPositiveButton(getString(R.string.ok)) { dialog, _ ->
                isNotSupportSensor = true
                dialog.dismiss()
            }
            .create()

        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(
                getColor(R.color.neutral13).toDrawable()
            )
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).apply {
                setTextColor(getColor(R.color.coin6))

                // size đẹp hơn
                textSize = 14f
                minHeight = 120
                setPadding(40, 20, 40, 20)
            }
        }

        dialog.show()
    }

    fun checkSubscription(callback: () -> Unit) {
        if (viewModel.isSubscribed || isNotSupportSensor) {
            callback.invoke()
        } else {
            showSaleOffInApp(callback = callback)
        }
    }

    companion object {
        const val IS_SHOW_GUIDE = "IS_SHOW_GUIDE"
    }
}
