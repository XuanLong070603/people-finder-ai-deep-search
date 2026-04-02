package fxc.dev.core.domain.model.response

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import fxc.dev.core.domain.model.stamp.StampDetail
import kotlinx.parcelize.Parcelize

@Parcelize
data class DetailStampResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: StampDetail,
) : Parcelable
