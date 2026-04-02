package fxc.dev.core.domain.model.coin

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

@Serializable
@Parcelize
data class MaterialComposition(
    @SerializedName("diameter") val diameter: String?,
    @SerializedName("standard_composition") val standardComposition: String,
    @SerializedName("weight") val weight: String
) : Parcelable

