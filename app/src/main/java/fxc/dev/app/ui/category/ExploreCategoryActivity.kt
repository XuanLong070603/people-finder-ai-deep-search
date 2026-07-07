package fxc.dev.app.ui.category

import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.addCallback
import androidx.activity.viewModels
import androidx.core.graphics.Insets
import androidx.recyclerview.widget.GridLayoutManager
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivityExploreCategoryBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.base.Native2FActivity
import fxc.dev.app.ui.category.adapter.PeopleCategoryAdapter
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.app.widgets.bottomsheet.PeopleQuestionBottomSheet

@AndroidEntryPoint
class ExploreCategoryActivity : Native2FActivity<ActivityExploreCategoryBinding, ExploreCategoryVM>() {

    override val viewModel: ExploreCategoryVM by viewModels()

    override val adIdNormal: Int = NativeAdIdUtils.hasMediaId

    override fun getNativeAdContainer() = binding.viewNativeAd

    override fun shouldShowNativeAd() = true

    private val categoryAdapter by lazy {
        PeopleCategoryAdapter { category ->
            PeopleQuestionBottomSheet.show(supportFragmentManager, category)
        }
    }

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityExploreCategoryBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        onBackPressedDispatcher.addCallback(this) {
            finish()
        }
        initView()
        initListener()
    }

    override fun applyInsets(insets: Insets) {
        super.applyInsets(insets)
        binding.root.setPadding(insets.left, insets.top, insets.right, 0)
    }

    private fun initView() {
        binding.rvCategories.run {
            itemAnimator = null
            setHasFixedSize(true)
            layoutManager = GridLayoutManager(this@ExploreCategoryActivity, CATEGORY_SPAN_COUNT)
            adapter = categoryAdapter
        }
        categoryAdapter.submitList(PeopleCategory.entries.toList())
    }

    private fun initListener() {
        binding.btnBack.safeClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    companion object {
        private const val CATEGORY_SPAN_COUNT = 2
    }
}
