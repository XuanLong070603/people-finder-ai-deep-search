package fxc.dev.app.ui.base

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewbinding.ViewBinding
import com.google.android.gms.ads.nativead.NativeAd
import fxc.dev.app.utils.AdsConstants.TIME_INTERVAL_LOAD_NATIVE_AD
import fxc.dev.common.Fox
import fxc.dev.fox_ads.ads
import fxc.dev.fox_ads.nativeAd.view.ViewNativeAd
import fxc.dev.fox_tracking.firebase.FirebaseScreenTracker
import fxc.dev.fox_tracking.tracking
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

abstract class BaseFragment<ViewBindingType : ViewBinding, ViewModelType : BaseViewModel> :
    Fragment(),
    ViewBindingHolder<ViewBindingType> by ViewBindingHolderImpl() {
    protected abstract val viewModel: ViewModelType

    private var lastTimeLoadNativeAd = 0L
    private var isReadyToRefreshNativeAd = false
    private var nativeAutoRefreshJob: Job? = null

    private var _mContext: Context? = null

    protected val mContext: Context
        get() = requireNotNull(_mContext)

    protected val binding: ViewBindingType
        get() = requireBinding()

    override fun onAttach(context: Context) {
        super.onAttach(context)
        _mContext = context
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? = initBinding(
        binding = setupViewBinding(inflater, container),
        lifecycle = viewLifecycleOwner.lifecycle,
        className = this::class.simpleName,
        onBound = null
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        init(savedInstanceState)
    }

    override fun onResume() {
        super.onResume()
        Fox.tracking.lastScreenBeforeSubscription = this::class.java.simpleName
        FirebaseScreenTracker.trackScreen(this::class.java.simpleName) // track screen firebase analytics
    }

    abstract fun setupViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?
    ): ViewBindingType

    abstract fun init(savedInstanceState: Bundle?)

    override fun onDetach() {
        _mContext = null
        super.onDetach()
    }

    override fun onStop() {
        super.onStop()
        (activity as? BaseActivity<*, *>)?.dismissFullScreenLoadingDialog()
    }

    override fun onDestroy() {
        super.onDestroy()
        (activity as? BaseActivity<*, *>)?.dismissFullScreenLoadingDialog()
        stopNativeAutoRefreshTimer()
    }

    fun showInterstitialAd(callback: () -> Unit) {
        (activity as? BaseActivity<*, *>)?.showInterstitialAd(callback)
    }

    fun loadSingleNative(
        viewNativeAd: ViewNativeAd,
        adId: Int,
        autoRefresh: Boolean = true
    ) {
        if (!canLoadNativeAd()) return

        if (autoRefresh) {
            startNativeAutoRefreshTimer { loadSingleNative(viewNativeAd, adId) }
        }

        if (isReadyToRefreshNativeAd) {
            Fox.ads.refreshNativeAd(
                adId = adId,
                onAdLoaded = {
                    preparePopulateNativeAdView(it, viewNativeAd)
                    isReadyToRefreshNativeAd = false
                }
            )
            return
        }

        val preloadNativeAd = Fox.ads.getPreloadNativeAdById(adId)

        if (preloadNativeAd != null) {
            preparePopulateNativeAdView(preloadNativeAd, viewNativeAd)
        } else {
            Fox.ads.preloadNativeAd(
                adId = adId,
                onAdLoaded = {
                    preparePopulateNativeAdView(it, viewNativeAd)
                }
            )
        }
    }

    fun loadSingleNative(
        listPairNative: List<Triple<ViewNativeAd, Int, Boolean>>
    ) {
        if (!canLoadNativeAd()) return

        if (isReadyToRefreshNativeAd) {
            listPairNative.forEachIndexed { index, triple ->
                Fox.ads.refreshNativeAd(
                    adId = triple.second,
                    onAdLoaded = {
                        preparePopulateNativeAdView(
                            it,
                            triple.first,
                            index != listPairNative.lastIndex
                        )
                        isReadyToRefreshNativeAd = index != listPairNative.lastIndex
                    }
                )
            }
            return
        }

        listPairNative.forEachIndexed { index, triple ->
            if (triple.third) {
                startNativeAutoRefreshTimer { loadSingleNative(triple.first, triple.second) }
            }

            val preloadNativeAd = Fox.ads.getPreloadNativeAdById(triple.second)

            if (preloadNativeAd != null) {
                preparePopulateNativeAdView(
                    preloadNativeAd,
                    triple.first,
                    index != listPairNative.lastIndex
                )
            } else {
                Fox.ads.preloadNativeAd(
                    adId = triple.second,
                    onAdLoaded = {
                        preparePopulateNativeAdView(
                            it,
                            triple.first,
                            index != listPairNative.lastIndex
                        )
                    }
                )
            }
        }
    }

    fun startNativeAutoRefreshTimer(loadNativeCallback: () -> Unit) {
        if (viewModel.isSubscribed) return

        if (nativeAutoRefreshJob?.isActive == true) return

        nativeAutoRefreshJob = lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (isActive) {
                    delay(TIME_INTERVAL_LOAD_NATIVE_AD)

                    isReadyToRefreshNativeAd = true

                    if ((activity as? BaseActivity<*, *>)?.isFullDialogShowing() == false) {
                        loadNativeCallback.invoke()
                    }
                }
            }
        }
    }

    fun stopNativeAutoRefreshTimer() {
        nativeAutoRefreshJob?.cancel()
        nativeAutoRefreshJob = null
    }

    private fun canLoadNativeAd(): Boolean {
        return System.currentTimeMillis() - lastTimeLoadNativeAd >=
                TIME_INTERVAL_LOAD_NATIVE_AD.inWholeMilliseconds
                && !viewModel.isSubscribed
    }

    private fun preparePopulateNativeAdView(
        nativeAd: NativeAd,
        viewNativeAd: ViewNativeAd,
        isNoDelay: Boolean = false
    ) {
        if (!isNoDelay) {
            lastTimeLoadNativeAd = System.currentTimeMillis()
        }
        viewNativeAd.populate(nativeAd)
    }

    fun showWarningLeaving(callback: (() -> Unit)?) {
        (activity as BaseActivity<*, *>).showWarningLeaving(callback)
    }

    fun showSaleOffInApp(applyExtra: ((Intent) -> Unit)? = null, callback: (() -> Unit)? = null) {
        (activity as? BaseActivity<*, *>)?.showSaleOffInApp(applyExtra, callback)
    }
}
