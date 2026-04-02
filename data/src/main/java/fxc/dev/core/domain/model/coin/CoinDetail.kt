package fxc.dev.core.domain.model.coin

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

@Serializable
@Parcelize
data class CoinDetail(
    @SerializedName("coin_name")
    val coinName: String,

    @SerializedName("collector_value")
    val collectorValue: CollectorValue,

    @SerializedName("material_and_composition")
    val materialAndComposition: MaterialComposition,

    @SerializedName("origin")
    val origin: Origin,

    @SerializedName("pricingExplanation")
    val pricingExplanation: String? = null,

    @SerializedName("year")
    val year: String? = null,

    @SerializedName("images")
    val images: List<String> = emptyList(),

    @SerializedName("pricing")
    val prices: List<Pricing> = listOf(),

    @SerializedName("isPricing")
    val isPricing: Boolean = false,

    @SerializedName("isDetect")
    val isDetect: Boolean = false,

    @SerializedName("gradingLevel")
    val gradingLevel: String? = null,

    @SerializedName("pricingReference")
    val pricingReference: String? = null

) : Parcelable
