package fxc.dev.app.ui.onboard.adapter

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

class OnboardPagerAdapter(fa: FragmentActivity, private var mFragments: List<Fragment>) :
    FragmentStateAdapter(fa) {
    override fun getItemCount() = mFragments.size

    override fun createFragment(position: Int): Fragment {
        return mFragments[position]
    }
}
