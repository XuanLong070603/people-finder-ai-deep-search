package fxc.dev.core.data.source.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import fxc.dev.core.domain.model.coin.CollectionCoin
import fxc.dev.core.domain.model.coin.Collection
import kotlinx.coroutines.flow.Flow

@Dao
interface CoinDao {
    @Query("Select * From CollectionCoin")
    fun get(): Flow<List<CollectionCoin>>

    @Query("Select * From CollectionCoin where id = :id")
    fun get(id: String): Flow<CollectionCoin>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(collectionCoin: CollectionCoin)

    @Delete
    suspend fun delete(collectionCoin: CollectionCoin)

    @Query("Select * From Collection")
    fun getAllCollections(): Flow<List<Collection>>

    @Query("SELECT * FROM Collection WHERE id = :collectionId LIMIT 1")
    suspend fun getCollectionById(collectionId: Long): Collection?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCollection(collection: Collection) : Long

    @Update
    suspend fun updateCollection(collection: Collection)

    @Delete
    suspend fun deleteCollection(collection: Collection)
}
