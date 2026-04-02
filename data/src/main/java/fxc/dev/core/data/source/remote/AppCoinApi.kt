package fxc.dev.core.data.source.remote

import fxc.dev.core.domain.model.article.ArticleDetail
import fxc.dev.core.domain.model.response.ArticleResponse
import fxc.dev.core.domain.model.response.CoinResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface AppCoinApi {
    @GET("coins-search")
    suspend fun searchCoins(
        @Query("title") title: String?,
        @Query("country") country: String?,
        @Query("page") page: Int?,
    ): CoinResponse

    @GET("articles")
    suspend fun getArticles(
        @Query("page") page: Int?,
        @Query("locale") locale: String?
    ): ArticleResponse

    @GET("articles/{id}")
    suspend fun getArticleDetail(
        @Path("id") id: String
    ): ArticleDetail
}
