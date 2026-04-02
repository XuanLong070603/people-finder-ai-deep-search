package fxc.dev.core.domain.model.response

import com.google.gson.annotations.SerializedName
import fxc.dev.core.domain.model.coin.Coin

data class CoinResponse(
    @SerializedName("data") var data: List<Coin> = listOf(),
    @SerializedName("hasNextPage") var hasNextPage: Boolean,
    @SerializedName("totalPage") var totalPage: Int,
)
