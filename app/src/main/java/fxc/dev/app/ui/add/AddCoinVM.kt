package fxc.dev.app.ui.add

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fxc.dev.app.BuildConfig
import fxc.dev.app.extensions.toTextRequestBody
import fxc.dev.app.ui.base.BaseViewModel
import fxc.dev.app.utils.DeviceUtils
import fxc.dev.app.utils.LanguageUtils
import fxc.dev.app.utils.state.FetchApiState
import fxc.dev.core.domain.model.response.ResultResponse
import fxc.dev.core.domain.model.response.ScanCoinResponse
import fxc.dev.core.domain.repository.RemoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File
import javax.inject.Inject

@HiltViewModel
class AddCoinVM @Inject constructor(
    private val remoteRepository: RemoteRepository
) : BaseViewModel(){
    private val _scanState =
        MutableStateFlow<FetchApiState<ResultResponse<ScanCoinResponse>>>(FetchApiState.Init)
    val scanState = _scanState.asStateFlow()

    fun detectCoin(context: Context, frontImage: File, backImage: File) {
        viewModelScope.launch {
            resizeImageFile(frontImage)
            remoteRepository.scanCoin(
                frontImage,
                backImage,
                LanguageUtils.getCurrentAppLanguageCountry().toTextRequestBody(),
                DeviceUtils.getDeviceId(context).toTextRequestBody(),
                BuildConfig.APPLICATION_ID.toTextRequestBody(),
                "/coins-identifier/scan-analyze-images".toTextRequestBody()
            ).map {
                FetchApiState.Success(it)
            }.onStart { _scanState.value = FetchApiState.Start }
                .catch {
                    Timber.e("AddCoinVM error: ${it.toString()}")
                    _scanState.value = FetchApiState.Failure(it)
                }
                .collect {
                    _scanState.value = it
                }
        }
    }

    private fun resizeImageFile(file: File, maxSizeKB: Int = 1000): File {
        val bitmap = BitmapFactory.decodeFile(file.absolutePath)
        val resizedFile = File.createTempFile("compressed_", ".jpg", file.parentFile)
        var quality = 100
        do {
            resizedFile.outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, it)
            }
            quality -= 5
        } while (resizedFile.length() / 1024 > maxSizeKB && quality > 10)

        return resizedFile
    }
}
