package fxc.dev.core.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fxc.dev.core.utils.AESDecrypt
import fxc.dev.core.utils.interceptor.DecryptInterceptor
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object InterceptorModule {
    @Provides
    @Singleton
    @Named("CoinDecryptInterceptor")
    fun provideCommonDecryptInterceptor(
        @Named("CoinAES") aesDecrypt: AESDecrypt
    ): DecryptInterceptor = DecryptInterceptor(aesDecrypt)

    @Provides
    @Singleton
    @Named("StampDecryptInterceptor")
    fun provideStampDecryptInterceptor(
        @Named("StampAES") aesDecrypt: AESDecrypt
    ): DecryptInterceptor = DecryptInterceptor(aesDecrypt)

    @Provides
    @Singleton
    @Named("ScanDecryptInterceptor")
    fun provideScanDecryptInterceptor(
        @Named("ScanAES") aesDecrypt: AESDecrypt
    ): DecryptInterceptor = DecryptInterceptor(aesDecrypt)
}
