package fxc.dev.app.ui.history

import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.addCallback
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.Insets
import androidx.recyclerview.widget.LinearLayoutManager
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivityHistoryBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.base.Native2FActivity
import fxc.dev.app.utils.NativeAdIdUtils

@AndroidEntryPoint
class HistoryActivity : Native2FActivity<ActivityHistoryBinding, HistoryVM>() {

    override val viewModel: HistoryVM by viewModels()

    override val adIdNormal: Int = NativeAdIdUtils.hasMediaId

    override fun getNativeAdContainer() = binding.viewNativeAd

    override fun shouldShowNativeAd() = true

    private val historyAdapter by lazy {
        HistoryAdapter(
            onFavoriteClick = ::toggleFavorite,
            onDeleteClick = ::deleteHistory,
        )
    }

    private var histories = emptyList<HistoryItem>()
    private var selectedFilter = HistoryFilter.ALL

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityHistoryBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        onBackPressedDispatcher.addCallback(this) {
            finish()
        }
        histories = createDefaultHistories()
        initView()
        initListener()
        renderHistory()
    }

    override fun applyInsets(insets: Insets) {
        super.applyInsets(insets)
        binding.root.setPadding(insets.left, insets.top, insets.right, 0)
    }

    private fun initView() {
        binding.rvHistory.run {
            itemAnimator = null
            layoutManager = LinearLayoutManager(this@HistoryActivity)
            adapter = historyAdapter
        }
        renderTabs()
    }

    private fun initListener() {
        binding.btnBack.safeClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
        binding.tvAllSearch.safeClickListener {
            selectFilter(HistoryFilter.ALL)
        }
        binding.tvFavorite.safeClickListener {
            selectFilter(HistoryFilter.FAVORITE)
        }
    }

    private fun selectFilter(filter: HistoryFilter) {
        if (selectedFilter == filter) return
        selectedFilter = filter
        renderTabs()
        renderHistory()
    }

    private fun renderTabs() {
        val isAllSelected = selectedFilter == HistoryFilter.ALL
        binding.tvAllSearch.background =
            if (isAllSelected) ContextCompat.getDrawable(this, R.drawable.bg_history_tab_selected) else null
        binding.tvFavorite.background =
            if (isAllSelected) null else ContextCompat.getDrawable(this, R.drawable.bg_history_tab_selected)
        binding.tvAllSearch.setTextColor(
            ContextCompat.getColor(
                this,
                if (isAllSelected) R.color.pf_text_color_4 else R.color.pf_text_color_2
            )
        )
        binding.tvFavorite.setTextColor(
            ContextCompat.getColor(
                this,
                if (isAllSelected) R.color.pf_text_color_2 else R.color.pf_text_color_4
            )
        )
        binding.tvAllSearch.typeface = ResourcesCompat.getFont(
            this,
            if (isAllSelected) R.font.poppins_medium else R.font.poppins
        )
        binding.tvFavorite.typeface = ResourcesCompat.getFont(
            this,
            if (isAllSelected) R.font.poppins else R.font.poppins_medium
        )
    }

    private fun renderHistory() {
        val visibleHistories = when (selectedFilter) {
            HistoryFilter.ALL -> histories
            HistoryFilter.FAVORITE -> histories.filter(HistoryItem::isFavorite)
        }
        historyAdapter.closeOpenItem()
        historyAdapter.submitList(visibleHistories)
    }

    private fun toggleFavorite(item: HistoryItem) {
        histories = histories.map { history ->
            if (history.id == item.id) history.copy(isFavorite = !history.isFavorite) else history
        }
        renderHistory()
    }

    private fun deleteHistory(item: HistoryItem) {
        histories = histories.filterNot { it.id == item.id }
        renderHistory()
    }

    private fun createDefaultHistories() = listOf(
        HistoryItem(
            id = 1,
            title = getString(R.string.main_elon_musk),
            description = getString(R.string.history_general_information),
            avatarRes = listOf(R.drawable.img_main_chip_elon, R.drawable.img_main_chip_james),
            isFavorite = true,
        ),
        HistoryItem(
            id = 2,
            title = getString(R.string.main_elon_musk),
            description = getString(R.string.history_general_information),
            avatarRes = listOf(R.drawable.img_main_chip_elon, R.drawable.img_main_chip_james),
        ),
        HistoryItem(
            id = 3,
            title = getString(R.string.history_khaby_lame),
            description = getString(R.string.history_khaby_description),
        ),
        HistoryItem(
            id = 4,
            title = getString(R.string.history_marilyn_monroe),
            description = getString(R.string.history_general_information),
            avatarRes = listOf(
                R.drawable.img_main_chip_taylor,
                R.drawable.img_main_chip_elon,
                R.drawable.img_main_chip_james,
            ),
        ),
        HistoryItem(
            id = 5,
            title = getString(R.string.main_elon_musk),
            description = getString(R.string.history_plan_description),
        ),
        HistoryItem(
            id = 6,
            title = getString(R.string.main_dr_james_andrews),
            description = getString(R.string.history_general_information),
            avatarRes = listOf(R.drawable.img_main_chip_james, R.drawable.img_main_chip_elon),
        ),
    )

    private enum class HistoryFilter {
        ALL,
        FAVORITE,
    }
}
