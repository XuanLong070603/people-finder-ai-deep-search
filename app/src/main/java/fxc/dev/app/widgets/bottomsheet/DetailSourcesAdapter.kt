package fxc.dev.app.widgets.bottomsheet

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import fxc.dev.app.databinding.ViewDetailMoreSourceItemBinding
import fxc.dev.app.extensions.safeClickListener

class DetailSourcesAdapter(
    private val onItemClick: (DetailSourceItem) -> Unit = {}
) :
    ListAdapter<DetailSourceItem, DetailSourcesAdapter.VH>(DetailSourceDiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ViewDetailMoreSourceItemBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position), onItemClick)
    }

    class VH(private val binding: ViewDetailMoreSourceItemBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: DetailSourceItem, onItemClick: (DetailSourceItem) -> Unit) {
            binding.tvSourceTitle.setText(item.titleRes)
            binding.tvSourceDescription.setText(item.descriptionRes)
            binding.ivSourceThumbnail.isVisible = item.imageRes != null
            binding.ivSourceLink.isVisible = item.imageRes == null
            item.imageRes?.let(binding.ivSourceThumbnail::setImageResource)
            binding.root.safeClickListener {
                onItemClick(item)
            }
        }
    }

    object DetailSourceDiffCallback : DiffUtil.ItemCallback<DetailSourceItem>() {
        override fun areItemsTheSame(oldItem: DetailSourceItem, newItem: DetailSourceItem): Boolean {
            return oldItem.titleRes == newItem.titleRes
        }

        override fun areContentsTheSame(oldItem: DetailSourceItem, newItem: DetailSourceItem): Boolean {
            return oldItem == newItem
        }
    }
}

data class DetailSourceItem(
    val titleRes: Int,
    val descriptionRes: Int,
    val imageRes: Int? = null,
    val url: String
)
