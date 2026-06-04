package fxc.dev.app.ui.main

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

class MainViewpagerAdapter(
    fragmentActivity: FragmentActivity,
) : FragmentStateAdapter(fragmentActivity) {

    override fun getItemCount() = 0

    override fun createFragment(position: Int): Fragment {
        throw IndexOutOfBoundsException("No main fragments are available")
    }
}
