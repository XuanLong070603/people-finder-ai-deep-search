package fxc.dev.app.ui.main.collection.my_collection

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.asLiveData
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.FragmentMyCollectionBinding
import fxc.dev.app.extensions.showDeleteCollectionDialog
import fxc.dev.app.extensions.showShortToast
import fxc.dev.app.ui.base.BaseFragment
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.app.utils.state.LocalState
import fxc.dev.app.widgets.dialog.EditNameCollectionDialog
import fxc.dev.core.domain.model.coin.Collection

@AndroidEntryPoint
class MyCollectionFragment : BaseFragment<FragmentMyCollectionBinding, MyCollectionVM>() {

    override val viewModel: MyCollectionVM by viewModels()

    private val myCollectionAdapter by lazy {
        MyCollectionAdapter(
            onItemClick = {
                showInterstitialAd {
                    goToCollection(it.first)
                }
            },
            onEditNameClick = {
                showEditNameDialog(it)
            },
            onDeleteClick = {
                requireActivity().showDeleteCollectionDialog(
                    onConfirm = {
                        viewModel.deleteCollection(it)
                    }
                )
            }
        )
    }

    private var newCollectionDialog: EditNameCollectionDialog? = null

    private var editNameCollectionDialog: EditNameCollectionDialog? = null

    override fun setupViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ) = FragmentMyCollectionBinding.inflate(inflater, container, false)

    override fun init(savedInstanceState: Bundle?) {
        initView()
        initListener()
        bindVM()
    }

    override fun onResume() {
        super.onResume()
        loadSingleNative(binding.viewNativeAd, NativeAdIdUtils.hasMediaId)
    }

    private fun initView() {
        binding.rvMyCollection.adapter = myCollectionAdapter

        binding.rvMyCollection.itemAnimator = null
    }

    private fun initListener() {
        binding.mcvAddCollection.setOnClickListener {
            showNewDialog()
        }
    }

    private fun bindVM() {
        viewModel.coinCollectionState.asLiveData().observe(this) { state ->
            when (state) {
                is LocalState.Success -> {
                    val allCoins = state.data.flatMap { it.first.coins }

                    binding.tvCollectionValue.text = viewModel.getTotalCollectionValues(allCoins)
                    binding.tvCoins.text = getString(R.string.d_coins_color, allCoins.size)
                    binding.tvIssuer.text = getString(R.string.d_issuer_color, state.data.size)
                    binding.llEmpty.isVisible = state.data.isEmpty()
                }

                else -> {}
            }
        }

        viewModel.coinCollectionState.asLiveData().observe(this) {
            when (it) {
                is LocalState.Success -> {
                    myCollectionAdapter.submitList(it.data)
                }

                else -> {}
            }
        }

        viewModel.hasPurchased.asLiveData().observe(this) {
            binding.viewNativeAd.isVisible = !it && !viewModel.isSubscribedAds
        }
    }

    private fun showEditNameDialog(collection: Collection) {
        if (editNameCollectionDialog == null) {
            editNameCollectionDialog =
                EditNameCollectionDialog(requireActivity(), collection.name).apply {
                    setOnEditNameListener { name ->
                        if (viewModel.isDuplicateCollectionName(name)) {
                            context.showShortToast(context.getString(R.string.collection_name_already_exists))
                            return@setOnEditNameListener
                        }
                        viewModel.updateCollection(collection.copy(name = name))
                        safeDismiss()
                    }
                }
        }
        editNameCollectionDialog?.show()
    }

    private fun showNewDialog() {
        if (newCollectionDialog == null) {
            newCollectionDialog =
                EditNameCollectionDialog(requireActivity(), "").apply {
                    setOnEditNameListener { name ->
                        viewModel.addCoinCollection(name, listOf())
                        safeDismiss()
                    }
                }
        }
        newCollectionDialog?.show()
    }

    private fun goToCollection(collection: Collection) {
        startActivity(Intent(requireActivity(), MyCollectionActivity::class.java).apply {
            putExtra(MyCollectionActivity.COLLECTION_ID, collection.id)
        })
    }


    companion object {
        @JvmStatic
        fun newInstance() = MyCollectionFragment()
    }
}
