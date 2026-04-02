package fxc.dev.core.data.source.remote

import fxc.dev.core.domain.model.request.ChatEverythingRequest
import fxc.dev.core.domain.model.request.ScanCoinRequest
import fxc.dev.core.domain.model.response.ChatEverythingResponse
import fxc.dev.core.domain.model.response.DetailCoinResponse
import fxc.dev.core.domain.model.response.DetailEverythingResponse
import fxc.dev.core.domain.model.response.ResultResponse
import fxc.dev.core.domain.model.response.ScanCoinResponse
import fxc.dev.core.domain.model.response.ScanStampResponse
import fxc.dev.core.domain.model.response.DetailStampResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Query

interface AppScanApi {
    @Multipart
    @POST("coins-identifier/scan-analyze-images")
    suspend fun scanCoin(
        @Part images: List<MultipartBody.Part>,
        @Part("languageCode") languageCode: RequestBody,
        @Part("deviceID") deviceID: RequestBody,
        @Part("appID") appID: RequestBody,
        @Part("controllerKey") controllerKey: RequestBody
    ): ResultResponse<ScanCoinResponse>

    @POST("coins-identifier/detail")
    suspend fun scanCoinDetail(
        @Body request: ScanCoinRequest,
    ): ResultResponse<DetailCoinResponse>

    @Multipart
    @POST("stamp/detection")
    suspend fun scanStamp(
        @Part image: MultipartBody.Part,
        @Part("languageCode") languageCode: RequestBody,
        @Part("deviceID") deviceID: RequestBody,
        @Part("appID") appID: RequestBody,
        @Part("controllerKey") controllerKey: RequestBody
    ): ResultResponse<ScanStampResponse>

    @GET("stamp/detail")
    suspend fun scanStampDetail(
        @Query("stampId") stampId: String,
        @Query("languageCode") languageCode: String,
    ): ResultResponse<DetailStampResponse>

    @Multipart
    @POST("everything/analyze-images")
    suspend fun scanEverything(
        @Part image: MultipartBody.Part,
        @Part("languageCode") languageCode: RequestBody,
        @Part("deviceID") deviceID: RequestBody,
        @Part("appID") appID: RequestBody,
        @Part("controllerKey") controllerKey: RequestBody
    ): ResultResponse<DetailEverythingResponse>

    @POST("chat-gpt/image-assistant")
    suspend fun chatEverything(
        @Body request: ChatEverythingRequest,
    ): ResultResponse<ChatEverythingResponse>
}
