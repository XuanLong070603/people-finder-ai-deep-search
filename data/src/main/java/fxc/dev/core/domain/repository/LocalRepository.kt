package fxc.dev.core.domain.repository

import android.content.Context
import fxc.dev.core.domain.model.Collection
import fxc.dev.core.domain.model.CollectionCoin
import fxc.dev.core.domain.model.Countries
import kotlinx.coroutines.flow.Flow

interface LocalRepository {
    fun getAllCoins(): Flow<List<CollectionCoin>>
    fun insertCoin(collectionCoin: CollectionCoin): Flow<Unit>
    fun deleteCoin(coinObject: CollectionCoin): Flow<Unit>
    fun getCollections(): Flow<List<Collection>>
    fun getCollectionById(collectionId: Long): Flow<Collection?>
    fun insertCollection(collection: Collection): Flow<Unit>
    fun updateCollection(collection: Collection): Flow<Unit>
    fun deleteCollection(collection: Collection): Flow<Unit>
    fun getCountriesDataFromJson(context: Context): Flow<List<Countries>>
}
