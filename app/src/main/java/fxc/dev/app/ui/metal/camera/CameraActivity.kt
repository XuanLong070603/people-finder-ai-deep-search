package fxc.dev.app.ui.metal.camera

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Size
import android.view.Display
import android.view.LayoutInflater
import android.view.Surface
import android.view.View
import androidx.activity.viewModels
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import androidx.core.graphics.withTranslation
import androidx.lifecycle.asLiveData
import androidx.window.layout.WindowMetricsCalculator
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivityCameraBinding
import fxc.dev.app.extensions.clickable
import fxc.dev.app.extensions.cropImage
import fxc.dev.app.extensions.gone
import fxc.dev.app.extensions.invisible
import fxc.dev.app.extensions.nonClickable
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.showShortToast
import fxc.dev.app.extensions.storeImageWithFullQuality
import fxc.dev.app.extensions.visible
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.metal.MetalState
import fxc.dev.app.utils.FileUtils
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@AndroidEntryPoint
class CameraActivity : BaseActivity<ActivityCameraBinding, CameraVM>() {

    private lateinit var outputDirectory: String

    private lateinit var cameraExecutor: ExecutorService

    private var camera: Camera? = null

    private var cameraProvider: ProcessCameraProvider? = null

    private var lensFacing: Int = CameraSelector.LENS_FACING_BACK

    private var preview: Preview? = null

    private var imageCapture: ImageCapture? = null

