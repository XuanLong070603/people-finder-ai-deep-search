package fxc.dev.fox_ads.nativeAd.view

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.LayoutRes
import androidx.core.view.children
import com.faltenreich.skeletonlayout.Skeleton
import com.faltenreich.skeletonlayout.SkeletonConfig
import com.faltenreich.skeletonlayout.SkeletonLayout
import com.faltenreich.skeletonlayout.createSkeleton
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import fxc.dev.ads_debug_kit.AdsDebugLogFormat as AdsLog
import fxc.dev.ads_debug_kit.AdsDebugLogFormat.Tag as AdDebugTags
import fxc.dev.fox_ads.R
import fxc.dev.fox_ads.databinding.ViewNativeAdBinding
import fxc.dev.fox_ads.nativeAd.NativeAdCalculator
import fxc.dev.fox_ads.nativeAd.NativeAdDebugMetadataStore
import timber.log.Timber

class ViewNativeAd : FrameLayout {
    // DO NOT MODIFY ads_debug Timber format unless maintaining AndroidAdsDebugKit parser.
    private var binding: ViewNativeAdBinding? = null
    private var nativeAdViewLayout: View? = null
    private var hasNativeAd = false
    private var skeleton: Skeleton? = null
    @LayoutRes
    var nativeAdLayoutRes: Int = R.layout.layout_medium_native_ads
        private set
    @LayoutRes
    var inAppFallbackLayoutRes: Int = 0
        private set

    constructor(context: Context) : super(context) {
        init(null, 0)
    }

    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs) {
        init(attrs, 0)
    }

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(
        context,
        attrs,
        defStyleAttr
    ) {
        init(attrs, defStyleAttr)
    }

    private fun init(attrs: AttributeSet?, defStyle: Int) {
        binding = ViewNativeAdBinding.inflate(LayoutInflater.from(context))
        addView(binding?.root)

        // Load attributes
        val styledAttributes = context.theme.obtainStyledAttributes(
            attrs,
            R.styleable.ViewNativeAd,
            defStyle,
            0
        )
        nativeAdLayoutRes = styledAttributes.getResourceId(
            R.styleable.ViewNativeAd_native_ad_layout,
            R.layout.layout_medium_native_ads
        )
        inAppFallbackLayoutRes = styledAttributes.getResourceId(
            R.styleable.ViewNativeAd_in_app_fallback_layout,
            0
        )
        val maskColor = styledAttributes.getColor(
            R.styleable.ViewNativeAd_mask_color,
            resources.getColor(R.color.viewNativeAdMaskColor, context.theme)
        )
        val shimmerColor = styledAttributes.getColor(
            R.styleable.ViewNativeAd_shimmer_color,
            resources.getColor(R.color.viewNativeAdShimmerColor, context.theme)
        )
        styledAttributes.recycle()

        binding?.run {
            // Inflate and add the native ad layout to ViewFlipper
            nativeAdViewLayout = LayoutInflater.from(context).inflate(nativeAdLayoutRes, null)
            viewFlipper.addView(nativeAdViewLayout)

            // Create Skeleton for the inflated layout
            skeleton = nativeAdViewLayout?.createSkeleton(
                config = SkeletonConfig(
                    maskColor = maskColor,
                    maskCornerRadius = 8f,
                    showShimmer = true,
                    shimmerColor = shimmerColor,
                    shimmerDurationInMillis = 1500L,
                    shimmerDirection = SkeletonLayout.DEFAULT_SHIMMER_DIRECTION,
                    shimmerAngle = 20
                )
            )
            skeleton?.showSkeleton()
        }
    }

    fun setLayoutNativeAd(@LayoutRes newLayoutRes: Int) {
        nativeAdLayoutRes = newLayoutRes

        if (nativeAdViewLayout != null) {
            binding?.viewFlipper?.removeAllViews()
        }

        val newNativeAdViewLayout = LayoutInflater.from(context).inflate(newLayoutRes, null)
        binding?.viewFlipper?.addView(newNativeAdViewLayout)

        nativeAdViewLayout = newNativeAdViewLayout

        skeleton = nativeAdViewLayout?.createSkeleton(
            config = SkeletonConfig(
                maskColor = resources.getColor(R.color.viewNativeAdMaskColor, context.theme),
                maskCornerRadius = 8f,
                showShimmer = true,
                shimmerColor = resources.getColor(R.color.viewNativeAdShimmerColor, context.theme),
                shimmerDurationInMillis = 1500L,
                shimmerDirection = SkeletonLayout.DEFAULT_SHIMMER_DIRECTION,
                shimmerAngle = 20
            )
        )

        skeleton?.showSkeleton()
    }


    fun populate(nativeAd: NativeAd) {
        NativeAdDebugMetadataStore.get(nativeAd)?.let { metadata ->
            Timber.tag(AdDebugTags.NATIVE).d("${AdsLog.MARKER} event=${AdsLog.Event.POPULATE} unit=${AdsLog.Unit.NATIVE} placement=${metadata.placement} adUnit=${metadata.adUnitId} network=${nativeAd.responseInfo?.loadedAdapterResponseInfo?.adSourceName}")
        }
        val nativeContainerView = getNativeContainerView()
        binding?.viewFlipper?.removeAllViews()
        nativeContainerView?.detachFromParent()
        nativeContainerView?.let { binding?.viewFlipper?.addView(it) }
        if (nativeAdViewLayout is NativeAdView) {
            skeleton?.showOriginal()
            NativeAdCalculator.populateNativeAdView(
                nativeAd,
                nativeAdViewLayout as NativeAdView
            )
            hasNativeAd = true
            binding?.viewFlipper?.displayedChild = 0
        } else if (nativeAdViewLayout is ViewGroup) {
            val viewGroup = nativeAdViewLayout as ViewGroup
            for (child in viewGroup.children) {
                if (child is NativeAdView) {
                    skeleton?.showOriginal()
                    NativeAdCalculator.populateNativeAdView(nativeAd, child)
                    hasNativeAd = true
                    binding?.viewFlipper?.displayedChild = 0
                    break
                }
            }
        } else {
            Timber.tag(AdDebugTags.NATIVE).e("event=populate_failed reason=missing_native_ad_view view=${this::class.java.simpleName}")
        }
    }

    fun populateCustomAd(customView: View) {
        Timber.tag(AdDebugTags.NATIVE).d("event=populate_in_app_fallback view=${this::class.java.simpleName} customView=${customView::class.java.simpleName}")
        skeleton?.showOriginal()
        hasNativeAd = false

        binding?.viewFlipper?.removeAllViews()
        customView.detachFromParent()
        binding?.viewFlipper?.addView(customView)
        binding?.viewFlipper?.displayedChild = 0
    }

    fun hasNativeAd(): Boolean = hasNativeAd

    private fun getNativeContainerView(): View? {
        val nativeView = nativeAdViewLayout ?: return null
        val nativeViewParent = nativeView.parent
        return if (nativeViewParent is View && nativeViewParent !== binding?.viewFlipper) {
            nativeViewParent
        } else {
            nativeView
        }
    }

    private fun View.detachFromParent() {
        (parent as? ViewGroup)?.removeView(this)
    }

}
