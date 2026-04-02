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

    private const val AES_KEY_STAMP = "jyJLEzhhfpN4bK84c79cHWWTbINUQmvH"
    private const val AES_IV_STAMP = "HKDwB8m248kM3r4W"

    @Provides
    @Singleton
    @Named("CoinAES")
    fun provideCoinAesDecrypt(): AESDecrypt {
        return AESDecrypt(AES_IV, AES_KEY)
    }

    @Provides
    @Singleton
    @Named("StampAES")
    fun provideStampAesDecrypt(): AESDecrypt {
        return AESDecrypt(AES_IV_STAMP, AES_KEY_STAMP)
    }

    @Provides
    @Singleton
    @Named("ScanAES")
    fun provideScanAesDecrypt(): AESDecrypt {
        return AESDecrypt(AES_IV, AES_KEY)
    }
}
