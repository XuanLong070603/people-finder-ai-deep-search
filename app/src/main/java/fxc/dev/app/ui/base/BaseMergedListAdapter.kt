package fxc.dev.app.ui.base

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import androidx.viewbinding.ViewBinding
import fxc.dev.ads_debug_kit.AdsDebugLogFormat as AdsLog
import fxc.dev.app.R
import fxc.dev.ads_debug_kit.AdsDebugLogFormat.Tag as AdDebugTags
import fxc.dev.fox_ads.nativeAd.ItemOrAd
import fxc.dev.fox_ads.nativeAd.NativeAdCalculator
import fxc.dev.fox_ads.nativeAd.NativeAdDebugMetadataStore
import timber.log.Timber

abstract class BaseMergedListAdapter<Item : ItemOrAd<*>>(
    context: Context,
    diffUtil: DiffUtil.ItemCallback<Item>,
    private val adsMargin: Margin = Margin()
) : ListAdapter<Item, RecyclerView.ViewHolder>(diffUtil) {
    // DO NOT MODIFY ads_debug Timber format unless maintaining AndroidAdsDebugKit parser.

    private val inflater = LayoutInflater.from(context)

    abstract fun onCreateVH(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder

    abstract fun onBindVH(holder: ItemVH, position: Int)

    override fun getItemViewType(position: Int) = getItem(position).viewType

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = getItem(position)) {
            is ItemOrAd.Ad -> {
                holder as AdsVH
                holder.view.visibility = View.VISIBLE
                runCatching {
                    NativeAdDebugMetadataStore.get(item.nativeAd)?.let { metadata ->
                        Timber.tag(AdDebugTags.NATIVE).d("${AdsLog.MARKER} event=${AdsLog.Event.POPULATE} unit=${AdsLog.Unit.NATIVE} placement=${metadata.placement} adUnit=${metadata.adUnitId} source=list position=$position network=${item.nativeAd.responseInfo?.loadedAdapterResponseInfo?.adSourceName}")
                    } ?: Timber.tag(AdDebugTags.NATIVE).d("event=list_bind_native position=$position adapter=${item.nativeAd.responseInfo?.loadedAdapterResponseInfo?.adSourceName}")
                    NativeAdCalculator.populateNativeAdView(
                        item.nativeAd,
                        holder.view.findViewById(
                            R.id.nativeViewSmall
                        ),
                    )
                }.onFailure {
                    Timber.tag(AdDebugTags.NATIVE).e(it, "event=list_bind_failed position=$position")
                    holder.view.visibility = View.GONE
                }
            }

            else -> {
                onBindVH((holder as ItemVH), position)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        when (viewType) {
            ItemOrAd.VIEW_TYPE_AD -> {
                val view = inflater.inflate(
                    R.layout.layout_small_native_ads,
                    parent,
                    false,
                )

                val params = ViewGroup.MarginLayoutParams(view.layoutParams)
                params.setMargins(
                    adsMargin.start,
                    adsMargin.top,
                    adsMargin.end,
                    adsMargin.bottom
                )
                view.layoutParams = params

                AdsVH(view)
            }

            ItemOrAd.VIEW_TYPE_ITEM -> {
                onCreateVH(parent, viewType)
            }

            else -> {
                error("Unknown view type: $viewType")
            }
        }

    fun getDataItem(position: Int) = when (val item = getItem(position)) {
        is ItemOrAd.Item<*> -> item.item

        else -> null
    }

    data class Margin(
        val start: Int = 0,
        val top: Int = 0,
        val end: Int = 0,
        val bottom: Int = 0
    )
}

class ItemVH(val binding: ViewBinding) : RecyclerView.ViewHolder(binding.root)

class AdsVH(val view: View) : RecyclerView.ViewHolder(view)
