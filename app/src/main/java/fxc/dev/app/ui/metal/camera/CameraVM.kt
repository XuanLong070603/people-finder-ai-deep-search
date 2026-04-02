package fxc.dev.app.ui.metal.camera

import dagger.hilt.android.lifecycle.HiltViewModel
import fxc.dev.app.ui.base.BaseViewModel
import fxc.dev.app.ui.metal.MetalState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class CameraVM @Inject constructor() : BaseViewModel(){
    private val _flashState = MutableStateFlow(false)
    val flashState = _flashState.asStateFlow()

    fun toggleFlash() {
        _flashState.value = !_flashState.value
    }

    fun toggleSound() = MetalState.toggleSound()
}
