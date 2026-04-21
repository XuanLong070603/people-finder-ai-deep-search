package fxc.dev.app.ui.subscription_free_trial

import dagger.hilt.android.lifecycle.HiltViewModel
import fxc.dev.app.ui.base.BaseViewModel
import fxc.dev.app.utils.DeviceUtils
import fxc.dev.core.domain.model.request.UpdateDeviceAppRequest
import fxc.dev.core.domain.repository.RemoteRepository
import javax.inject.Inject
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

@HiltViewModel
class SubscriptionFreeTrialVM @Inject constructor(
    private val remoteRepository: RemoteRepository
) : BaseViewModel() {

    fun updateDeviceInApp(
        context: android.content.Context,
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
}
