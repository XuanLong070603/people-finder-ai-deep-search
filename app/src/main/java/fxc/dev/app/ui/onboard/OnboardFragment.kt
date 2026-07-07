package fxc.dev.app.ui.onboard

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.viewModels
import fxc.dev.app.R
import fxc.dev.app.databinding.FragmentOnboardBinding
import fxc.dev.app.extensions.safeClickListener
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
        val page = onboardPages.getOrNull(position) ?: onboardPages.first()

        binding.apply {
            tvOnboard.setText(page.titleRes)
            tvOnboardDescription.setText(page.descriptionRes)
            ivOnboard.setImageResource(page.imageRes)
            viewNativeAd.isVisible = shouldShowNativeAd()
            bindDots()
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

    private fun bindDots() {
        val selectedWidth = resources.getDimensionPixelSize(R.dimen.dimen_34)
        val normalWidth = resources.getDimensionPixelSize(R.dimen.dimen_10)
        val dots = listOf(binding.viewDot1, binding.viewDot2, binding.viewDot3)

        dots.forEachIndexed { index, view ->
            val selected = index == position
            view.setBackgroundResource(
                if (selected) R.drawable.bg_onboard_dot_selected
                else R.drawable.bg_onboard_dot_unselected
            )
            view.updateLayoutParams<LinearLayout.LayoutParams> {
                width = if (selected) selectedWidth else normalWidth
            }
        }
    }

    companion object {
        private const val KEY_POSITION = "KEY_POSITION"

        private val onboardPages = listOf(
            OnboardPage(
                titleRes = R.string.txt_onboard1,
                descriptionRes = R.string.txt_onboard1_description,
                imageRes = R.drawable.img_onboard_people_hero_1,
            ),
            OnboardPage(
                titleRes = R.string.txt_onboard2,
                descriptionRes = R.string.txt_onboard2_description,
                imageRes = R.drawable.img_onboard_people_hero_2,
            ),
            OnboardPage(
                titleRes = R.string.txt_onboard3,
                descriptionRes = R.string.txt_onboard3_description,
                imageRes = R.drawable.img_onboard_people_hero_3,
            )
        )

        @JvmStatic
        fun newInstance(param: Int) = OnboardFragment().apply {
            arguments = Bundle().apply {
                putInt(KEY_POSITION, param)
            }
        }
    }

    private data class OnboardPage(
        val titleRes: Int,
        val descriptionRes: Int,
        val imageRes: Int,
    )
}
