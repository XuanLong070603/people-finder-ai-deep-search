package fxc.dev.core.domain.model.stamp

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize

@Parcelize
data class Features(
    @SerializedName("title") val title: String? = null,
    @SerializedName("value") val value: String? = null,
) : Parcelable
