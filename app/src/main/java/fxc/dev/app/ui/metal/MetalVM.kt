package fxc.dev.app.ui.metal

import dagger.hilt.android.lifecycle.HiltViewModel
import fxc.dev.app.ui.base.BaseViewModel
import javax.inject.Inject

@HiltViewModel
class MetalVM @Inject constructor(
    private val metalDetectorManager: MetalManager
) : BaseViewModel(){
    fun startDetection() {
        metalDetectorManager.start()
    }

    override fun onCleared() {
        super.onCleared()
        metalDetectorManager.stop()
    }

    fun toggleFlash() = MetalState.toggleFlash()
    fun toggleSound() = MetalState.toggleSound()
    fun toggleVibrate() = MetalState.toggleVibrate()
}
