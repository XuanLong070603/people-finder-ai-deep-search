package fxc.dev.core.domain.model.stamp

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize

@Parcelize
data class ScanStamp(
    @SerializedName("_id")
    val id: String,
    @SerializedName("title")
    val title: String,
    @SerializedName("country")
    val country: String?,
    @SerializedName("image")
    val image: String? = null,
    @SerializedName("themes")
    val themes: List<String>? = null,
    @SerializedName("issued_on")
    val issuedOn: String? = null,
    @SerializedName("colors")
    val colors: List<String>? = null,
    @SerializedName("origin_url")
    val originUrl: String? = null,
) : Parcelable
