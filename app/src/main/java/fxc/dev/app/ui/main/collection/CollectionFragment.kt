package fxc.dev.app.ui.main.collection

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import com.google.android.material.tabs.TabLayoutMediator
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
        binding.vpCollection.apply {
            adapter = pagerAdapter
            offscreenPageLimit = 2
            isUserInputEnabled = false
        }

        TabLayoutMediator(binding.tlCollection, binding.vpCollection) { tab, position ->
            tab.text = when (position) {
                0 -> getString(R.string.coin_collection)
                1 -> getString(R.string.stamp_collection)
                else -> null
            }
        }.attach()
    }

    private fun initListener() {
        val tabStrip = binding.tlCollection.getChildAt(0) as ViewGroup
        binding.tlCollection.post {
            for (i in 0 until binding.tlCollection.tabCount) {
                val tabView = tabStrip.getChildAt(i)
                (tabView.layoutParams as? ViewGroup.MarginLayoutParams)?.apply {
                    if (i != binding.tlCollection.tabCount - 1) {
                        rightMargin = resources.getDimensionPixelSize(R.dimen.dimen_16)
                    }
                    tabView.layoutParams = this
                }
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
