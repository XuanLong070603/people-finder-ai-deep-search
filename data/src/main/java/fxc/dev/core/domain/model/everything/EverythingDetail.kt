package fxc.dev.core.domain.model.everything

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize
import kotlin.text.isNullOrBlank

@Parcelize
data class EverythingDetail(
    @SerializedName("title") val title: String?,
    @SerializedName("introduction") val introduction: String?,
    @SerializedName("categories") val categories: List<String>?,
    @SerializedName("suggested_questions") val suggestedQuestions: List<String>,
    @SerializedName("imageUrl") val imageUrl: String,
) : Parcelable{

    fun isEmptyData(): Boolean {
        return title.isNullOrBlank() ||
                introduction.isNullOrBlank()
    }

}
