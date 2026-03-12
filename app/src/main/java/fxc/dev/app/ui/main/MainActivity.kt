package fxc.dev.app.ui.main

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.google.android.gms.ads.nativead.NativeAd
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivityMainBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.subscription.SubscriptionActivity
import fxc.dev.common.Fox
import fxc.dev.fox_ads.ads

class MainActivity : BaseActivity<ActivityMainBinding, MainVM>() {
    override val viewModel: MainVM by viewModels()

    private var nativeAdLanguage: NativeAd? = null
    private var nativeAdIntro: NativeAd? = null
    private var isLoadingNativeAd = false

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            Toast.makeText(
                this,
                "Notification permission is granted = $isGranted",
                Toast.LENGTH_SHORT
            ).show()
        }

    override fun setupViewBinding(inflater: LayoutInflater) = ActivityMainBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        askNotificationPermission()
        addEventListeners()

        Fox.ads.singleNativeAdUtils.loadAd(
            activity = this,
            adId = resources.getString(R.string.ads_native_language_id),
            onLoadFailed = {
                Toast.makeText(this, "Native ad language was load failed!", Toast.LENGTH_SHORT)
                    .show()
            },
            onAdLoaded = {
                Toast.makeText(this, "Native ad language was loaded!", Toast.LENGTH_SHORT).show()
                nativeAdLanguage = it
                binding.viewNativeAd.populate(it)
            }
        )
    }

    private fun askNotificationPermission() {
        // This is only necessary for API level >= 33 (TIRAMISU)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                // FCM SDK (and your app) can post notifications.
            } else if (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                // TODO: display an educational UI explaining to the user the features that will be enabled
                //       by them granting the POST_NOTIFICATION permission. This UI should provide the user
                //       "OK" and "No thanks" buttons. If the user selects "OK," directly request the permission.
                //       If the user selects "No thanks," allow the user to continue without notifications.
            } else {
                // Directly ask for the permission
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun addEventListeners() {
        binding.btnShowInterstitialAd.safeClickListener {
            Fox.ads.interstitialAdUtils.showAd(
                activity = this,
                onAdsClosed = { error ->
                    Toast.makeText(this, error, Toast.LENGTH_LONG).show()
                },
                onAdsShowed = {
                    Toast.makeText(this, "Interstitial ad was showed!", Toast.LENGTH_SHORT).show()
                }
            )
        }

        binding.btnShowRewardedAd.safeClickListener {
            Fox.ads.rewardedAdUtils.showRewardedAd(
                activity = this,
                onAdShowed = {
                    Toast.makeText(this, "Rewarded ad was showed!", Toast.LENGTH_SHORT).show()
                },
                onAdDismissed = {
                    Toast.makeText(this, "Rewarded ad was dismissed!", Toast.LENGTH_SHORT).show()
                },
                onLoadFailed = {
                    Toast.makeText(this, "Rewarded ad was load failed!", Toast.LENGTH_SHORT).show()
                },
                onRewarded = {
                    Toast.makeText(this, "Rewarded ad was rewarded!", Toast.LENGTH_SHORT).show()
                }
            )
        }

        binding.btnLoadNativeAd.safeClickListener {
            if (isLoadingNativeAd) return@safeClickListener
            isLoadingNativeAd = true
            Fox.ads.singleNativeAdUtils.loadAd(
                activity = this,
                adId = resources.getString(R.string.ads_native_intro_id),
                onLoadFailed = {
                    Toast.makeText(this, "Native ad intro was load failed!", Toast.LENGTH_SHORT)
                        .show()
                    isLoadingNativeAd = false
                },
                onAdLoaded = {
                    Toast.makeText(this, "Native ad intro was loaded!", Toast.LENGTH_SHORT).show()
                    nativeAdIntro = it
                    binding.viewNativeAd.populate(it)
                    isLoadingNativeAd = false
                }
            )
        }

        binding.btnShowSubscription.safeClickListener {
            startActivity(Intent(this, SubscriptionActivity::class.java))
        }
    }

    override fun onDestroy() {
        nativeAdLanguage?.destroy()
        nativeAdIntro?.destroy()
        super.onDestroy()
    }
}
