package fxc.dev.app.ui.category.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import fxc.dev.app.databinding.ItemMainCategoryBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.category.PeopleCategory

class PeopleCategoryAdapter(
    private val onItemClick: (PeopleCategory) -> Unit = {}
) :
    ListAdapter<PeopleCategory, PeopleCategoryAdapter.VH>(PeopleCategoryDiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        return VH(ItemMainCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position), onItemClick)
    }

    class VH(private val binding: ItemMainCategoryBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: PeopleCategory, onItemClick: (PeopleCategory) -> Unit) {
            binding.ivCategory.setImageResource(item.iconRes)
            binding.tvCategory.setText(item.titleRes)
            binding.root.safeClickListener {
                onItemClick(item)
            }
        }
    }

    object PeopleCategoryDiffCallback : DiffUtil.ItemCallback<PeopleCategory>() {
        override fun areItemsTheSame(oldItem: PeopleCategory, newItem: PeopleCategory): Boolean {
            return oldItem == newItem
        }

        override fun areContentsTheSame(oldItem: PeopleCategory, newItem: PeopleCategory): Boolean {
            return oldItem == newItem
        }
    }
}
