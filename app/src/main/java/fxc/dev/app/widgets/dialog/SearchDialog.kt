package fxc.dev.app.widgets.dialog

import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.view.Window
import androidx.core.graphics.drawable.toDrawable
import fxc.dev.app.databinding.DialogSearchBinding
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.search.SearchCoinActivity
import fxc.dev.app.ui.search.SearchStampActivity

class SearchDialog(
    private val activity: BaseActivity<*, *>
) : Dialog(activity) {

    private lateinit var binding: DialogSearchBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        binding = DialogSearchBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setCanceledOnTouchOutside(true)
        setCancelable(true)
        window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())

        initListeners()
    }

    private fun initListeners() {
        binding.btnSearchStamp.setOnClickListener {
            activity.showInterstitialAd {
                activity.startActivity(
                    Intent(activity, SearchStampActivity::class.java)
                )
                dismiss()
            }
        }

        binding.btnSearchCoin.setOnClickListener {
            activity.showInterstitialAd {
                activity.startActivity(
                    Intent(activity, SearchCoinActivity::class.java)
                )
                dismiss()
            }
        }
    }
}
