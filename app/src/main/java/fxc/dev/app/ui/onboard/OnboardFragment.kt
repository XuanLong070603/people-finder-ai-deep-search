package fxc.dev.app.ui.onboard

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.constraintlayout.widget.ConstraintSet
import androidx.fragment.app.viewModels
import fxc.dev.app.R
import fxc.dev.app.databinding.FragmentOnboardBinding
import fxc.dev.app.extensions.clearConstraints
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.setConstraintDimensionRatio
import fxc.dev.app.extensions.visible
import fxc.dev.app.ui.base.MultiNative2FFragment
import fxc.dev.app.utils.NativeAdIdUtils

class OnboardFragment : MultiNative2FFragment<FragmentOnboardBinding, OnboardVM>() {

    override val viewModel: OnboardVM by viewModels()

    override val adConfigs: List<AdConfig> = listOf(
        AdConfig(
            adIdHigh = NativeAdIdUtils.firstIntroHighId,
            adIdMid = NativeAdIdUtils.firstIntroMidId,
            adIdNormal = NativeAdIdUtils.firstIntroId
        ),
        AdConfig(
            adIdHigh = NativeAdIdUtils.secondIntroHighId,
            adIdMid = NativeAdIdUtils.secondIntroMidId,
            adIdNormal = NativeAdIdUtils.secondIntroId
        )
    )

    override fun getNativeAdContainer() = binding.viewNativeAd

    override fun shouldShowNativeAd() = position != 1

    private var listener: OnTabChangeListener? = null

    private val position by lazy { arguments?.getInt(KEY_POSITION) ?: 0 }

    override fun setupViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ) = FragmentOnboardBinding.inflate(inflater, container, false)

    override fun init(savedInstanceState: Bundle?) {
        initView()
        initListener()
        bindVM()
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        if (context is OnTabChangeListener) {
            listener = context
        }
    }

    private fun initView() {
        when (position) {
            0 -> {
                binding.apply {
                    tvOnboard.text = getString(R.string.txt_onboard1)
                    ivOnboard.setImageResource(R.drawable.img_onboard1)
                }
            }

            1 -> {
                binding.apply {
                    tvOnboard.text = getString(R.string.txt_onboard2)
                    ivOnboard.setImageResource(R.drawable.img_onboard2)
                    tvSwipe.visible()
                    root.run {
                        clearConstraints(binding.ivOnboard.id, listOf(ConstraintSet.BOTTOM))
                        binding.ivOnboard.setConstraintDimensionRatio("375:497")
                    }
                }
            }

            2 -> {
                binding.apply {
                    tvOnboard.text = getString(R.string.txt_onboard3)
                    ivOnboard.setImageResource(R.drawable.img_onboard3)
                }
            }

            else -> {}
        }

    }

    private fun initListener() {
        binding.btnNext.safeClickListener {
            listener?.onChangeTab()
        }
    }

    private fun bindVM() {
        configNativeAd(
            when (position) {
                0 -> 0
                2 -> 1
                else -> return
            }
        )
    }


    companion object {
        private const val KEY_POSITION = "KEY_POSITION"

        @JvmStatic
        fun newInstance(param: Int) = OnboardFragment().apply {
            arguments = Bundle().apply {
                putInt(KEY_POSITION, param)
            }
        }
    }
}
