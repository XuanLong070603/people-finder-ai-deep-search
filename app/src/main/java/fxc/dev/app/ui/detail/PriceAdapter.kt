package fxc.dev.app.ui.detail

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.AsyncDifferConfig
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import fxc.dev.app.databinding.ItemPriceBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.core.domain.model.coin.Pricing
import java.util.concurrent.Executors
import kotlin.run

class PriceAdapter(private val onClick: (Pricing) -> Unit) :
    ListAdapter<Pricing, PriceAdapter.FileViewHolder>(
        AsyncDifferConfig.Builder(FileItemCallback)
            .setBackgroundThreadExecutor(Executors.newSingleThreadExecutor())
            .build(),
    ) {

    object FileItemCallback : DiffUtil.ItemCallback<Pricing>() {
        override fun areItemsTheSame(oldItem: Pricing, newItem: Pricing): Boolean {
            return oldItem.platform == newItem.platform
        }

        override fun areContentsTheSame(oldItem: Pricing, newItem: Pricing): Boolean {
            return oldItem == newItem
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): FileViewHolder {
        return FileViewHolder(
            ItemPriceBinding.inflate(LayoutInflater.from(parent.context), parent, false),
        )
    }

    override fun onBindViewHolder(holder: FileViewHolder, position: Int) {
        holder.onBind(getItem(position))
    }

    inner class FileViewHolder(val binding: ItemPriceBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun onBind(fileItem: Pricing) {
            binding.run {
                fileItem.run {
                    Glide.with(imgPrice).load(fileItem.image).into(imgPrice)
                    tvTitle.text = fileItem.title
                    btnPrice.text = fileItem.price
                    root.safeClickListener {
                        onClick(fileItem)
                    }
                }
            }
        }
    }
}
