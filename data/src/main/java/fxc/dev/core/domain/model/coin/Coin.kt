package fxc.dev.core.domain.model.coin

import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName

data class Coin(
    @PrimaryKey
    @SerializedName("_id")
    var id: String,
    @SerializedName("country_region")
    var countryRegion: String?,
    @SerializedName("originURL")
    var originURL: String?,
    @SerializedName("title")
    var title: String?,
    @SerializedName("flag")
    var flag: String?,
    @SerializedName("images")
    var images: List<String> = listOf(),
    @SerializedName("pricingReference")
    var pricingReference: String?,
    @SerializedName("gradingLevel")
    var gradingLevel: String?,
    @SerializedName("pricingExplanation")
    var pricingExplanation: String?
)
