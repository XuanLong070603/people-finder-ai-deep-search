package fxc.dev.app.ui.base

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewbinding.ViewBinding
import com.google.android.gms.ads.nativead.NativeAd
import fxc.dev.app.utils.AdsConstants.TIME_INTERVAL_LOAD_NATIVE_AD
import fxc.dev.app.utils.NativeAdIdUtils
import fxc.dev.app.utils.applyNativeInAppAdLayout
import fxc.dev.app.utils.resolveInAppFallbackLayoutRes
import fxc.dev.common.Fox
import fxc.dev.ads_debug_kit.AdsDebugLogFormat.Tag as AdDebugTags
import fxc.dev.fox_ads.ads
import fxc.dev.fox_ads.nativeAd.view.ViewNativeAd
import fxc.dev.fox_tracking.firebase.FirebaseScreenTracker
import fxc.dev.fox_tracking.tracking
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import timber.log.Timber

abstract class BaseFragment<ViewBindingType : ViewBinding, ViewModelType : BaseViewModel> :
    Fragment(),
    ViewBindingHolder<ViewBindingType> by ViewBindingHolderImpl() {
    protected abstract val viewModel: ViewModelType

    private var lastTimeLoadNativeAd = 0L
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
        autoRefresh: Boolean = true,
        isNativeFull: Boolean = false,
        @StringRes admobOnlyAdId: Int? = NativeAdIdUtils.hasMediaAdmobOnlyId
    ) {
        if (!canLoadNativeAd()) return

        if (autoRefresh) {
            startNativeAutoRefreshTimer {
                loadSingleNative(
                    viewNativeAd,
                    adId,
                    isNativeFull = isNativeFull,
                    admobOnlyAdId = admobOnlyAdId
                )
            }
        }

        val preloadNativeAd = Fox.ads.consumePreloadNativeAdOrLast(adId)

        if (preloadNativeAd != null) {
            preparePopulateNativeAdView(preloadNativeAd, viewNativeAd)
        } else {
            Fox.ads.refreshNativeAd(
                adId = adId,
                onAdLoaded = {
                    if (canUseNativeAdHost()) {
                        preparePopulateNativeAdView(it, viewNativeAd)
                    } else {
                        it.destroy()
                    }
                },
                onAdFailed = {
                    if (canUseNativeAdHost() && !viewNativeAd.hasNativeAd()) {
                        showNativeInAppAd(viewNativeAd, isNativeFull)
                    }
                },
                admobOnlyAdId = admobOnlyAdId
            )
        }
    }

    fun loadSingleNative(
        listPairNative: List<Triple<ViewNativeAd, Int, Boolean>>,
        @StringRes admobOnlyAdId: Int? = NativeAdIdUtils.hasMediaAdmobOnlyId
    ) {
        if (!canLoadNativeAd()) return

        listPairNative.forEachIndexed { index, triple ->
            if (triple.third) {
                startNativeAutoRefreshTimer {
                    loadSingleNative(
                        triple.first,
                        triple.second,
                        isNativeFull = false,
                        admobOnlyAdId = admobOnlyAdId
                    )
                }
            }

            val preloadNativeAd = Fox.ads.consumePreloadNativeAdOrLast(triple.second)

            if (preloadNativeAd != null) {
                preparePopulateNativeAdView(
                    preloadNativeAd,
                    triple.first,
                    index != listPairNative.lastIndex
                )
            } else {
                Fox.ads.refreshNativeAd(
                    adId = triple.second,
                    onAdLoaded = {
                        if (canUseNativeAdHost()) {
                            preparePopulateNativeAdView(
                                it,
                                triple.first,
                                index != listPairNative.lastIndex
                            )
                        } else {
                            it.destroy()
                        }
                    },
                    onAdFailed = {
                        if (canUseNativeAdHost() && !triple.first.hasNativeAd()) {
                            showNativeInAppAd(triple.first, false)
                        }
                    },
                    admobOnlyAdId = admobOnlyAdId
                )
            }
        }
    }

    private fun showNativeInAppAd(viewNativeAd: ViewNativeAd, isNativeFull: Boolean) {
        if (!canUseNativeAdHost()) return
        if (viewModel.isSubscribed || viewModel.isSubscribedAds) return

        Timber.tag(AdDebugTags.NATIVE).d("event=single_in_app_fallback_show host=${this::class.java.simpleName} isNativeFull=$isNativeFull")
        val inAppAdView = layoutInflater.inflate(
            viewNativeAd.resolveInAppFallbackLayoutRes(),
            viewNativeAd,
            false
        )
        inAppAdView.applyNativeInAppAdLayout(isNativeFull)
        inAppAdView.setOnClickListener {
            (activity as? BaseActivity<*, *>)?.showSaleOffInApp()
        }
        viewNativeAd.populateCustomAd(inAppAdView)
    }

    fun startNativeAutoRefreshTimer(loadNativeCallback: () -> Unit) {
        if (viewModel.isSubscribed) return

        if (nativeAutoRefreshJob?.isActive == true) return

        nativeAutoRefreshJob = lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (isActive) {
                    delay(TIME_INTERVAL_LOAD_NATIVE_AD)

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
        if (!canUseNativeAdHost()) {
            nativeAd.destroy()
            return
        }

        if (!isNoDelay) {
            lastTimeLoadNativeAd = System.currentTimeMillis()
        }
        Timber.tag(AdDebugTags.NATIVE).d("event=single_populate_native host=${this::class.java.simpleName} noDelay=$isNoDelay adapter=${nativeAd.responseInfo?.loadedAdapterResponseInfo?.adSourceName}")
        viewNativeAd.populate(nativeAd)
    }

    private fun canUseNativeAdHost(): Boolean {
        val hostActivity = activity ?: return false
        return isAdded &&
                view != null &&
                !hostActivity.isFinishing &&
                !hostActivity.isDestroyed &&
                viewLifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.CREATED)
    }

    fun showWarningLeaving(callback: (() -> Unit)?) {
        (activity as BaseActivity<*, *>).showWarningLeaving(callback)
    }

    fun showSaleOffInApp(applyExtra: ((Intent) -> Unit)? = null, callback: (() -> Unit)? = null) {
        (activity as? BaseActivity<*, *>)?.showSaleOffInApp(applyExtra, callback)
    }
}
