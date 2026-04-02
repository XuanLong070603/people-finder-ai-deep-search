package fxc.dev.app.ui.metal

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object MetalState {
    // Toggles
    private val _hasSensor = MutableStateFlow(false)
    val hasSensor = _hasSensor.asStateFlow()

    private val _flashState = MutableStateFlow(false)
    val flashState = _flashState.asStateFlow()

    private val _soundState = MutableStateFlow(false)
    val soundState = _soundState.asStateFlow()

    private val _vibrateState = MutableStateFlow(false)
    val vibrateState = _vibrateState.asStateFlow()

    // Sensor Values
    private val _magnitude = MutableStateFlow(0)
    val magnitude = _magnitude.asStateFlow()

    private val _baseline = MutableStateFlow(0)
    val baseline = _baseline.asStateFlow()

    private val _score = MutableStateFlow(0)
    val score = _score.asStateFlow()

    private val _isMetalFound = MutableStateFlow(false)
    val isMetalFound = _isMetalFound.asStateFlow()

    private val _isCalibrated = MutableStateFlow(false)
    val isCalibrated = _isCalibrated.asStateFlow()

    private val _magneticVector =
        MutableStateFlow(Triple(0f, 0f, 0f))
    val magneticVector = _magneticVector.asStateFlow()

    // Update functions
    fun updateSensorData(
        magnitude: Int, baseline: Int,
        score: Int, isFound: Boolean
    ) {
        _magnitude.value = magnitude
        _baseline.value = baseline
        _score.value = score
        _isMetalFound.value = isFound
    }

    fun setMagneticVector(x: Float, y: Float, z: Float) {
        _magneticVector.value = Triple(x, y, z)
    }

    fun setBaseline(value: Int) {
        _baseline.value = value
    }

    fun setCalibrated(calibrated: Boolean) {
        _isCalibrated.value = calibrated
    }

    fun toggleFlash() {
        _flashState.value = !_flashState.value
    }

    fun toggleSound() {
        _soundState.value = !_soundState.value
    }

    fun toggleVibrate() {
        _vibrateState.value = !_vibrateState.value
    }
}
