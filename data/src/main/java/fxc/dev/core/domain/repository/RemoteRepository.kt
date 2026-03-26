package fxc.dev.core.domain.repository

import fxc.dev.core.domain.model.ArticleDetail
import fxc.dev.core.domain.model.request.ScanCoinRequest
import fxc.dev.core.domain.model.response.ArticleResponse
import fxc.dev.core.domain.model.response.CoinDetailResponse
import fxc.dev.core.domain.model.response.CoinResponse
import fxc.dev.core.domain.model.response.ResultResponse
import fxc.dev.core.domain.model.response.ScanCoinResponse
import kotlinx.coroutines.flow.Flow
import okhttp3.RequestBody
import java.io.File

interface RemoteRepository {
    fun scanCoin(
        observeFile: File,
        reserveFile: File,
        languageCode: RequestBody
    ): Flow<ResultResponse<ScanCoinResponse>>

    fun scanCoinDetail(request: ScanCoinRequest): Flow<ResultResponse<CoinDetailResponse>>

    fun searchCoins(title: String?, country: String?, page: Int?): Flow<CoinResponse>

    fun getArticles(page: Int?, locale: String?) : Flow<ArticleResponse>

    fun getArticleDetail(id: String): Flow<ArticleDetail>
}
