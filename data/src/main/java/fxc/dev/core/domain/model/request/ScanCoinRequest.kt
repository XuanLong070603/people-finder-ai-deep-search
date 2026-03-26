package fxc.dev.core.domain.model.request

import com.google.gson.annotations.SerializedName

data class ScanCoinRequest(
    @SerializedName("coinId")
    val id: String,
    val languageCode: String
)
