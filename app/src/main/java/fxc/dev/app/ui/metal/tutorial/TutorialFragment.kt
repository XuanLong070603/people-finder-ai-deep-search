package fxc.dev.app.ui.metal.tutorial

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import fxc.dev.app.R
import fxc.dev.app.databinding.FragmentTutorialBinding
import fxc.dev.app.ui.base.BaseFragment

class TutorialFragment : BaseFragment<FragmentTutorialBinding, TutorialVM>() {

    private val position by lazy { arguments?.getInt(KEY_POSITION) ?: 0 }

    override val viewModel: TutorialVM by viewModels()

    override fun setupViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ) = FragmentTutorialBinding.inflate(inflater, container, false)

    override fun init(savedInstanceState: Bundle?) {
        initView()
        initListener()
        bindVM()
    }

    private fun initView() {
        when (position) {
            0 -> {
                binding.ivTutorial.setImageResource(R.drawable.img_tutorial_metal1)
                binding.tvStep.text = getString(R.string.step_1_metal_detector)
                binding.tvDesc.text = getString(R.string.desc_1_metal_detector)
            }

            1 -> {
                binding.ivTutorial.setImageResource(R.drawable.img_tutorial_metal2)
                binding.tvStep.text = getString(R.string.step_2_metal_detector)
                binding.tvDesc.text = getString(R.string.desc_2_metal_detector)
            }

            2 -> {
                binding.ivTutorial.setImageResource(R.drawable.img_tutorial_metal3)
                binding.tvStep.text = getString(R.string.step_3_metal_detector)
                binding.tvDesc.text = getString(R.string.desc_3_metal_detector)
            }
        }
    }

    private fun initListener() {}

    private fun bindVM() {}

    companion object {
        private const val KEY_POSITION = "KEY_POSITION"
        @JvmStatic
        fun newInstance(position: Int) = TutorialFragment().apply {
            arguments = Bundle().apply {
                putInt(KEY_POSITION, position)
            }
        }
    }
}
