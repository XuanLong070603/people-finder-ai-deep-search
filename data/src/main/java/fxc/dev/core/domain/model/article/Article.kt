package fxc.dev.core.domain.model.article

import com.google.gson.annotations.SerializedName

data class Article(
    @SerializedName("_id")
    val id: String,

    @SerializedName("subtitle")
    val subtitle: String,

    @SerializedName("publishedAt")
    val publishedAt: String,

    @SerializedName("excerpt")
    val excerpt: String,

    @SerializedName("heroImage")
    val heroImage: String,

    @SerializedName("source")
    val source: String,

    @SerializedName("url")
    val url: String,

    @SerializedName("slug")
    val slug: String,

    @SerializedName("title")
    val title: String
)
