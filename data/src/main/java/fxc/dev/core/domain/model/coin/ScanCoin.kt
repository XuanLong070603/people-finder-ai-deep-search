package fxc.dev.core.domain.model.coin

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

@Serializable
@Parcelize
data class ScanCoin(
    @SerializedName("id") val id: String,
    @SerializedName("title") val title: String,
    @SerializedName("subtitle") val subtitle: String,
    @SerializedName("image") val image: ScanCoinImage,
    @SerializedName("flag") val flag: String,
    @SerializedName("diameter") val diameter: String?,
    @SerializedName("countryRegion") val countryRegion: String,
    @SerializedName("pricingReference") val pricingReference: String
) : Parcelable
