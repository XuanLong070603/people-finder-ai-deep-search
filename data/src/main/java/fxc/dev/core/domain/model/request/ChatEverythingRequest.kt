package fxc.dev.core.domain.model.request

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize

@Parcelize
data class ChatEverythingRequest(
    val text: String,
    @SerializedName("image_url")
    val imageUrl: String,
    val languageCode: String,
    val deviceID: String,
    val appID: String,
    val controllerKey: String
): Parcelable
