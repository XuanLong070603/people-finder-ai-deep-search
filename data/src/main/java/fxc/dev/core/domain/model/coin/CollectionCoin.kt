package fxc.dev.core.domain.model.coin

import android.os.Parcelable
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
@Entity
@Parcelize
data class CollectionCoin(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val collectionId: Long = 0,
    val coin: ScanCoin,
    val detail: CoinDetail,
    var title: String = "",
    var year: String = "",
    var pricingReference: String = "",
    var gradingLevel: String = "",
    var description: String = "",
    var createdAt: Long = 0
) : Parcelable
