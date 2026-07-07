package fxc.dev.app.widgets.bottomsheet

import android.annotation.SuppressLint
import android.app.Dialog
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.graphics.drawable.toDrawable
import androidx.fragment.app.FragmentManager
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import fxc.dev.app.R
import fxc.dev.app.databinding.BottomSheetDetailSourceWebViewBinding
import fxc.dev.app.extensions.safeClickListener

class DetailSourceWebViewBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetDetailSourceWebViewBinding? = null
    private val binding: BottomSheetDetailSourceWebViewBinding
        get() = requireNotNull(_binding)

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
        _binding = BottomSheetDetailSourceWebViewBinding.inflate(inflater, container, false)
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
        destroyWebView(binding.webViewSource)
        _binding = null
        super.onDestroyView()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun initView() {
        binding.webViewSource.apply {
            webViewClient = WebViewClient()
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            loadUrl(getSourceUrl())
        }
    }

    private fun initListener() {
        binding.btnBack.safeClickListener {
            if (binding.webViewSource.canGoBack()) {
                binding.webViewSource.goBack()
            } else {
                dismiss()
            }
        }
    }

    private fun getSourceUrl(): String {
        return arguments?.getString(ARG_URL).orEmpty().ifBlank {
            DEFAULT_URL
        }
    }

    private fun destroyWebView(webView: WebView) {
        webView.stopLoading()
        webView.removeAllViews()
        webView.destroy()
    }

    companion object {
        private const val ARG_URL = "arg_url"
        private const val TAG = "DetailSourceWebViewBottomSheet"
        private const val DEFAULT_URL = "https://en.wikipedia.org/wiki/Elon_Musk"

        fun show(fragmentManager: FragmentManager, url: String) {
            if (fragmentManager.findFragmentByTag(TAG) != null) return
            if (!fragmentManager.isStateSaved) {
                DetailSourceWebViewBottomSheet().apply {
                    arguments = Bundle().apply {
                        putString(ARG_URL, url)
                    }
                    show(fragmentManager, TAG)
                }
            }
        }
    }
}
