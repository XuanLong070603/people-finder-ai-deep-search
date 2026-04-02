package fxc.dev.core.data.source.local.converter

import androidx.room.TypeConverter
import fxc.dev.core.domain.model.coin.CoinDetail
import fxc.dev.core.domain.model.coin.Coin
import fxc.dev.core.domain.model.coin.CollectionCoin
import fxc.dev.core.domain.model.coin.ScanCoin
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class Converters {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @TypeConverter
    fun fromStringList(value: String): List<String> {
        return try {
            json.decodeFromString(value)
        } catch (_: Exception) {
            emptyList()
        }
    }

    @TypeConverter
    fun toStringList(list: List<String>): String {
        return json.encodeToString(list)
    }

    @TypeConverter
    fun fromCoin(coin: Coin): String {
        return json.encodeToString(coin)
    }

    @TypeConverter
    fun toCoin(value: String): Coin {
        return json.decodeFromString(value)
    }

    @TypeConverter
    fun fromCoinDetail(detail: CoinDetail): String {
        return json.encodeToString(detail)
    }

    @TypeConverter
    fun toCoinDetail(value: String): CoinDetail {
        return json.decodeFromString(value)
    }

    @TypeConverter
    fun fromScanCoin(value: ScanCoin?): String? {
        return json.encodeToString(value)
    }

    @TypeConverter
    fun toScanCoin(value: String): ScanCoin? {
        return json.decodeFromString(value)
    }

    @TypeConverter
    fun fromCollectionCoinList(value: String): List<CollectionCoin> {
        return try {
            json.decodeFromString(value)
        } catch (_: Exception) {
            emptyList()
        }
    }

    @TypeConverter
    fun toCollectionCoinList(list: List<CollectionCoin>): String {
        return json.encodeToString(list)
    }
}
