package fxc.dev.core.di

import android.content.Context
import com.google.gson.GsonBuilder
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import fxc.dev.core.NetworkConstant
import fxc.dev.core.data.source.remote.AppCoinApi
import fxc.dev.core.data.source.remote.AppDeviceApi
import fxc.dev.core.data.source.remote.AppScanApi
import fxc.dev.core.data.source.remote.AppStampApi
import fxc.dev.core.utils.interceptor.DecryptInterceptor
import fxc.dev.core.utils.interceptor.NetworkInterceptor
import fxc.dev.data.BuildConfig
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import okhttp3.Cache
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Converter
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RetrofitModule {

    @Singleton
    @Provides
    fun gsonBuilder(): GsonBuilder {
        return GsonBuilder()
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Provides
    @Singleton
    fun providesConverterFactory(): Converter.Factory {
        val json = Json { ignoreUnknownKeys = true }
        val contentType = "application/json".toMediaType()
        return json.asConverterFactory(contentType)
    }

    @Singleton
    @Provides
    fun provideOkHttpClient(
        @ApplicationContext context: Context,
        networkInterceptor: NetworkInterceptor,
        decryptInterceptor: DecryptInterceptor
    ): OkHttpClient {
        val myCache = Cache(context.cacheDir, NetworkConstant.CACHE_SIZE)

        val httpLoggingInterceptor = HttpLoggingInterceptor().apply {
            level =
                if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
        }

        val builder = OkHttpClient.Builder()
            .cache(myCache)
            .addInterceptor(networkInterceptor)
            .apply {
                if (!NetworkConstant.IS_DEBUG) {
                    addInterceptor(decryptInterceptor)
                }
            }
            .addInterceptor(httpLoggingInterceptor)
            .connectTimeout(NetworkConstant.TIME_OUT, TimeUnit.MILLISECONDS)
            .writeTimeout(NetworkConstant.TIME_OUT, TimeUnit.MILLISECONDS)
            .readTimeout(NetworkConstant.TIME_OUT, TimeUnit.MILLISECONDS)
        return builder.build()
    }

    @Singleton
    @Provides
    fun appCoinApi(@Named("CoinClient") client: OkHttpClient, builder: GsonBuilder): AppCoinApi {
        val retrofitBuilder = Retrofit.Builder()
            .baseUrl(NetworkConstant.COIN_API_SERVER)
            .addConverterFactory(GsonConverterFactory.create(builder.create()))
            .client(client)
        val retrofit = retrofitBuilder.build()
        return retrofit.create(AppCoinApi::class.java)
    }

    @Singleton
    @Provides
    fun appStampApi(@Named("StampClient") client: OkHttpClient, builder: GsonBuilder): AppStampApi {
        val retrofitBuilder = Retrofit.Builder()
            .baseUrl(NetworkConstant.STAMP_API_SERVER)
            .addConverterFactory(GsonConverterFactory.create(builder.create()))
            .client(client)
        val retrofit = retrofitBuilder.build()
        return retrofit.create(AppStampApi::class.java)
    }

    @Singleton
    @Provides
    @Named("CoinClient")
    fun provideCoinOkHttpClient(
        @ApplicationContext context: Context,
        networkInterceptor: NetworkInterceptor,
        @Named("CoinDecryptInterceptor") decryptInterceptor: DecryptInterceptor,
    ): OkHttpClient {
        val myCache = Cache(context.cacheDir, NetworkConstant.CACHE_SIZE)

        val httpLoggingInterceptor = HttpLoggingInterceptor().apply {
            level =
                if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
        }

        val builder = OkHttpClient.Builder()
            .cache(myCache)
            .addInterceptor(networkInterceptor)
            .apply {
                if (!NetworkConstant.IS_DEBUG) {
                    addInterceptor(decryptInterceptor)
                }
            }
            .addInterceptor(httpLoggingInterceptor)
            .connectTimeout(NetworkConstant.TIME_OUT, TimeUnit.MILLISECONDS)
            .writeTimeout(NetworkConstant.TIME_OUT, TimeUnit.MILLISECONDS)
            .readTimeout(NetworkConstant.TIME_OUT, TimeUnit.MILLISECONDS)
        return builder.build()
    }

    @Provides
    @Singleton
    @Named("StampClient")
    fun provideStampOkHttpClient(
        @ApplicationContext context: Context,
        networkInterceptor: NetworkInterceptor,
        @Named("StampDecryptInterceptor") decryptInterceptor: DecryptInterceptor
    ): OkHttpClient {
        val myCache = Cache(context.cacheDir, NetworkConstant.CACHE_SIZE)

        val httpLoggingInterceptor = HttpLoggingInterceptor().apply {
            level =
                if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
        }

        val builder = OkHttpClient.Builder()
            .cache(myCache)
            .addInterceptor(networkInterceptor)
            .apply {
                if (!NetworkConstant.IS_DEBUG) {
                    addInterceptor(decryptInterceptor)
                }
            }
            .addInterceptor(httpLoggingInterceptor)
            .connectTimeout(NetworkConstant.TIME_OUT, TimeUnit.MILLISECONDS)
            .writeTimeout(NetworkConstant.TIME_OUT, TimeUnit.MILLISECONDS)
            .readTimeout(NetworkConstant.TIME_OUT, TimeUnit.MILLISECONDS)
        return builder.build()
    }

    @Singleton
    @Provides
    fun appScanApi(
        builder: GsonBuilder,
        networkInterceptor: NetworkInterceptor,
        @Named("ScanDecryptInterceptor") decryptInterceptor: DecryptInterceptor
    ): AppScanApi {
        val httpLoggingInterceptor = HttpLoggingInterceptor().apply {
            level =
                if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
        }

        val client = OkHttpClient.Builder()
            .addNetworkInterceptor(httpLoggingInterceptor)
            .addInterceptor(networkInterceptor)
            .apply {
                if (!NetworkConstant.IS_DEBUG) {
                    addInterceptor(decryptInterceptor)
                }
            }
            .connectTimeout(NetworkConstant.TIME_OUT, TimeUnit.MILLISECONDS)
            .writeTimeout(NetworkConstant.TIME_OUT, TimeUnit.MILLISECONDS)
            .readTimeout(NetworkConstant.TIME_OUT, TimeUnit.MILLISECONDS)
            .build()

        val retrofitBuilder = Retrofit.Builder()
            .baseUrl(NetworkConstant.SCAN_API_SERVER)
            .addConverterFactory(GsonConverterFactory.create(builder.create()))
            .client(client)
        val retrofit = retrofitBuilder.build()
        return retrofit.create(AppScanApi::class.java)
    }

    @Singleton
    @Provides
    fun appDeviceApi(
        builder: GsonBuilder,
    ): AppDeviceApi {
        val httpLoggingInterceptor = HttpLoggingInterceptor().apply {
            level =
                if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
        }

        val client = OkHttpClient.Builder()
            .addNetworkInterceptor(httpLoggingInterceptor)
            .connectTimeout(NetworkConstant.TIME_OUT, TimeUnit.MILLISECONDS)
            .writeTimeout(NetworkConstant.TIME_OUT, TimeUnit.MILLISECONDS)
            .readTimeout(NetworkConstant.TIME_OUT, TimeUnit.MILLISECONDS)
            .build()

        val retrofitBuilder = Retrofit.Builder()
            .baseUrl(NetworkConstant.DEVICE_API_SERVER)
            .addConverterFactory(GsonConverterFactory.create(builder.create()))
            .client(client)
        val retrofit = retrofitBuilder.build()
        return retrofit.create(AppDeviceApi::class.java)
    }
}
