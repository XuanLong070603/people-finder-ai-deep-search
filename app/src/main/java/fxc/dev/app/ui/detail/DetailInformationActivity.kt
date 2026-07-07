package fxc.dev.app.ui.detail

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.addCallback
import androidx.activity.viewModels
import androidx.core.graphics.Insets
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivityDetailInformationBinding
import fxc.dev.app.databinding.ViewDetailRelatedItemBinding
import fxc.dev.app.databinding.ViewDetailSourceBadgeBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.chat.ChatActivity
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.app.widgets.bottomsheet.DetailSourcesBottomSheet

@AndroidEntryPoint
class DetailInformationActivity :
    BaseActivity<ActivityDetailInformationBinding, DetailInformationVM>() {

    override val viewModel: DetailInformationVM by viewModels()

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityDetailInformationBinding.inflate(inflater)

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
        bindSourceBadges()
        bindRelatedItems()
    }

    private fun initListener() {
        binding.btnBack.safeClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
        binding.tvMoreSources.safeClickListener {
            DetailSourcesBottomSheet.show(supportFragmentManager)
        }
        binding.layoutAskInput.safeClickListener {
            startActivity(ChatActivity.newIntent(this))
        }
    }

    private fun bindSourceBadges() {
        listOf(
            binding.sourceBadge1 to R.drawable.img_detail_source_1,
            binding.sourceBadge2 to R.drawable.img_detail_elon_3,
            binding.sourceBadge3 to R.drawable.img_detail_source_2,
            binding.sourceBadge4 to R.drawable.img_detail_source_3,
        ).forEach { (sourceBinding, imageRes) ->
            bindSourceBadge(sourceBinding, imageRes)
        }
    }

    private fun bindSourceBadge(
        sourceBinding: ViewDetailSourceBadgeBinding,
        imageRes: Int,
    ) {
        sourceBinding.ivSourceThumbnail.setImageResource(imageRes)
        sourceBinding.tvSourceTitle.setText(R.string.detail_source_title)
        sourceBinding.tvSourceDomain.setText(R.string.detail_source_domain)
    }

    private fun bindRelatedItems() {
        listOf(
            binding.relatedItem1 to R.string.detail_related_achievement,
            binding.relatedItem2 to R.string.detail_related_early_life,
            binding.relatedItem3 to R.string.detail_related_challenges,
        ).forEach { (relatedBinding, textRes) ->
            bindRelatedItem(relatedBinding, textRes)
        }
    }

    private fun bindRelatedItem(
        relatedBinding: ViewDetailRelatedItemBinding,
        textRes: Int,
    ) {
        relatedBinding.tvRelated.setText(textRes)
    }

    companion object {
        fun newIntent(context: Context): Intent {
            return Intent(context, DetailInformationActivity::class.java)
        }
    }

    override fun onResume() {
        super.onResume()
        loadSingleNative(binding.viewNativeAd, NativeAdIdUtils.hasMediaId)
    }
}
