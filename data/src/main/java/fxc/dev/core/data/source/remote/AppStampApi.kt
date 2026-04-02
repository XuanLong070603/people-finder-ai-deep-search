package fxc.dev.core.data.source.remote

import fxc.dev.core.domain.model.response.StampResponse
import fxc.dev.core.domain.model.stamp.StampDetail
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface AppStampApi {
    @GET("stamps/{id}")
    suspend fun getStampById(@Path("id") id: String): StampDetail

    @GET("search")
    suspend fun searchStamps(
        @Query("title") title: String?,
        @Query("countries") country: String?,
        @Query("page") page: Int?
    ): StampResponse
}
