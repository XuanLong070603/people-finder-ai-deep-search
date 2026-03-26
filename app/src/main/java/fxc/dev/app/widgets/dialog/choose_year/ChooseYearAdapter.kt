package fxc.dev.app.widgets.dialog.choose_year

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.AsyncDifferConfig
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import fxc.dev.app.databinding.ItemChooseYearBinding
import fxc.dev.app.extensions.safeClickListener
import java.util.concurrent.Executors

class ChooseYearAdapter(private val onItemClick: (String) -> Unit) :
    ListAdapter<String, ChooseYearAdapter.VH>(
        AsyncDifferConfig.Builder(ChooseYearCallback)
            .setBackgroundThreadExecutor(Executors.newSingleThreadExecutor())
            .build(),
    ) {

    object ChooseYearCallback : DiffUtil.ItemCallback<String>() {
        override fun areItemsTheSame(oldItem: String, newItem: String): Boolean {
            return oldItem == newItem
        }

        override fun areContentsTheSame(oldItem: String, newItem: String): Boolean {
            return oldItem == newItem
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): VH {
        return VH(
            ItemChooseYearBinding.inflate(LayoutInflater.from(parent.context), parent, false),
        )
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.onBind(getItem(position))
    }

    inner class VH(val binding: ItemChooseYearBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun onBind(item: String) {
            binding.tv.text = item

            binding.root.safeClickListener {
                onItemClick.invoke(item)
            }

        }
    }
}
