package fxc.dev.app.utils.helper

import android.content.Context
import androidx.annotation.Keep
import com.google.common.reflect.TypeToken
import com.google.gson.Gson
import fxc.dev.app.R
import fxc.dev.app.utils.AppKonfig

object IapPriceResolver {

    private val map = mapOf(
        R.string.billing_sub_week to "billing_sub_week",
        R.string.billing_sub_year to "billing_sub_year",
        R.string.billing_sub_sale_off to "billing_sub_sale_off",
        R.string.billing_sub_mini_scan_pack to "billing_sub_mini_scan_pack",
        R.string.billing_sub_week_free_trial to "billing_sub_week_free_trial",
        R.string.billing_sub_month_free_trial to "billing_sub_month_free_trial",
    )

    private val gson = Gson()

    private val cachedProfiles: Map<String, IapPriceProfile> by lazy {
        val type = object :
            TypeToken<Map<String, IapPriceProfile>>() {}.type

        runCatching {
            gson.fromJson<Map<String, IapPriceProfile>>(
                AppKonfig.iapPriceProfile,
                type
            )
        }.getOrNull()
            ?: runCatching {
                gson.fromJson<Map<String, IapPriceProfile>>(
                    DEFAULT_IAP_PRICE_PROFILE_JSON,
                    type
                )
            }.getOrNull()
            ?: emptyMap()
    }

    fun resolveUsd(context: Context, productId: String): Double? {
        val resName = map.entries
            .firstOrNull {
                context.getString(it.key) == productId
            }
            ?.value
            ?: return null

        return cachedProfiles[resName]?.usd
    }


    @Keep
    data class IapPriceProfile(
        val usd: Double
    )

    const val DEFAULT_IAP_PRICE_PROFILE_JSON = """
    {
      "billing_sub_week": { "usd": 9.99 },
      "billing_sub_year": { "usd": 48.99 },
      "billing_sub_sale_off": { "usd": 39.19 },
      "billing_sub_mini_scan_pack": { "usd": 0.99 },
      "billing_sub_week_free_trial": { "usd": 6.99 },
      "billing_sub_month_free_trial": { "usd": 19.99 }
    }
    """
}

