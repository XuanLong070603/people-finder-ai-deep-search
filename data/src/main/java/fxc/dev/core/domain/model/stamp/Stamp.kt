package fxc.dev.core.domain.model.stamp

import android.os.Parcelable
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize

@Parcelize
@Entity(tableName = "Stamp")
data class Stamp(
    @PrimaryKey
    @SerializedName("_id")
    val id: String,
    @SerializedName("title")
    val title: String,
    @SerializedName("country")
    val country: String,
    @SerializedName("image")
    var image: String,
    @SerializedName("series")
    val series: String,
    @SerializedName("themes")
    val themes: List<String>,
    @SerializedName("issued_on")
    val issuedOn: String,
    @SerializedName("colors")
    val colors: List<String>,
    @SerializedName("origin_url")
    val originUrl: String,
    var createdAt: Long = 0L
) : Parcelable
