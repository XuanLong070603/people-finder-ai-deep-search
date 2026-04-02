package fxc.dev.core.domain.model.stamp

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize

@Parcelize
data class BuyNow(
    @SerializedName("title") val title: String,
    @SerializedName("url") val url: String
): Parcelable
