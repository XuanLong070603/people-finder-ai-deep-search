package fxc.dev.app.ui.chat

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import fxc.dev.app.databinding.ItemChatSampleBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.chat.ChatSampleAdapter.VH

class ChatSampleAdapter(
    private val onClick: (String) -> Unit
) : ListAdapter<String, VH>(ChatItemSampleDiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemChatSampleBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }

    inner class VH(private val binding: ItemChatSampleBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(data: String) {
            binding.apply {
                tv.text = data
                root.safeClickListener {
                    onClick.invoke(data)
                }
            }
        }
    }

    object ChatItemSampleDiffCallback : DiffUtil.ItemCallback<String>() {
        override fun areItemsTheSame(oldItem: String, newItem: String): Boolean {
            return oldItem == newItem
        }

        override fun areContentsTheSame(oldItem: String, newItem: String): Boolean {
            return oldItem == newItem
        }
    }
}
