package fxc.dev.app.ui.metal.axis_detail

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.viewModels
import androidx.core.graphics.toColorInt
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivityAxisDetailBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.metal.MetalState
import fxc.dev.app.ui.subscription.SubscriptionActivity
import fxc.dev.app.utils.NativeAdIdUtils
import kotlinx.coroutines.flow.combine

@AndroidEntryPoint
class AxisDetailActivity : BaseActivity<ActivityAxisDetailBinding, AxisDetailVM>() {

    override val viewModel: AxisDetailVM by viewModels()

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityAxisDetailBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        initView()
        initListener()
        bindVM()
    }

    override fun onResume() {
        super.onResume()
        loadSingleNative(binding.viewNativeAd, NativeAdIdUtils.hasMediaId)
    }

    private fun initView() {}

    private fun initListener() {
        binding.btnBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.btnVolume.safeClickListener {
            viewModel.toggleSound()
        }

        binding.btnPremium.safeClickListener {
            startActivity(Intent(this, SubscriptionActivity::class.java))
        }
    }

    private fun bindVM() {
        MetalState.soundState.asLiveData().observe(this) {
            binding.btnVolume.setImageResource(
                if (it) R.drawable.ic_volume else R.drawable.ic_volume_slash
            )
        }

        MetalState.score.asLiveData().observe(this) {
            binding.tvScore.text = it.toFloat().toString()
        }

        MetalState.magnitude.asLiveData().observe(this) {
            binding.tvTotalValue.text = getString(R.string.total_value_s_t, it.toString())
        }

        MetalState.isMetalFound.asLiveData().observe(this) {
            binding.tvDetected.text =
                getString(if (it) R.string.metal_detected else R.string.no_metal_detected)
            binding.tvDetected.setTextColor(if (it) "#089D39".toColorInt() else "#D2212B".toColorInt())
        }

        MetalState.magneticVector.asLiveData().observe(this) {
            binding.tvValueX.text = it.first.toString()
            binding.tvValueY.text = it.second.toString()
            binding.tvValueZ.text = it.third.toString()
        }

        viewModel.hasPurchased.combine(
            viewModel.hasSensor
        ) { isSubscribed, hasSensor ->
            Pair(isSubscribed, hasSensor)
        }.asLiveData().observe(this) { (isSubscribed, hasSensor) ->
            binding.viewNativeAd.isVisible = !isSubscribed && !viewModel.isSubscribedAds
            binding.btnPremium.isVisible = !isSubscribed && hasSensor
        }
    }
}
