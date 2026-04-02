package fxc.dev.core.domain.model.coin

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

@Serializable
@Parcelize
data class CollectorValue(
    @SerializedName("circulated_value") val circulatedValue: String,
    @SerializedName("face_value") val faceValue: String,
    @SerializedName("un_circulated_value_or_proof_condition") val unCirculatedValueOrProofCondition: String
) : Parcelable
