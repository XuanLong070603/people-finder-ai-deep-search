package fxc.dev.core.data.repository

import fxc.dev.common.dispatcher.CoroutineDispatchers
import fxc.dev.common.extension.flow.flowFromSuspend
import fxc.dev.core.data.source.remote.AppCoinApi
import fxc.dev.core.data.source.remote.AppDeviceApi
import fxc.dev.core.data.source.remote.AppScanApi
import fxc.dev.core.data.source.remote.AppStampApi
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
import fxc.dev.core.domain.repository.RemoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import javax.inject.Inject

class RemoteRepositoryImpl @Inject constructor(
    private val dispatcher: CoroutineDispatchers,
    private val appCoinApi: AppCoinApi,
    private val appStampApi: AppStampApi,
    private val appScanApi: AppScanApi,
    private val appDeviceApi: AppDeviceApi
) : RemoteRepository {

    override fun getArticles(page: Int?, locale: String?): Flow<ArticleResponse> =
        flow {
            emit(appCoinApi.getArticles(page, locale))
        }.flowOn(dispatcher.io)

    override fun getArticleDetail(id: String): Flow<ArticleDetail> =
        flow {
            emit(appCoinApi.getArticleDetail(id))
        }.flowOn(dispatcher.io)

    override fun logDeviceIds(request: LogDeviceRequest): Flow<LogDeviceResponse> =
        flow {
            emit(appDeviceApi.logDeviceIds(request))
        }.flowOn(dispatcher.io)

    override fun getDeviceIdsUsage(
        deviceID: String,
        appID: String
    ): Flow<LogDeviceUsageResponse> =
        flow {
            emit(appDeviceApi.getDeviceIdsUsage(deviceID, appID))
        }.flowOn(dispatcher.io)

    override fun updateDeviceApp(
        deviceId: String,
        request: UpdateDeviceAppRequest
    ): Flow<UpdateDeviceAppResponse> = flow {
        emit(appDeviceApi.updateDeviceApp(deviceId, request))
    }.flowOn(dispatcher.io)

    override fun scanCoin(
        observeFile: File, reserveFile: File, languageCode: RequestBody, deviceID: RequestBody,
        appID: RequestBody,
        controllerKey: RequestBody
    ): Flow<ResultResponse<ScanCoinResponse>> = flow {
        val mediaType = "image/jpeg".toMediaType()
        val images = listOf(
            MultipartBody.Part.createFormData(
                "images", observeFile.name, observeFile.asRequestBody(mediaType)
            ), MultipartBody.Part.createFormData(
                "images", reserveFile.name, reserveFile.asRequestBody(mediaType)
            )
        )
        emit(appScanApi.scanCoin(images, languageCode, deviceID, appID, controllerKey))
    }.flowOn(dispatcher.io)

    override fun scanCoinDetail(request: ScanCoinRequest): Flow<ResultResponse<DetailCoinResponse>> =
        flow {
            emit(appScanApi.scanCoinDetail(request))
        }.flowOn(dispatcher.io)

    override fun searchCoins(
        title: String?, country: String?, page: Int?
    ): Flow<CoinResponse> = flowFromSuspend {
        appCoinApi.searchCoins(title, country, page)
    }.flowOn(dispatcher.io)

    override fun scanStamp(
        image: File,
        country: RequestBody,
        deviceID: RequestBody,
        appID: RequestBody,
        controllerKey: RequestBody
    ): Flow<ResultResponse<ScanStampResponse>> =
        flow {
            val mediaType = "image/jpeg".toMediaType()
            val part = MultipartBody.Part.createFormData(
                "image",
                image.name,
                image.asRequestBody(mediaType)
            )
            emit(appScanApi.scanStamp(part, country, deviceID, appID, controllerKey))
        }.flowOn(dispatcher.io)

    override fun scanStampDetail(
        stampId: String,
        languageCode: String
    ): Flow<ResultResponse<DetailStampResponse>> =
        flow {
            emit(
                appScanApi.scanStampDetail(
                    stampId = stampId,
                    languageCode = languageCode
                )
            )
        }.flowOn(dispatcher.io)

    override fun searchStamps(
        title: String?,
        country: String?,
        page: Int?
    ): Flow<StampResponse> =
        flowFromSuspend {
            appStampApi.searchStamps(title, country, page)
        }.flowOn(dispatcher.io)

    override fun scanEverything(
        image: File,
        country: RequestBody,
        deviceID: RequestBody,
        appID: RequestBody,
        controllerKey: RequestBody
    ): Flow<ResultResponse<DetailEverythingResponse>> = flow {
        val mediaType = "image/jpeg".toMediaType()
        val imagePart = MultipartBody.Part.createFormData(
            "image",
            image.name,
            image.asRequestBody(mediaType)
        )
        emit(appScanApi.scanEverything(imagePart, country, deviceID, appID, controllerKey))
    }.flowOn(dispatcher.io)

    override fun chatEverything(request: ChatEverythingRequest): Flow<ResultResponse<ChatEverythingResponse>> =
        flow {
            emit(appScanApi.chatEverything(request))
        }.flowOn(dispatcher.io)
}
