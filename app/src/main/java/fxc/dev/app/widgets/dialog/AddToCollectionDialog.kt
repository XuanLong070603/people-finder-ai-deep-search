package fxc.dev.app.widgets.dialog

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StyleRes
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.asLiveData
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import fxc.dev.app.R
import fxc.dev.app.databinding.DialogAddToCollectionBinding
import fxc.dev.app.databinding.LayoutMyCollectionBinding
import fxc.dev.app.databinding.LayoutNewCollectionBinding
import fxc.dev.app.extensions.hideSoftKeyboard
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.showDeleteCollectionDialog
import fxc.dev.app.extensions.showShortToast
import fxc.dev.app.ui.main.collection.my_collection.CollectionWithSelector
import fxc.dev.app.ui.main.collection.my_collection.MyCollectionAdapter
import fxc.dev.app.ui.main.collection.my_collection.MyCollectionVM
import fxc.dev.app.utils.state.LocalState
import fxc.dev.core.domain.model.coin.Collection
import fxc.dev.core.domain.model.coin.CollectionCoin

class AddToCollectionDialog(
    private val context: Context,
    private val owner: LifecycleOwner,
    private val collectionCoin: CollectionCoin,
    @StyleRes theme: Int = R.style.CustomBottomSheetDialogTheme
) :
    BottomSheetDialog(context, theme) {
    private val binding = DialogAddToCollectionBinding.inflate(LayoutInflater.from(context))

    private val viewModel: MyCollectionVM by lazy {
        ViewModelProvider(context as ViewModelStoreOwner)[MyCollectionVM::class.java]
    }

    private var onNewCollection: (() -> Unit)? = null

    private var editNameCollectionDialog: EditNameCollectionDialog? = null

    private var coin = collectionCoin

    init {
        setContentView(binding.root)

        val bottomSheet = findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
        bottomSheet?.let {
            val behavior = BottomSheetBehavior.from(it)
            behavior.isDraggable = false
            behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }

        setCanceledOnTouchOutside(false)
        initView()
        initListener()
        bindVM()
    }

    private fun initView() {
        binding.vpAddToCollection.run {
            isUserInputEnabled = false
            offscreenPageLimit = 2
            adapter = AddToCollectionPagerAdapter(
                context = context,
                onCreateCollection = {
                    if (viewModel.isDuplicateCollectionName(it)) {
                        context.showShortToast(context.getString(R.string.collection_name_already_exists))
                        return@AddToCollectionPagerAdapter
                    }
                    viewModel.addCoinCollection(it, listOf(coin))
                },
                onSelectCollection = {
                    viewModel.toggleSelectedCollection(it)
                },
                onAddToMyCollection = {
                    viewModel.addCoinToSelectedCollections(coin) {
                        context.showShortToast(context.getString(R.string.no_collection_selected))
                    }
                },
                onEditCollection = {
                    if (editNameCollectionDialog == null) {
                        editNameCollectionDialog =
                            EditNameCollectionDialog(context, it.name).apply {
                                setOnEditNameListener { name ->
                                    if (viewModel.isDuplicateCollectionName(name)) {
                                        context.showShortToast(context.getString(R.string.collection_name_already_exists))
                                        return@setOnEditNameListener
                                    }
                                    viewModel.updateCollection(it.copy(name = name))
                                    safeDismiss()
                                }
                            }
                    }
                    editNameCollectionDialog?.show()
                },
                onDeleteCollection = {
                    context.showDeleteCollectionDialog(
                        onConfirm = {
                            viewModel.deleteCollection(it)
                        }
                    )
                }
            )
        }
    }

    private fun initListener() {
        binding.btnClose.safeClickListener {
            safeDismiss()
        }

        binding.tlAddToCollection.getTabAt(0)?.view?.setOnClickListener {
            binding.vpAddToCollection.currentItem = 0
        }

        binding.tlAddToCollection.getTabAt(1)?.view?.setOnClickListener {
            binding.vpAddToCollection.currentItem = 1
        }
    }

    private fun bindVM() {
        viewModel.coinCollectionState
            .asLiveData()
            .observe(owner) { state ->
                when (state) {
                    is LocalState.Success -> {
                        (binding.vpAddToCollection.adapter as? AddToCollectionPagerAdapter)
                            ?.myCollectionVH
                            ?.submitData(state.data)
                    }

                    else -> {}
                }
            }

        viewModel.insertResult.asLiveData().observe(owner) {
            if (it == true) {
                onNewCollection?.invoke()
            }
        }
    }

    fun setOnNewCollectionListener(listener: () -> Unit) {
        onNewCollection = listener
    }

    fun safeDismiss() {
        binding.root.hideSoftKeyboard()
        if (isShowing) dismiss()
    }

    inner class AddToCollectionPagerAdapter(
        private val context: Context,
        private val onCreateCollection: (String) -> Unit = {},
        private val onSelectCollection: (Long) -> Unit = {},
        private val onAddToMyCollection: () -> Unit = {},
        private val onEditCollection: (Collection) -> Unit = {},
        private val onDeleteCollection: (Collection) -> Unit = {}
    ) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        var myCollectionVH: MyCollectionVH? = null

        override fun getItemCount(): Int = 2

        override fun getItemViewType(position: Int): Int = position

        inner class NewCollectionVH(val binding: LayoutNewCollectionBinding) :
            RecyclerView.ViewHolder(binding.root)

        inner class MyCollectionVH(val binding: LayoutMyCollectionBinding) :
            RecyclerView.ViewHolder(binding.root) {

            val myCollectionAdapter = MyCollectionAdapter(
                onItemClick = {
                    onSelectCollection.invoke(it.first.id)
                },
                onEditNameClick = {
                    onEditCollection.invoke(it)
                },
                onDeleteClick = {
                    onDeleteCollection.invoke(it)
                }
            )

            init {
                binding.rvMyCollection.adapter = myCollectionAdapter
            }

            fun submitData(list: List<CollectionWithSelector>) {
                myCollectionAdapter.submitList(list)
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {

            return when (viewType) {
                0 -> {
                    val binding = LayoutNewCollectionBinding.inflate(
                        LayoutInflater.from(context), parent, false
                    )
                    NewCollectionVH(binding)
                }

                else -> {
                    val binding = LayoutMyCollectionBinding.inflate(
                        LayoutInflater.from(context), parent, false
                    )
                    MyCollectionVH(binding)
                }
            }
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {

            when (holder) {
                is NewCollectionVH -> {
                    holder.binding.apply {
                        btnCreate.safeClickListener {
                            val name = edtName.text.toString()
                            if (name.isBlank()) {
                                edtName.error =
                                    holder.binding.root.context.getString(R.string.input_must_not_be_empty)
                                return@safeClickListener
                            }
                            onCreateCollection(name)
                        }
                    }
                }


                is MyCollectionVH -> {
                    myCollectionVH = holder
                    holder.binding.apply {
                        btnContinue.safeClickListener {
                            onAddToMyCollection.invoke()
                        }
                    }
                }
            }
        }
    }
}
