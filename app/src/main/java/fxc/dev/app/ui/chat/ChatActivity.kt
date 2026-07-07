package fxc.dev.app.ui.chat

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.addCallback
import androidx.activity.viewModels
import androidx.core.graphics.Insets
import androidx.core.view.isVisible
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.databinding.ActivityChatBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.base.BaseActivity

@AndroidEntryPoint
class ChatActivity : BaseActivity<ActivityChatBinding, ChatVM>() {

    override val viewModel: ChatVM by viewModels()

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityChatBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        onBackPressedDispatcher.addCallback(this) {
            finish()
        }
        initListener()
    }

    override fun applyInsets(insets: Insets) {
        super.applyInsets(insets)
        binding.root.setPadding(insets.left, insets.top, insets.right, 0)
    }

    private fun initListener() {
        binding.btnBack.safeClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
        binding.btnMore.safeClickListener {
            binding.layoutMenu.isVisible = !binding.layoutMenu.isVisible
        }
        binding.layoutShare.safeClickListener {
            binding.layoutMenu.isVisible = false
        }
        binding.layoutReport.safeClickListener {
            binding.layoutMenu.isVisible = false
        }
        binding.layoutDelete.safeClickListener {
            binding.layoutMenu.isVisible = false
        }
    }

    companion object {
        fun newIntent(context: Context): Intent {
            return Intent(context, ChatActivity::class.java)
        }
    }
}
