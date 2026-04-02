package fxc.dev.app.ui.search

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import fxc.dev.app.R
import fxc.dev.app.databinding.ItemListCountryBinding
import fxc.dev.app.databinding.ItemListDropCountryBinding
import fxc.dev.core.domain.model.country.Countries

class SpinnerAdapter(
    private val items: List<Countries>,
) : BaseAdapter() {
    override fun getCount(): Int = items.size - 1

    override fun getItem(position: Int): Any = items[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val viewHolder: VH
        val view: View

        if (convertView == null) {
            val binding =
                ItemListCountryBinding.inflate(LayoutInflater.from(parent?.context), parent, false)
            view = binding.root
            viewHolder = VH(binding)
            view.tag = viewHolder
        } else {
            view = convertView
            viewHolder = view.tag as VH
        }

        viewHolder.onBind(items[position])

        return view
    }

    override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val viewHolder: DropVH
        val view: View

        if (convertView == null) {
            val binding =
                ItemListDropCountryBinding.inflate(LayoutInflater.from(parent?.context), parent, false)
            view = binding.root
            viewHolder = DropVH(binding)
            view.tag = viewHolder
        } else {
            view = convertView
            viewHolder = view.tag as DropVH
        }

        viewHolder.onBind(items[position])

        return view
    }

    class VH(val binding: ItemListCountryBinding) : RecyclerView.ViewHolder(binding.root) {
        fun onBind(items: Countries) {
            Glide.with(itemView.context).load(items.image).placeholder(R.drawable.ic_circle_flag)
                .into(binding.imgFlag)
            binding.tvCountryName.text = items.country
        }
    }

    class DropVH(val binding: ItemListDropCountryBinding) : RecyclerView.ViewHolder(binding.root) {
        fun onBind(items: Countries) {
            Glide.with(itemView.context).load(items.image).placeholder(R.drawable.ic_circle_flag)
                .into(binding.imgFlag)
            binding.tvCountryName.text = items.country
        }
    }
}
