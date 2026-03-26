package fxc.dev.app.ui.main.collection

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import com.google.android.material.tabs.TabLayout
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.FragmentCollectionBinding
import fxc.dev.app.ui.base.BaseFragment

@AndroidEntryPoint
class CollectionFragment : BaseFragment<FragmentCollectionBinding, CollectionVM>() {

    override val viewModel: CollectionVM by viewModels()

    private val pagerAdapter by lazy(LazyThreadSafetyMode.NONE) {
        CollectionViewpagerAdapter(this)
    }

    override fun setupViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ) = FragmentCollectionBinding.inflate(inflater, container, false)

    override fun init(savedInstanceState: Bundle?) {
        initView()
        initListener()
        bindVM()
    }

    private fun initView() {
        binding.tlCollection.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                binding.vpCollection.currentItem = tab?.position ?: 0
            }

            override fun onTabUnselected(tab: TabLayout.Tab?) {
            }

            override fun onTabReselected(tab: TabLayout.Tab?) {
            }

        })
    }

    private fun initListener() {
        binding.vpCollection.apply {
            adapter = pagerAdapter
            offscreenPageLimit = 2
            isUserInputEnabled = false
        }

        val tabStrip = binding.tlCollection.getChildAt(0) as ViewGroup
        for (i in 0 until binding.tlCollection.tabCount) {
            (tabStrip.getChildAt(i).layoutParams as ViewGroup.MarginLayoutParams).apply {
                if (i != binding.tlCollection.tabCount - 1) rightMargin =
                    resources.getDimensionPixelSize(R.dimen.dimen_16)
                tabStrip.getChildAt(i).layoutParams = this
            }
        }
    }

    private fun bindVM() {

    }

    companion object {
        @JvmStatic
        fun newInstance() = CollectionFragment()
    }
}
