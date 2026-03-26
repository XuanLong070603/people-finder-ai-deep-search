package fxc.dev.core.data.source.local

import androidx.room.*
import fxc.dev.core.data.source.local.converter.Converters
import fxc.dev.core.data.source.local.dao.CoinDao
import fxc.dev.core.domain.model.Collection
import fxc.dev.core.domain.model.CollectionCoin

@Database(
    entities = [
        CollectionCoin::class,
        Collection::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(
    Converters::class
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun coinDao(): CoinDao
}
