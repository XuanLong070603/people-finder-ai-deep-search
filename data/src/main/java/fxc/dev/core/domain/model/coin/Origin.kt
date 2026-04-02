package fxc.dev.core.domain.model.coin

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

@Serializable
@Parcelize
data class Origin(
    @SerializedName("country") val country: String,
    @SerializedName("inscription") val inscription: String,
    @SerializedName("minted_by") val mintedBy: String,
    @SerializedName("obverse_design") val observeDesign: String
) : Parcelable
