package fxc.dev.core.domain.model.stamp

import android.content.Context
import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import fxc.dev.data.R
import kotlinx.parcelize.Parcelize

@Parcelize
data class StampDetail(
    @SerializedName("_id") val id: String,
    @SerializedName("title") val title: String,
    @SerializedName("country") val country: String,
    @SerializedName("image") val image: String,
    @SerializedName("series") val series: String,
    @SerializedName("catalog_codes") val catalogCodes: String,
    @SerializedName("themes") val themes: List<String>,
    @SerializedName("issued_on") val issuedOn: String,
    @SerializedName("year") val year: String?,
    @SerializedName("expiry_date") val expiryDate: String,
    @SerializedName("size") val size: String?,
    @SerializedName("colors") val colors: List<String>,
    @SerializedName("watermark") val watermark: String,
    @SerializedName("designers") val designers: List<String>,
    @SerializedName("printers") val printers: List<String>,
    @SerializedName("emission") val emission: String,
    @SerializedName("perforation") val perforation: String,
    @SerializedName("printing") val printing: String,
    @SerializedName("paper") val paper: String,
    @SerializedName("face_value") val faceValue: String,
    @SerializedName("print_run") val printRun: String,
    @SerializedName("score") val score: String,
    @SerializedName("descriptions") val descriptions: String,
    @SerializedName("origin_url") val originUrl: String,
    @SerializedName("buy_now") val buyNow: BuyNow
) : Parcelable {

    fun featureData(context: Context): List<Features> {
        return listOf(
            Features(context.getString(R.string.series), series),
            Features(context.getString(R.string.catalog_codes), catalogCodes),
            Features(context.getString(R.string.themes), themes.joinToString(", ").takeIf { it.isNotBlank() }),
            Features(context.getString(R.string.expiry_date), expiryDate),
            Features(context.getString(R.string.designers), designers.joinToString(", ").takeIf { it.isNotBlank() }),
            Features(context.getString(R.string.printers), printers.joinToString(", ").takeIf { it.isNotBlank() }),
            Features(context.getString(R.string.emission), emission),
            Features(context.getString(R.string.perforation), perforation),
            Features(context.getString(R.string.printing), printing),
            Features(context.getString(R.string.paper), paper),
            Features(context.getString(R.string.face_value), faceValue),
            Features(context.getString(R.string.colors), colors.joinToString(", ").takeIf { it.isNotBlank() }),
            Features(context.getString(R.string.watermark), watermark),
            Features(context.getString(R.string.print_run), printRun),
            Features(context.getString(R.string.score), score),
            Features(context.getString(R.string.descriptions), descriptions)
        ).filter { it.value != null && it.value.isNotBlank() }
    }
}


