package fxc.dev.app.ui.onboard

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.ViewGroup.MarginLayoutParams
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.viewModels
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.FragmentOnboardNativeBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.setMargin
import fxc.dev.app.ui.base.Native2FFragment
import fxc.dev.app.utils.NativeAdIdUtils

@AndroidEntryPoint
class OnboardNativeFragment : Native2FFragment<FragmentOnboardNativeBinding, OnboardVM>() {
    private var listener: OnTabChangeListener? = null

    override val adIdNormal: Int = NativeAdIdUtils.fullscreenIntroId
    override val adIdHigh: Int?
        get() = NativeAdIdUtils.fullscreenIntroHighId

    override val adIdMid: Int?
        get() = NativeAdIdUtils.fullscreenIntroMidId

    override val isNativeFull: Boolean = true

    override fun getNativeAdContainer() = binding.viewNativeAd

    override val viewModel: OnboardVM by viewModels()

    override fun setupViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?
    ) = FragmentOnboardNativeBinding.inflate(inflater)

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
        ViewCompat.setOnApplyWindowInsetsListener(binding.viewNativeAd) { v, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.updateLayoutParams<MarginLayoutParams> {
                topMargin = insets.top
                binding.btnClose.setMargin(
                    top = insets.top + resources.getDimensionPixelSize(R.dimen.dimen_39),
                    left = resources.getDimensionPixelSize(R.dimen.dimen_20)
                )
            }
            WindowInsetsCompat.CONSUMED
        }
    }

    private fun initListener() {
        binding.btnClose.safeClickListener {
            listener?.onChangeTab()
        }
    }

    private fun bindVM() {}

    companion object {

        @JvmStatic
        fun newInstance() = OnboardNativeFragment()
    }
}
