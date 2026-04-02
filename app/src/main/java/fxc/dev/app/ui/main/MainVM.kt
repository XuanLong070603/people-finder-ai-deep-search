package fxc.dev.app.ui.main

import android.content.Context
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fxc.dev.app.BuildConfig
import fxc.dev.app.ui.base.BaseViewModel
import fxc.dev.app.utils.DeviceUtils
import fxc.dev.core.domain.model.request.LogDeviceRequest
import fxc.dev.core.domain.model.request.UpdateDeviceAppRequest
import fxc.dev.core.domain.model.response.LogDeviceResponse
import fxc.dev.core.domain.repository.RemoteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class MainVM @Inject constructor(
    private val remoteRepository: RemoteRepository
) : BaseViewModel(){
    var isShowGuideMetalDetector = true
    fun logDevice(
        request: LogDeviceRequest,
        callBack: (LogDeviceResponse) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                Timber.d("request: $request")
                remoteRepository.logDeviceIds(request).collect {
                    Timber.d("logDeviceIds: $it")
                    withContext(Dispatchers.Main) {
                        callBack(it)
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "logDeviceIds failed")
            }
        }
    }

    fun updateLogDevice(
        context: Context,
        request: UpdateDeviceAppRequest,
        callBack: () -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                Timber.d("Request: $request")
                remoteRepository.updateDeviceApp(
                    deviceId = DeviceUtils.getDeviceId(context),
                    request = request
                ).collect {
                    Timber.d("updateDeviceApp: $it")
                    withContext(Dispatchers.Main) {
                        callBack()
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "updateDeviceApp failed")
            }
        }
    }


    fun getDeviceIdsUsage(context: Context) {
        viewModelScope.launch {
            try {
                remoteRepository.getDeviceIdsUsage(
                    DeviceUtils.getDeviceId(context), BuildConfig.APPLICATION_ID
                ).collect {
                    Timber.d("getDeviceIdsUsage: $it")
                    DeviceUtils.countUsageScan = it.countUsageScan
                    DeviceUtils.countUsageChat = it.countUsageChat
                }
            } catch (e: Exception) {
                Timber.e(e, "getDeviceIdsUsage failed")
            }
        }
    }
}
