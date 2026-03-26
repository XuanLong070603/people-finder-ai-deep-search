package fxc.dev.core.domain.model.response

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize

@Parcelize
data class ResultResponse<T : Parcelable>(
    @SerializedName("result") val result: T
) : Parcelable
