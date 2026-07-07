package fxc.dev.app.widgets.bottomsheet

import android.app.Dialog
import android.graphics.Color
import android.graphics.Rect
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.drawable.toDrawable
import androidx.fragment.app.FragmentManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import fxc.dev.app.R
import fxc.dev.app.databinding.BottomSheetDetailSourcesBinding

class DetailSourcesBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetDetailSourcesBinding? = null
    private val binding: BottomSheetDetailSourcesBinding
        get() = requireNotNull(_binding)
    private val sourcesAdapter = DetailSourcesAdapter { source ->
        DetailSourceWebViewBottomSheet.show(parentFragmentManager, source.url)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setStyle(STYLE_NORMAL, R.style.CustomBottomSheetDialogTheme)
        isCancelable = true
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return (super.onCreateDialog(savedInstanceState) as BottomSheetDialog).apply {
            setCanceledOnTouchOutside(true)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetDetailSourcesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initView()
    }

    override fun onStart() {
        super.onStart()
        val bottomSheetDialog = dialog as? BottomSheetDialog ?: return
        bottomSheetDialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        bottomSheetDialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            ?.let { sheet ->
                sheet.setBackgroundColor(Color.TRANSPARENT)
                sheet.layoutParams = sheet.layoutParams.apply {
                    width = ViewGroup.LayoutParams.MATCH_PARENT
                }
            }
        bottomSheetDialog.behavior.skipCollapsed = true
        bottomSheetDialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
    }

    override fun onDestroyView() {
        binding.rcvSources.adapter = null
        _binding = null
        super.onDestroyView()
    }

    private fun initView() {
        binding.rcvSources.layoutManager = LinearLayoutManager(requireContext())
        binding.rcvSources.addItemDecoration(
            VerticalSpaceItemDecoration(resources.getDimensionPixelSize(R.dimen.dimen_12))
        )
        binding.rcvSources.adapter = sourcesAdapter
        sourcesAdapter.submitList(
            listOf(
                DetailSourceItem(
                    titleRes = R.string.detail_more_source_biography_title,
                    descriptionRes = R.string.detail_more_source_biography_description,
                    imageRes = R.drawable.img_detail_more_source_1,
                    url = "https://www.britannica.com/biography/Elon-Musk"
                ),
                DetailSourceItem(
                    titleRes = R.string.detail_more_source_toolshero_title,
                    descriptionRes = R.string.detail_more_source_toolshero_description,
                    url = "https://www.toolshero.com/toolsheroes/elon-musk/"
                ),
                DetailSourceItem(
                    titleRes = R.string.detail_more_source_wikipedia_title,
                    descriptionRes = R.string.detail_more_source_wikipedia_description,
                    imageRes = R.drawable.img_detail_more_source_2,
                    url = "https://en.wikipedia.org/wiki/Elon_Musk"
                ),
                DetailSourceItem(
                    titleRes = R.string.detail_more_source_criticized_title,
                    descriptionRes = R.string.detail_more_source_criticized_description,
                    imageRes = R.drawable.img_detail_more_source_3,
                    url = "https://www.nbcnews.com/politics/donald-trump/elon-musk-criticized-president-trump-rcna211663"
                ),
                DetailSourceItem(
                    titleRes = R.string.detail_more_source_dantekim_title,
                    descriptionRes = R.string.detail_more_source_dantekim_description,
                    url = "https://dantekim.com"
                )
            )
        )
    }

    companion object {
        private const val TAG = "DetailSourcesBottomSheet"

        fun show(fragmentManager: FragmentManager) {
            if (fragmentManager.findFragmentByTag(TAG) != null) return
            if (!fragmentManager.isStateSaved) {
                DetailSourcesBottomSheet().show(fragmentManager, TAG)
            }
        }
    }
}

private class VerticalSpaceItemDecoration(
    private val topSpace: Int
) : RecyclerView.ItemDecoration() {

    override fun getItemOffsets(
        outRect: Rect,
        view: View,
        parent: RecyclerView,
        state: RecyclerView.State
    ) {
        if (parent.getChildAdapterPosition(view) > 0) {
            outRect.top = topSpace
        }
    }
}
