package fxc.dev.app.widgets.bottomsheet

import android.app.Dialog
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.graphics.drawable.toDrawable
import androidx.fragment.app.FragmentManager
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import fxc.dev.app.R
import fxc.dev.app.databinding.BottomSheetSourcesBinding
import fxc.dev.app.extensions.safeClickListener

class SourcesBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetSourcesBinding? = null
    private val binding: BottomSheetSourcesBinding
        get() = requireNotNull(_binding)

    private var isWebSourceEnabled = true
    private var isSocialSourceEnabled = false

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
        _binding = BottomSheetSourcesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initView()
        initListener()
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
        _binding = null
        super.onDestroyView()
    }

    private fun initView() {
        renderSwitches()
    }

    private fun initListener() {
        binding.layoutWebSource.safeClickListener {
            isWebSourceEnabled = !isWebSourceEnabled
            renderSwitches()
        }
        binding.switchWeb.safeClickListener {
            isWebSourceEnabled = !isWebSourceEnabled
            renderSwitches()
        }
        binding.layoutSocialSource.safeClickListener {
            isSocialSourceEnabled = !isSocialSourceEnabled
            renderSwitches()
        }
        binding.switchSocial.safeClickListener {
            isSocialSourceEnabled = !isSocialSourceEnabled
            renderSwitches()
        }
    }

    private fun renderSwitches() {
        renderSwitch(
            switchView = binding.switchWeb,
            thumbView = binding.thumbWeb,
            isChecked = isWebSourceEnabled
        )
        renderSwitch(
            switchView = binding.switchSocial,
            thumbView = binding.thumbSocial,
            isChecked = isSocialSourceEnabled
        )
    }

    private fun renderSwitch(
        switchView: View,
        thumbView: View,
        isChecked: Boolean
    ) {
        switchView.setBackgroundResource(
            if (isChecked) R.drawable.bg_sources_switch_on else R.drawable.bg_sources_switch_off
        )
        val params = thumbView.layoutParams as FrameLayout.LayoutParams
        params.gravity = if (isChecked) {
            Gravity.END or Gravity.CENTER_VERTICAL
        } else {
            Gravity.START or Gravity.CENTER_VERTICAL
        }
        thumbView.layoutParams = params
    }

    companion object {
        private const val TAG = "SourcesBottomSheet"

        fun show(fragmentManager: FragmentManager) {
            if (fragmentManager.findFragmentByTag(TAG) != null) return
            SourcesBottomSheet().show(fragmentManager, TAG)
        }
    }
}
