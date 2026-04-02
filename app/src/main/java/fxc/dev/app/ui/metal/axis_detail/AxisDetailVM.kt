package fxc.dev.app.ui.metal.axis_detail

import dagger.hilt.android.lifecycle.HiltViewModel
import fxc.dev.app.ui.base.BaseViewModel
import fxc.dev.app.ui.metal.MetalState
import javax.inject.Inject

@HiltViewModel
class AxisDetailVM @Inject constructor() : BaseViewModel(){
    fun toggleSound() = MetalState.toggleSound()
}
