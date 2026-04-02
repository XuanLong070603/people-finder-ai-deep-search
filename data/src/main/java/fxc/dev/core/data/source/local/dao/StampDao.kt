package fxc.dev.core.data.source.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import fxc.dev.core.domain.model.stamp.Stamp
import kotlinx.coroutines.flow.Flow

@Dao
interface StampDao {
    @Query("Select * From Stamp")
    fun get(): Flow<List<Stamp>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(stampObject: Stamp)

    @Delete
    suspend fun delete(stampObject: Stamp)

    @Query("Select * From Stamp where id = :id")
    fun get(id: String): Flow<Stamp?>
}
