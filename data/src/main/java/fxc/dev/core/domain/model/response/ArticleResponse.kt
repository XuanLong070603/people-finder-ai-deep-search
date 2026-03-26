package fxc.dev.core.domain.model.response

import com.google.gson.annotations.SerializedName
import fxc.dev.core.domain.model.Article

data class ArticleResponse(
    @SerializedName("data")
    val data: List<Article>,

    @SerializedName("hasNextPage")
    val hasNextPage: Boolean,

    @SerializedName("totalPage")
    val totalPage: Int
)
