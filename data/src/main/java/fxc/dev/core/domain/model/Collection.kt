package fxc.dev.core.domain.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.collections.fold
import kotlin.collections.map
import kotlin.text.format
import kotlin.text.lowercase
import kotlin.text.replace
import kotlin.text.split
import kotlin.text.toDoubleOrNull
import kotlin.text.trim
import kotlin.to

@Entity(tableName = "Collection")
data class Collection(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val coins: List<CollectionCoin>,
    var createdAt: Long = 0L,
) {
    fun getTotalPrice(): String {
        val (totalMin, totalMax) = coins.fold(0.0 to 0.0) { acc, coin ->

            val range = coin.pricingReference?.trim() ?: return@fold acc
            if (range.lowercase() == "n/a") return@fold acc

            val parts = range.replace("$", "").split("-").map { it.trim() }
            if (parts.size != 2) return@fold acc

            val min = parts[0].toDoubleOrNull() ?: return@fold acc
            val max = parts[1].toDoubleOrNull() ?: return@fold acc

            (acc.first + min) to (acc.second + max)
        }

        return "$" + "%.1f".format(totalMin) + "-$" + "%.1f".format(totalMax)
    }
}
