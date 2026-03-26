package fxc.dev.core.data.repository

import fxc.dev.common.dispatcher.CoroutineDispatchers
import fxc.dev.common.extension.flow.flowFromSuspend
import fxc.dev.core.data.source.remote.AppCoinApi
import fxc.dev.core.data.source.remote.AppScanApi
import fxc.dev.core.domain.model.ArticleDetail
import fxc.dev.core.domain.model.request.ScanCoinRequest
import fxc.dev.core.domain.model.response.ArticleResponse
import fxc.dev.core.domain.model.response.CoinDetailResponse
import fxc.dev.core.domain.model.response.CoinResponse
import fxc.dev.core.domain.model.response.ResultResponse
import fxc.dev.core.domain.model.response.ScanCoinResponse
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
    private val appScanApi: AppScanApi,
) : RemoteRepository {

    override fun getArticles(page: Int?, locale: String?): Flow<ArticleResponse> =
        flow {
            emit(appCoinApi.getArticles(page, locale))
        }.flowOn(dispatcher.io)

    override fun getArticleDetail(id: String): Flow<ArticleDetail> =
        flow {
            emit(appCoinApi.getArticleDetail(id))
        }.flowOn(dispatcher.io)

    override fun scanCoin(
        observeFile: File, reserveFile: File, languageCode: RequestBody
    ): Flow<ResultResponse<ScanCoinResponse>> = flow {
        val mediaType = "image/jpeg".toMediaType()
        val images = listOf(
            MultipartBody.Part.createFormData(
                "images", observeFile.name, observeFile.asRequestBody(mediaType)
            ), MultipartBody.Part.createFormData(
                "images", reserveFile.name, reserveFile.asRequestBody(mediaType)
            )
        )
        emit(appScanApi.scanCoin(images, languageCode))
    }.flowOn(dispatcher.io)

    override fun scanCoinDetail(request: ScanCoinRequest): Flow<ResultResponse<CoinDetailResponse>> =
        flow {
            emit(appScanApi.scanCoinDetail(request))
        }.flowOn(dispatcher.io)

    override fun searchCoins(
        title: String?, country: String?, page: Int?
    ): Flow<CoinResponse> = flowFromSuspend {
        appCoinApi.searchCoins(title, country, page)
    }.flowOn(dispatcher.io)
}
