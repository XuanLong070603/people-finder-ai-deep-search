package fxc.dev.app.utils.helper

import android.content.Context
import androidx.annotation.Keep
import com.google.common.reflect.TypeToken
import com.google.gson.Gson
import fxc.dev.app.R
import fxc.dev.app.utils.AppKonfig
import kotlin.collections.firstOrNull
import kotlin.to

object IapPriceResolver {

    private val map = mapOf(
        R.string.billing_sub_week to "billing_sub_week",
        R.string.billing_sub_year to "billing_sub_year",
        R.string.billing_sub_sale_off to "billing_sub_sale_off",
        R.string.billing_sub_mini_scan_pack to "billing_sub_mini_scan_pack",
    )

    private val gson = Gson()

    private val cachedProfiles: Map<String, IapPriceProfile> by lazy {
        try {
            val type = object :
                TypeToken<Map<String, IapPriceProfile>>() {}.type

            gson.fromJson<Map<String, IapPriceProfile>>(
                AppKonfig.iapPriceProfile,
                type
            ) ?: emptyMap()

        } catch (_: Exception) {
            emptyMap()
        }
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
      "billing_sub_sale_off": { "usd": 39,19 },
      "billing_sub_mini_scan_pack": { "usd": 0.99 }
    }
    """
}

