package fxc.dev.core.data.source.remote

import fxc.dev.core.domain.model.request.LogDeviceRequest
import fxc.dev.core.domain.model.request.UpdateDeviceAppRequest
import fxc.dev.core.domain.model.response.LogDeviceResponse
import fxc.dev.core.domain.model.response.LogDeviceUsageResponse
import fxc.dev.core.domain.model.response.UpdateDeviceAppResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface AppDeviceApi {
    @POST("logs/device-ids")
    suspend fun logDeviceIds(
        @Body request: LogDeviceRequest
    ): LogDeviceResponse

    @GET("logs/device-ids/usage")
    suspend fun getDeviceIdsUsage(
        @Query("deviceID") deviceID: String,
        @Query("appID") appID: String
    ): LogDeviceUsageResponse

    @PATCH("logs/device-ids/update/{deviceId}")
    suspend fun updateDeviceApp(
        @Path("deviceId") deviceId: String,
        @Body request: UpdateDeviceAppRequest
    ): UpdateDeviceAppResponse
}
