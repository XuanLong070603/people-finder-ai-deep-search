package fxc.dev.core.domain.model.response

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import fxc.dev.core.domain.model.coin.CoinDetail
import kotlinx.parcelize.Parcelize

@Parcelize
data class DetailCoinResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: CoinDetail,
    @SerializedName("error") val error: String
) : Parcelable
