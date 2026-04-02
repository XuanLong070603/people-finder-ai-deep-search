package fxc.dev.core.domain.model.country

import com.google.gson.annotations.SerializedName

data class Countries(
    @SerializedName("countryId") val countryId: String,
    @SerializedName("country") val country: String,
    @SerializedName("image") val image: String,
)
