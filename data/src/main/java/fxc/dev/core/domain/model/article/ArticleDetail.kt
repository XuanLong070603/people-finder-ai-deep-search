package fxc.dev.core.domain.model.article

import com.google.gson.annotations.SerializedName

data class ArticleDetail(
    @SerializedName("_id")
    val id: String,

    @SerializedName("subtitle")
    val subtitle: String,

    @SerializedName("author")
    val author: List<Any>,

    @SerializedName("publishedAt")
    val publishedAt: String,

    @SerializedName("categories")
    val categories: List<Any>,

    @SerializedName("tags")
    val tags: List<Any>,

    @SerializedName("excerpt")
    val excerpt: String,

    @SerializedName("heroImage")
    val heroImage: String,

    @SerializedName("images")
    val images: List<String>,

    @SerializedName("contentHtml")
    val contentHtml: String,

    @SerializedName("contentText")
    val contentText: String,

    @SerializedName("readingTimeMinutes")
    val readingTimeMinutes: Int,

    @SerializedName("source")
    val source: String,

    @SerializedName("url")
    val url: String,

    @SerializedName("slug")
    val slug: String,

    @SerializedName("title")
    val title: String,

    @SerializedName("updatedAt")
    val updatedAt: String,

    @SerializedName("createdAt")
    val createdAt: String,

    @SerializedName("__v")
    val version: Int
)
