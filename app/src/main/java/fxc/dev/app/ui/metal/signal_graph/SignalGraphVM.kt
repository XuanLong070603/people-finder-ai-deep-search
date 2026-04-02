package fxc.dev.app.ui.metal.signal_graph

import dagger.hilt.android.lifecycle.HiltViewModel
import fxc.dev.app.ui.base.BaseViewModel
import fxc.dev.app.ui.metal.MetalState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class SignalGraphVM @Inject constructor() : BaseViewModel(){
    private val _pauseState = MutableStateFlow(false)
    val pauseState = _pauseState.asStateFlow()

    fun togglePause() {
        _pauseState.value = !_pauseState.value
    }

    fun getPauseStateValue() = _pauseState.value

    fun toggleSound() = MetalState.toggleSound()
}
