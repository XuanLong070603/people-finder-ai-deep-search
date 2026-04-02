package fxc.dev.app.ui.metal

import android.app.Activity
import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.DefaultLifecycleObserver
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.collections.firstOrNull
import kotlin.let
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.sqrt
import kotlin.ranges.coerceIn
import kotlin.runCatching

@Singleton
class MetalManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) : SensorEventListener, DefaultLifecycleObserver {

    var threshold = 20

    // ===== Sensor =====
    private val sensorManager by lazy {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    private val magneticSensor by lazy {
        sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    }

    private var isRunning = false

    // ===== Flash =====
    private val cameraManager by lazy {
        context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    }
    private val cameraId by lazy {
        runCatching { cameraManager.cameraIdList.firstOrNull() }.getOrNull()
    }
    private var isTorchOn = false

    // ===== Sound =====
    private val toneGenerator by lazy {
        ToneGenerator(AudioManager.STREAM_MUSIC, 100)
    }

    // ===== Vibrate =====
    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager)
                .defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    // ===== Timing =====
    private val cooldownMs = 200L
    private var lastFlash = 0L
    private var lastSound = 0L
    private var lastVibrate = 0L

    // ===== Calibration =====
    private var baseline = 0.0
    private val baselineAlpha = 0.02
    private var sumBaseline = 0.0
    private var sampleCount = 0
    private val calibrationSamples = 20
    private var isCalibrated = false
    private val maxSensitivity = 100.0

    private var effectsEnabled = true

    // ================= PUBLIC API =================

    private val activityCallbacks = object : Application.ActivityLifecycleCallbacks {
        override fun onActivityCreated(
            activity: Activity,
            savedInstanceState: Bundle?
        ) {
        }

        override fun onActivityStarted(activity: Activity) {}

        override fun onActivityResumed(activity: Activity) {
            if (!isRunning) return
            resumeEffects()
        }

        override fun onActivityPaused(activity: Activity) {
            pauseEffects()
        }

        override fun onActivityStopped(activity: Activity) {

        }

        override fun onActivitySaveInstanceState(
            activity: Activity,
            outState: Bundle
        ) {
        }

        override fun onActivityDestroyed(activity: Activity) {}
    }

    init {
        (context.applicationContext as Application)
            .registerActivityLifecycleCallbacks(activityCallbacks)
    }

    private fun pauseEffects() {
        effectsEnabled = false

        // HARD STOP
        sensorManager.unregisterListener(this)
        turnOffTorch()
        vibrator?.cancel()

        // chặn cooldown
        lastFlash = Long.MAX_VALUE
        lastSound = Long.MAX_VALUE
        lastVibrate = Long.MAX_VALUE
    }

    private fun resumeEffects() {
        effectsEnabled = true

        if (!isRunning) {
            isRunning = true
            resetCalibration()
        }

        magneticSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }

        lastFlash = 0L
        lastSound = 0L
        lastVibrate = 0L
    }

    fun start() {
        if (isRunning) return
        isRunning = true

        resetCalibration()

        sensorManager.unregisterListener(this)
        magneticSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun stop() {
        if (!isRunning) return
        isRunning = false

        sensorManager.unregisterListener(this)
        turnOffTorch()
        vibrator?.cancel()
    }

    // ================= SENSOR =================

    override fun onSensorChanged(event: SensorEvent?) {
        if (!isRunning || event?.sensor?.type != Sensor.TYPE_MAGNETIC_FIELD) return

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        MetalState.setMagneticVector(
            round1(x), round1(y), round1(z)
        )

        val magnitude = sqrt((x * x + y * y + z * z).toDouble())

        if (!isCalibrated) {
            calibrate(magnitude)

            MetalState.updateSensorData(
                magnitude = magnitude.toInt(),
                baseline = 0,
                score = 0,
                isFound = false
            )
            return
        }

        val score = calculateScore(magnitude)
        val detected = score > threshold

        if (!detected) {
            baseline = baseline * (1 - baselineAlpha) + magnitude * baselineAlpha
        }

        MetalState.updateSensorData(
            magnitude = magnitude.toInt(),
            baseline = baseline.toInt(),
            score = score,
            isFound = detected
        )

        handleFlash(detected)
        handleSound(detected)
        handleVibrate(detected)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    // ================= CALIBRATION =================

    private fun resetCalibration() {
        isCalibrated = false
        sampleCount = 0
        sumBaseline = 0.0

        MetalState.setCalibrated(false)
        MetalState.setBaseline(0)
    }

    private fun calibrate(magnitude: Double) {
        sumBaseline += magnitude
        sampleCount++

        if (sampleCount >= calibrationSamples) {
            baseline = sumBaseline / calibrationSamples
            isCalibrated = true

            MetalState.setCalibrated(true)
            MetalState.setBaseline(baseline.toInt())
        }
    }

    private fun calculateScore(magnitude: Double): Int {
        val delta = abs(magnitude - baseline)
        return ((delta / maxSensitivity) * 100)
            .toInt()
            .coerceIn(0, 100)
    }

    // ================= EFFECTS =================

    private fun handleFlash(detected: Boolean) {
        if (!effectsEnabled) {
            turnOffTorch()
            return
        }

        if (!MetalState.flashState.value) return

        val now = System.currentTimeMillis()
        if (detected && now - lastFlash > cooldownMs) {
            toggleTorch(!isTorchOn)
            lastFlash = now
        } else if (!detected && isTorchOn) {
            turnOffTorch()
        }
    }

    private fun handleSound(detected: Boolean) {
        if (!effectsEnabled) return
        if (!detected || !MetalState.soundState.value) return

        val now = System.currentTimeMillis()
        if (now - lastSound > cooldownMs) {
            toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, 100)
            lastSound = now
        }
    }

    @Suppress("DEPRECATION")
    private fun handleVibrate(detected: Boolean) {
        if (!effectsEnabled) return
        if (!detected || !MetalState.vibrateState.value) return

        val now = System.currentTimeMillis()
        if (now - lastVibrate > cooldownMs) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createOneShot(
                        150,
                        VibrationEffect.DEFAULT_AMPLITUDE
                    )
                )
            } else {
                vibrator?.vibrate(150)
            }
            lastVibrate = now
        }
    }

    // ================= UTIL =================

    private fun toggleTorch(on: Boolean) {
        runCatching {
            cameraId?.let { cameraManager.setTorchMode(it, on) }
            isTorchOn = on
        }
    }

    private fun turnOffTorch() {
        if (isTorchOn) toggleTorch(false)
    }

    private fun round1(value: Float): Float =
        round(value * 10f) / 10f
}

