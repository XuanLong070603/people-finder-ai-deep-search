package fxc.dev.core.domain.repository

import android.content.Context
import fxc.dev.core.domain.model.coin.CollectionCoin
import fxc.dev.core.domain.model.country.Countries
import fxc.dev.core.domain.model.coin.Collection
import fxc.dev.core.domain.model.stamp.Stamp
import kotlinx.coroutines.flow.Flow

interface LocalRepository {
    fun getAllCoins(): Flow<List<CollectionCoin>>
    fun insertCoin(collectionCoin: CollectionCoin): Flow<Unit>
    fun deleteCoin(coinObject: CollectionCoin): Flow<Unit>
    fun getCollections(): Flow<List<Collection>>
    fun getCollectionById(collectionId: Long): Flow<Collection?>
    fun insertCollection(collection: Collection): Flow<Long>
    fun updateCollection(collection: Collection): Flow<Unit>
    fun deleteCollection(collection: Collection): Flow<Unit>
    fun getAllStamps(): Flow<List<Stamp>>
    fun insertStamp(stamp: Stamp): Flow<Unit>
    fun deleteStamp(stamp: Stamp): Flow<Unit>
    fun checkStampExists(id: String): Flow<Boolean>
    fun getCountriesDataFromJson(context: Context): Flow<List<Countries>>
}
