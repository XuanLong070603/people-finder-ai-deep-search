package fxc.dev.app.ui.main

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import fxc.dev.app.ui.main.collection.CollectionFragment
import fxc.dev.app.ui.main.home.HomeFragment
import kotlin.to

class MainViewpagerAdapter(
    fragmentActivity: FragmentActivity,
) : FragmentStateAdapter(fragmentActivity) {

    private val fragmentsCreators: Map<Int, () -> Fragment> = mapOf(
        HOME to { HomeFragment() },
        COIN_COLLECTIONS to { CollectionFragment() },
    )

    override fun getItemCount() = fragmentsCreators.size

    override fun createFragment(position: Int): Fragment {
        return fragmentsCreators[position]?.invoke() ?: throw kotlin.IndexOutOfBoundsException()
    }

    companion object {
        private const val HOME = 0
        private const val COIN_COLLECTIONS = 1
    }
}
