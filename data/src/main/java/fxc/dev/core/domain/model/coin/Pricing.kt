package fxc.dev.core.domain.model.coin

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

@Serializable
@Parcelize
data class Pricing(
    @SerializedName("platform")
    val platform: String? = "",
    @SerializedName("image")
    val image: String? = "",
    @SerializedName("title")
    val title: String? = "",
    @SerializedName("price")
    val price: String? = "",
) : Parcelable
