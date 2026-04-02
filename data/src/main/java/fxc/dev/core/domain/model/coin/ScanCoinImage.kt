package fxc.dev.core.domain.model.coin

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

@Serializable
@Parcelize
data class ScanCoinImage(
    @SerializedName("flag") val flag: String,
    @SerializedName("images") val images: List<String>
): Parcelable
