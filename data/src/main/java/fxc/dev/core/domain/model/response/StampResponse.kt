package fxc.dev.core.domain.model.response

import com.google.gson.annotations.SerializedName
import fxc.dev.core.domain.model.stamp.Stamp

data class StampResponse(
    @SerializedName("data") val data: List<Stamp>,
    @SerializedName("hasNextPage") val hasNextPage: Boolean,
    @SerializedName("totalPage") val totalPage: Int
)
