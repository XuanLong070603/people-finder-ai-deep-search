package fxc.dev.app.ui.main.collection

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import fxc.dev.app.ui.main.collection.my_collection.MyCollectionFragment
import fxc.dev.app.ui.main.collection.stamp_collection.StampCollectionFragment
import kotlin.to

class CollectionViewpagerAdapter(
    fragment: Fragment,
) : FragmentStateAdapter(fragment) {

    private val fragmentsCreators: Map<Int, () -> Fragment> = mapOf(
        MY_COLLECTION to { MyCollectionFragment() },
        STAMP_COLLECTION to { StampCollectionFragment() },
    )

    override fun getItemCount() = fragmentsCreators.size

    override fun createFragment(position: Int): Fragment {
        return fragmentsCreators[position]?.invoke() ?: throw kotlin.IndexOutOfBoundsException()
    }

    companion object {
        private const val MY_COLLECTION = 0
        private const val STAMP_COLLECTION = 1
    }
}
