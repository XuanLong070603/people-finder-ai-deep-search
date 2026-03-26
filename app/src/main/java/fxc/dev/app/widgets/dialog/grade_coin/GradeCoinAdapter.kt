package fxc.dev.app.widgets.dialog.grade_coin

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.AsyncDifferConfig
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import fxc.dev.app.databinding.ItemGradeCoinBinding
import fxc.dev.app.extensions.safeClickListener
import java.util.concurrent.Executors

class GradeCoinAdapter(private val onItemClick: (GradeCoin) -> Unit) :
    ListAdapter<GradeCoin, GradeCoinAdapter.VH>(
        AsyncDifferConfig.Builder(GradeCoinCallback)
            .setBackgroundThreadExecutor(Executors.newSingleThreadExecutor())
            .build(),
    ) {

    object GradeCoinCallback : DiffUtil.ItemCallback<GradeCoin>() {
        override fun areItemsTheSame(oldItem: GradeCoin, newItem: GradeCoin): Boolean {
            return oldItem.abbrev == newItem.abbrev
        }

        override fun areContentsTheSame(oldItem: GradeCoin, newItem: GradeCoin): Boolean {
            return oldItem == newItem
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): VH {
        return VH(
            ItemGradeCoinBinding.inflate(LayoutInflater.from(parent.context), parent, false),
        )
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.onBind(getItem(position))
    }

    inner class VH(val binding: ItemGradeCoinBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun onBind(item: GradeCoin) {
            binding.mcvGrade.setCardBackgroundColor(
                binding.mcvGrade.resources.getColor(
                    item.color,
                    null
                )
            )

            binding.tvAbbrev.text = item.abbrev

            binding.tvName.text = binding.tvName.resources.getString(item.titleRes)

            binding.tvDesc.text = binding.tvDesc.resources.getString(item.descriptionRes)

            binding.root.safeClickListener {
                onItemClick.invoke(item)
            }

        }
    }
}
