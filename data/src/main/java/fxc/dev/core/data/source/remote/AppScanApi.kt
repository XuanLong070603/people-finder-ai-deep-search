package fxc.dev.core.data.source.remote

import fxc.dev.core.domain.model.request.ScanCoinRequest
import fxc.dev.core.domain.model.response.CoinDetailResponse
import fxc.dev.core.domain.model.response.ResultResponse
import fxc.dev.core.domain.model.response.ScanCoinResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

interface AppScanApi {
    @Multipart
    @POST("coins-identifier/scan-analyze-images")
    suspend fun scanCoin(
        @Part images: List<MultipartBody.Part>,
        @Part("languageCode") languageCode: RequestBody
    ): ResultResponse<ScanCoinResponse>

    @POST("coins-identifier/detail")
    suspend fun scanCoinDetail(
        @Body request: ScanCoinRequest,
    ): ResultResponse<CoinDetailResponse>
}
