package fxc.dev.core.domain.repository

import fxc.dev.core.domain.model.article.ArticleDetail
import fxc.dev.core.domain.model.request.ChatEverythingRequest
import fxc.dev.core.domain.model.request.LogDeviceRequest
import fxc.dev.core.domain.model.request.ScanCoinRequest
import fxc.dev.core.domain.model.request.UpdateDeviceAppRequest
import fxc.dev.core.domain.model.response.ArticleResponse
import fxc.dev.core.domain.model.response.ChatEverythingResponse
import fxc.dev.core.domain.model.response.CoinResponse
import fxc.dev.core.domain.model.response.DetailCoinResponse
import fxc.dev.core.domain.model.response.DetailEverythingResponse
import fxc.dev.core.domain.model.response.DetailStampResponse
import fxc.dev.core.domain.model.response.LogDeviceResponse
import fxc.dev.core.domain.model.response.LogDeviceUsageResponse
import fxc.dev.core.domain.model.response.ResultResponse
import fxc.dev.core.domain.model.response.ScanCoinResponse
import fxc.dev.core.domain.model.response.ScanStampResponse
import fxc.dev.core.domain.model.response.StampResponse
import fxc.dev.core.domain.model.response.UpdateDeviceAppResponse
import kotlinx.coroutines.flow.Flow
import okhttp3.RequestBody
import java.io.File

interface RemoteRepository {
    fun scanCoin(
        observeFile: File,
        reserveFile: File,
        languageCode: RequestBody,
        deviceID: RequestBody,
        appID: RequestBody,
        controllerKey: RequestBody
    ): Flow<ResultResponse<ScanCoinResponse>>

    fun scanCoinDetail(request: ScanCoinRequest): Flow<ResultResponse<DetailCoinResponse>>

    fun searchCoins(title: String?, country: String?, page: Int?): Flow<CoinResponse>

    fun scanStamp(
        image: File, country: RequestBody, deviceID: RequestBody,
        appID: RequestBody,
        controllerKey: RequestBody
    ): Flow<ResultResponse<ScanStampResponse>>

    fun scanStampDetail(
        stampId: String,
        languageCode: String
    ): Flow<ResultResponse<DetailStampResponse>>

    fun searchStamps(title: String?, country: String?, page: Int?): Flow<StampResponse>

    fun scanEverything(
        image: File, country: RequestBody, deviceID: RequestBody,
        appID: RequestBody,
        controllerKey: RequestBody
    ): Flow<ResultResponse<DetailEverythingResponse>>

    fun chatEverything(request: ChatEverythingRequest): Flow<ResultResponse<ChatEverythingResponse>>

    fun getArticles(page: Int?, locale: String?): Flow<ArticleResponse>

    fun getArticleDetail(id: String): Flow<ArticleDetail>

    fun logDeviceIds(request: LogDeviceRequest): Flow<LogDeviceResponse>

    fun getDeviceIdsUsage(deviceID: String, appID: String): Flow<LogDeviceUsageResponse>

    fun updateDeviceApp(
        deviceId: String,
        request: UpdateDeviceAppRequest
    ): Flow<UpdateDeviceAppResponse>
}
