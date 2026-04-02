package fxc.dev.core.data.source.local

import androidx.room.*
import fxc.dev.core.data.source.local.converter.Converters
import fxc.dev.core.data.source.local.dao.CoinDao
import fxc.dev.core.data.source.local.dao.StampDao
import fxc.dev.core.domain.model.coin.CollectionCoin
import fxc.dev.core.domain.model.coin.Collection
import fxc.dev.core.domain.model.stamp.Stamp

@Database(
    entities = [
        CollectionCoin::class,
        Stamp::class,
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
    abstract fun stampDao(): StampDao
}