    override val viewModel: CameraVM by viewModels()

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityCameraBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        outputDirectory = FileUtils.getImageCacheDir(this)
        cameraExecutor = Executors.newSingleThreadExecutor()
        initView()
        initListener()
        bindVM()
    }

    private fun initView() {
        setUpCamera()
    }

    private fun initListener() {
        binding.btnClose.safeClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.btnCamera.safeClickListener {
            binding.btnCamera.invisible()
            binding.btnCamera.nonClickable()
            binding.progressBarCamera.visible()
            imageCapture?.let { imageCapture ->

                val photoFile =
                    createUniqueFile(
                        outputDirectory,
                        FILENAME
                    )

                val metadata = ImageCapture.Metadata().apply {
                    isReversedHorizontal = lensFacing == CameraSelector.LENS_FACING_FRONT
                }

                val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile)
                    .setMetadata(metadata)
                    .build()

                imageCapture.takePicture(
                    outputOptions,
                    cameraExecutor,
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onError(exc: ImageCaptureException) {
                        }

                        override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                            val savedUri = output.savedUri ?: Uri.fromFile(photoFile)
                            setGalleryThumbnail(savedUri)
                        }
                    },
                )
            }
        }

        binding.btnFlash.setOnClickListener {
            viewModel.toggleFlash()
        }

        binding.btnSound.setOnClickListener {
            viewModel.toggleSound()
        }
    }

    private fun bindVM() {
        viewModel.flashState.asLiveData().observe(this) {
            binding.btnFlash.setImageResource(
                if (it) R.drawable.ic_bolt_slash_2 else R.drawable.ic_bolt_slash
            )
            camera?.cameraControl?.enableTorch(it)
        }

        MetalState.soundState.asLiveData().observe(this) {
            binding.btnSound.setImageResource(
                if (it) R.drawable.ic_volume else R.drawable.ic_volume_slash
            )
        }

        MetalState.score.asLiveData().observe(this) {
            binding.tvScore.text = it.toFloat().toString()
        }

        MetalState.magnitude.asLiveData().observe(this) {
            binding.tvTotalValue.text = getString(R.string.total_value_s_t, it.toString())
        }

        MetalState.isMetalFound.asLiveData().observe(this) {
            binding.tvDetected.text =
                getString(if (it) R.string.metal_detected else R.string.no_metal_detected)
            binding.tvDetected.setTextColor(if (it) "#089D39".toColorInt() else "#D2212B".toColorInt())
        }
    }

    private fun setUpCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            try {
                cameraProvider = cameraProviderFuture.get()
                lensFacing = CameraSelector.LENS_FACING_BACK

                binding.previewView.post {
                    if (!isDestroyed && !isFinishing) {
                        bindCameraUseCases()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()

                showShortToast(getString(R.string.camera_unavailable_please_try_again))

                binding.previewView.postDelayed({
                    finish()
                }, 800)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun bindCameraUseCases() {
        val metrics = WindowMetricsCalculator.getOrCreate().computeCurrentWindowMetrics(this).bounds
        val screenAspectRatio = aspectRatio(metrics.width(), metrics.height())
        val rotation = getDisplayRotation()

        val cameraProvider = cameraProvider
            ?: throw IllegalStateException("")

        val cameraSelector = CameraSelector.Builder().requireLensFacing(lensFacing).build()

        val resolutionSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(
                AspectRatioStrategy(
                    screenAspectRatio,
                    AspectRatioStrategy.FALLBACK_RULE_AUTO
                )
            )
            .build()

        preview = Preview.Builder()
            .setResolutionSelector(resolutionSelector)
            .setTargetRotation(rotation)
            .build()

        imageCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setResolutionSelector(resolutionSelector)
            .setTargetRotation(rotation)
            .build()

        cameraProvider.unbindAll()

        try {
            camera = cameraProvider.bindToLifecycle(
                this,
                cameraSelector,
                preview,
                imageCapture,
            )
            preview?.surfaceProvider = binding.previewView.surfaceProvider
        } catch (_: Exception) {
        }
    }

    private fun setGalleryThumbnail(uri: Uri) {
        cameraExecutor.execute {
            try {
                // 1️⃣ Decode ảnh gốc (FULL RES)
                val originalBitmap = contentResolver.openInputStream(uri)?.use {
                    android.graphics.BitmapFactory.decodeStream(it)
                } ?: return@execute

                // 2️⃣ Crop theo preview
                val fullRect = RectF(
                    0f,
                    0f,
                    binding.previewView.width.toFloat(),
                    binding.previewView.height.toFloat()
                )

                val cropped = cropImage(
                    originalBitmap,
                    Size(binding.previewView.width, binding.previewView.height),
                    fullRect
                )

                runOnUiThread {
                    binding.flCapture.post {

                        // 3️⃣ Merge ảnh + overlay
                        val finalBitmap = mergeCameraAndUI(
                            cropped,
                            binding.mcvInfo
                        )

                        // 4️⃣ Lưu file
                        val photoFile =
                            createUniqueFile(
                                outputDirectory,
                                FILENAME_CROP
                            )

                        val finalUri =
                            storeImageWithFullQuality(finalBitmap, photoFile)

                        if (finalUri != null) {
                            saveToGallery(finalUri)
                        } else {
                            showShortToast(
                                getString(R.string.invalid_image_please_try_another_one)
                            )
                        }
                    }
                }
            } catch (_: Exception) {
                runOnUiThread {
                    showShortToast(
                        getString(R.string.invalid_image_please_try_another_one)
                    )
                }
            }
        }
    }

    private fun saveToGallery(uri: Uri) {
        try {
            val inputStream = contentResolver.openInputStream(uri) ?: return
            val filename = "METAL_${System.currentTimeMillis()}.jpg"

            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")

                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "Pictures/MetalDetector"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val collection: Uri =
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                } else {
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                }

            val imageUri = contentResolver.insert(collection, values)

            imageUri?.let {
                contentResolver.openOutputStream(it)?.use { output ->
                    inputStream.copyTo(output)
                }

                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    contentResolver.update(it, values, null, null)
                }
                showShortToast(getString(R.string.image_saved_successfully))
            }

            binding.progressBarCamera.gone()
            binding.btnCamera.visible()
            binding.btnCamera.clickable()
        } catch (_: Exception) {
            showShortToast(getString(R.string.invalid_image_please_try_another_one))
        }
    }

    private fun mergeCameraAndUI(
        photoBitmap: Bitmap,
        overlayView: View
    ): Bitmap {

        val resultBitmap = createBitmap(
            photoBitmap.width,
            photoBitmap.height
        )

        val canvas = Canvas(resultBitmap)

        // 1️⃣ Vẽ ảnh camera
        canvas.drawBitmap(photoBitmap, 0f, 0f, null)

        // 2️⃣ Tính scale preview → bitmap
        val scaleX = photoBitmap.width.toFloat() / binding.previewView.width
        val scaleY = photoBitmap.height.toFloat() / binding.previewView.height

        // 3️⃣ Tính vị trí overlay so với preview
        val overlayX = overlayView.x * scaleX
        val overlayY = overlayView.y * scaleY

        canvas.withTranslation(overlayX, overlayY) {
            scale(scaleX, scaleY)

            // 4️⃣ Vẽ overlay đúng vị trí
            overlayView.draw(this)

        }

        return resultBitmap
    }

    private fun aspectRatio(width: Int, height: Int): Int {
        val previewRatio = max(width, height).toDouble() / min(width, height)
        if (abs(previewRatio - RATIO_4_3_VALUE) <= abs(previewRatio - RATIO_16_9_VALUE)) {
            return AspectRatio.RATIO_4_3
        }
        return AspectRatio.RATIO_16_9
    }

    private fun getDisplayRotation(): Int {
        val displayManager = getSystemService(DisplayManager::class.java)
        val display = displayManager.getDisplay(Display.DEFAULT_DISPLAY)
        return display?.rotation ?: Surface.ROTATION_0
    }

    companion object {
        private const val FILENAME = "METAL_PICTURES"
        private const val FILENAME_CROP = "METAL_PICTURES_CROP"

        private const val PHOTO_EXTENSION = ".jpg"
        private const val RATIO_4_3_VALUE = 4.0 / 3.0
        private const val RATIO_16_9_VALUE = 16.0 / 9.0
        private fun createUniqueFile(
            directory: String,
            prefix: String,
            suffix: String = PHOTO_EXTENSION
        ): File {
            var index = 0
            var file: File
            do {
                val filename = "$prefix${if (index == 0) "" else "_$index"}$suffix"
                file = File(directory, filename)
                index++
            } while (file.exists())
            return file
        }
    }

}
