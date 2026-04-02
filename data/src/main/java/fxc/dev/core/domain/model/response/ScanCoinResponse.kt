package fxc.dev.core.domain.model.response

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import fxc.dev.core.domain.model.coin.ScanCoin
import kotlinx.parcelize.Parcelize

@Parcelize
data class ScanCoinResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: List<ScanCoin>,
    @SerializedName("error") val error: String? = null
) : Parcelable
