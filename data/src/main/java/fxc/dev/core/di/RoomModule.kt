package fxc.dev.core.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import fxc.dev.core.data.source.local.AppDatabase
import fxc.dev.core.data.source.local.dao.CoinDao
import fxc.dev.core.data.source.local.dao.StampDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RoomModule {

    @Singleton
    @Provides
    fun provideDataBase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(context, AppDatabase::class.java, "AppDatabase")
            .fallbackToDestructiveMigration(false)
            .build()
    }

    @Provides
    @Singleton
    fun provideCoinDao(appDatabase: AppDatabase): CoinDao =
        appDatabase.coinDao()

    @Provides
    @Singleton
    fun provideStampDao(appDatabase: AppDatabase): StampDao =
        appDatabase.stampDao()
}
