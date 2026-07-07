package fxc.dev.app.ui.language

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import fxc.dev.app.R
import fxc.dev.app.databinding.ItemLanguageBinding
import fxc.dev.app.extensions.safeClickListener

class LanguageAdapter(
    private val onClick: (LanguageModel) -> Unit,
) : ListAdapter<LanguageModel, LanguageAdapter.VH>(LanguageDiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemLanguageBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }

    inner class VH(private val binding: ItemLanguageBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(data: LanguageModel) {
            binding.apply {
                tvLanguage.text = data.title

                ivLanguage.setImageResource(data.image)

                ivSelect.setImageResource(
                    if (data.checked) {
                        R.drawable.ic_language_radio_checked
                    } else {
                        R.drawable.ic_language_radio_unchecked
                    }
                )

                root.strokeColor = root.context.getColor(R.color.pf_neutral_color_1)

                root.safeClickListener {
                    onClick.invoke(data)
                }
            }
        }
    }

    object LanguageDiffCallback : DiffUtil.ItemCallback<LanguageModel>() {
        override fun areItemsTheSame(oldItem: LanguageModel, newItem: LanguageModel): Boolean {
            return oldItem.languageCode == newItem.languageCode
        }

        override fun areContentsTheSame(oldItem: LanguageModel, newItem: LanguageModel): Boolean {
            return oldItem == newItem
        }

        override fun getChangePayload(oldItem: LanguageModel, newItem: LanguageModel): Boolean {
            return oldItem.checked != newItem.checked
        }
    }
}
