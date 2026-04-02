package fxc.dev.app.widgets.dialog

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import fxc.dev.app.databinding.DialogRewardAdsBinding
import fxc.dev.app.extensions.safeClickListener
import androidx.core.graphics.drawable.toDrawable
import androidx.core.graphics.toColorInt
import fxc.dev.app.R
import fxc.dev.app.extensions.setTextColorGradient
import fxc.dev.app.ui.scan.ScanObject
import kotlin.apply

class RewardAdsDialog : DialogFragment() {

    private lateinit var binding: DialogRewardAdsBinding
    private var onPremiumClick: (() -> Unit)? = null
    private var onRewardClick: (() -> Unit)? = null
    var type = ScanObject.EVERYTHING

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
        binding = DialogRewardAdsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initView()
    }

    fun show(manager: FragmentManager) {
        try {
            if (isAdded || isVisible) {
                return
            }
            if (manager.isStateSaved) {
                return
            }
            show(manager, TAG)

        } catch (e: Exception) {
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
        if (isAdded) {
            dismiss()
        }
    }

    private fun initView() {
        binding.tvPremium.setTextColorGradient("#FFEECC".toColorInt(), "#FFAA00".toColorInt())

        binding.tvDes.text = resources.getString(
            when (type) {
                ScanObject.COIN -> R.string.reward_message_coin
                ScanObject.STAMP -> R.string.reward_message_stamp
                ScanObject.EVERYTHING -> R.string.reward_message_everything
            }
        )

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
        const val TAG = "RewardAdsDialog"
    }
}
