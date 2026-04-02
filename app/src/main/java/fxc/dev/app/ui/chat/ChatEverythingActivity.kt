package fxc.dev.app.ui.chat

import android.content.res.ColorStateList
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import androidx.activity.viewModels
import androidx.core.content.IntentCompat
import androidx.core.graphics.toColorInt
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivityChatEverythingBinding
import fxc.dev.app.extensions.clickable
import fxc.dev.app.extensions.hideKeyboard
import fxc.dev.app.extensions.nonClickable
import fxc.dev.app.extensions.scrollToBottom
import fxc.dev.app.extensions.showShortToast
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.utils.DeviceUtils
import fxc.dev.app.utils.state.FetchApiState
import fxc.dev.app.widgets.dialog.RewardAdsChatDialog

@AndroidEntryPoint
class ChatEverythingActivity : BaseActivity<ActivityChatEverythingBinding, ChatEverythingVM>() {

    private var input: String = ""

    private var hasScroll = false

    private var rewardAdsDialog: RewardAdsChatDialog? = null

    private val chatSampleAdapter by lazy {
        ChatSampleAdapter(::sendMessage)
    }

    private val chatAdapter by lazy {
        ChatAdapter(scope = lifecycleScope, onStart = {
            if (!hasScroll) {
                binding.rvChat.scrollToBottom()
                hasScroll = true
            }
        }, onCompleteAnswer = {
            binding.btnSend.clickable()
            binding.btnSend.imageTintList = ColorStateList.valueOf("#FAAF18".toColorInt())
        })
    }

    private val suggestions: List<String> by lazy {
        IntentCompat.getParcelableArrayListExtra(
            intent, LIST_SUGGESTION, String::class.java
        ) ?: emptyList()
    }

    private val imageUrl: String by lazy {
        intent.getStringExtra(IMAGE_URI).orEmpty()
    }

    override val viewModel: ChatEverythingVM by viewModels()

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityChatEverythingBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        initView()
        initListener()
        bindVM()
    }

    override fun onDestroy() {
        super.onDestroy()
        rewardAdsDialog?.safeDismiss()
        rewardAdsDialog = null
    }

    private fun initView() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.flInput) { view, insets ->
            val imeVisible = insets.isVisible(WindowInsetsCompat.Type.ime())
            val imeHeight = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            val navBarHeight = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom

            view.setPadding(
                view.paddingLeft,
                view.paddingTop,
                view.paddingRight,
                if (imeVisible) imeHeight else navBarHeight
            )

            insets
        }

        binding.rvChatSample.run {
            setHasFixedSize(true)
            adapter = chatSampleAdapter
        }

        binding.rvChat.run {
            itemAnimator = null
            adapter = chatAdapter
        }

        chatSampleAdapter.submitList(suggestions)

        binding.ivDeepBack.setRtl()
    }

    private fun initListener() {

        binding.btnBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.btnSend.setOnClickListener {
            binding.edtChat.hideKeyboard()
            binding.edtChat.clearFocus()
            input = binding.edtChat.text.toString()
            sendMessage(true)
            binding.flInput.background = null
        }
        binding.edtChat.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                binding.flInput.setBackgroundColor("#191B1A".toColorInt())
            } else {
                binding.flInput.background = null
            }
        }

        binding.edtChat.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val maxLength = 2000
                if (s != null && s.length >= maxLength) {
                    showShortToast(getString(R.string.character_limit_reached_desc))
                }
            }

            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun bindVM() {
        viewModel.messagesState.asLiveData().observe(this) {
            binding.cstDeepExplore.isVisible = it.isNullOrEmpty()

            binding.rvChatSample.isVisible = it.isNullOrEmpty()

            chatAdapter.submitList(it)
        }

        viewModel.chatState.asLiveData().observe(this) { state ->
            when (state) {
                is FetchApiState.Failure -> {
                    hasScroll = false
                    viewModel.answerAI(getString(R.string.an_error_occurred_please_try_again_later))
                }

                FetchApiState.Init -> {}
                FetchApiState.Start -> {
                    viewModel.loadingAI()
                }

                is FetchApiState.Success -> {
                    DeviceUtils.incChat()
                    hasScroll = false
                    if (state.data.result.success) {
                        viewModel.answerAI(state.data.result.data)
                    } else {
                        viewModel.answerAI(getString(R.string.an_error_occurred_please_try_again_later))
                    }
                }
            }
        }
    }

    private fun sendMessage(isCheck: Boolean) {
        if (input.isBlank()) {
            showShortToast(getString(R.string.type_your_message_to_start_chatting))
            return
        }

        val doSend = {
            binding.edtChat.setText("")
            binding.btnSend.nonClickable()
            binding.btnSend.imageTintList = ColorStateList.valueOf("#42000000".toColorInt())
            viewModel.askAI(this, input, imageUrl)
            binding.rvChat.scrollToBottom()
        }

        if (viewModel.isSubscribed || !isCheck) {
            doSend()
        } else {
            DeviceUtils.checkUsageChat(
                onNotAvailable = {
                    showRewardAdsDialog()
                },
                onLimit = {
                    showRewardAdsDialog()
                },
                onAvailable = {
                    if (it == 0) {
                        sendMessage(false)
                    } else {
                        showRewardAdsDialog()
                    }
                }
            )
        }
    }

    private fun sendMessage(message: String) {
        input = message
        sendMessage(true)
    }

    private fun showRewardAdsDialog() {
        if (rewardAdsDialog?.isVisible == true) {
            return
        }
        if (rewardAdsDialog == null || rewardAdsDialog?.isAdded == true) {
            rewardAdsDialog = RewardAdsChatDialog().apply {
                setOnPremiumClickListener {
                    showSaleOffInApp {
                        rewardAdsDialog?.safeDismiss()
                        sendMessage(false)
                    }
                }

                setOnRewardClickListener {
                    DeviceUtils.checkUsageChat(
                        onNotAvailable = {
                            showShortToast(getString(R.string.this_feature_is_not_available_please_restart_your_app_with_better_internet_connection))
                        },
                        onLimit = {
                            showShortToast(getString(R.string.limit_reached_message_premium))
                        },
                        onAvailable = {
                            rewardAdsDialog?.safeDismiss()
                            showRewardedAd {
                                sendMessage(false)
                            }
                        }
                    )
                }
            }
        }
        rewardAdsDialog?.show(supportFragmentManager)
    }

    companion object {
        const val LIST_SUGGESTION = "list_suggestion"
        const val IMAGE_URI = "image_uri"
    }
}
