package fxc.dev.core.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fxc.dev.core.utils.AESDecrypt
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ServiceModule {

    private const val AES_KEY = "JfnpYp5YaPNx9QQsKv5eLQjzgscV6nd4"
    private const val AES_IV = "enKnAZHRaeSGnxX3"

    @Provides
    @Singleton
    @Named("CoinAES")
    fun provideCoinAesDecrypt(): AESDecrypt {
        return AESDecrypt(AES_IV, AES_KEY)
    }

    @Provides
    @Singleton
    @Named("ScanAES")
    fun provideScanAesDecrypt(): AESDecrypt {
        return AESDecrypt(AES_IV, AES_KEY)
    }
}
