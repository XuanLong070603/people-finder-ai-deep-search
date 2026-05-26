package fxc.dev.app.widgets.dialog

import android.graphics.Color
import android.os.Bundle
import android.content.DialogInterface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.drawable.toDrawable
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import fxc.dev.app.databinding.DialogRewardAdsChatBinding
import fxc.dev.app.extensions.safeClickListener

class RewardAdsChatDialog : DialogFragment() {

    private lateinit var binding: DialogRewardAdsChatBinding
    private var onPremiumClick: (() -> Unit)? = null
    private var onRewardClick: (() -> Unit)? = null
    private var isShowRequested = false

    override fun onStart() {
        super.onStart()
        dialog?.apply {
            val width = ViewGroup.LayoutParams.MATCH_PARENT
            val height = ViewGroup.LayoutParams.MATCH_PARENT
            window?.setLayout(width, height)
            window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
            setCanceledOnTouchOutside(false)
            setCancelable(false)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = DialogRewardAdsChatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initView()
    }

    override fun onDismiss(dialog: DialogInterface) {
        isShowRequested = false
        super.onDismiss(dialog)
    }

    override fun onDestroy() {
        isShowRequested = false
        super.onDestroy()
    }

    fun show(manager: FragmentManager) {
        try {
            if (isShowRequested || isAdded || isVisible) {
                return
            }
            if (manager.isStateSaved || manager.findFragmentByTag(TAG) != null) {
                return
            }
            isShowRequested = true
            show(manager, TAG)
        } catch (e: Exception) {
            isShowRequested = false
            e.printStackTrace()
        }
    }

    fun setOnPremiumClickListener(listener: () -> Unit) {
        onPremiumClick = listener
    }

    fun setOnRewardClickListener(listener: () -> Unit) {
        onRewardClick = listener
    }

    fun safeDismiss() {
        try {
            isShowRequested = false
            if (isAdded && !isStateSaved) {
                dismiss()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun initView() {
        binding.llPremium.safeClickListener {
            onPremiumClick?.invoke()
            safeDismiss()
        }

        binding.llWatchVideo.safeClickListener {
            onRewardClick?.invoke()
        }

        binding.ivClose.safeClickListener {
            safeDismiss()
        }
    }

    companion object {
        const val TAG = "RewardAdsChatDialog"
    }
}
