package fxc.dev.app.ui.scan

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.util.Size
import android.view.LayoutInflater
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.window.layout.WindowMetricsCalculator
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivityScanCoinBinding
import fxc.dev.app.extensions.clickable
import fxc.dev.app.extensions.cropImage
import fxc.dev.app.extensions.gone
import fxc.dev.app.extensions.loadCircleImage
import fxc.dev.app.extensions.nonClickable
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.extensions.showShortToast
import fxc.dev.app.extensions.storeImageWithFullQuality
import fxc.dev.app.extensions.visible
import fxc.dev.app.ui.add.AddCoinActivity
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.utils.FileUtils
import fxc.dev.app.utils.cropper.CropImage
import fxc.dev.app.utils.cropper.CropImageView
import fxc.dev.common.Fox
import fxc.dev.fox_ads.ads
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@AndroidEntryPoint
class ScanCoinActivity : BaseActivity<ActivityScanCoinBinding, ScanCoinVM>() {

    private lateinit var outputDirectory: String

    private lateinit var cameraExecutor: ExecutorService

    private lateinit var backupUriImage: String

    private lateinit var viewFinderRect: RectF

    private var camera: Camera? = null
    private var cameraProvider: ProcessCameraProvider? = null

    private var preview: Preview? = null
    private var imageCapture: ImageCapture? = null
    private var isFlashOn: Boolean = false

    private var lensFacing: Int = CameraSelector.LENS_FACING_BACK
    private var imageFirst: Boolean = false
    private var imageReverse: Boolean = false
    private var imageUriFront: Uri? = null
    private var imageUriReverse: Uri? = null

    private val startForSingleImage =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { currentUri ->
            if (currentUri != null) {
                startCropImage(currentUri)
            } else {
                showShortToast("No Image Selected")
            }
            Fox.ads.backgroundInterstitialAdUtils.setPendingShowAd(isPending = false)
        }

    private val cropImageLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val cropResult = result.data?.let { CropImage.getActivityResult(it) }

            when {
                result.resultCode == RESULT_OK && cropResult?.uri != null -> {
                    loadUriIntoImageView(cropResult.uri)
                }

                cropResult?.error != null -> {
                    showShortToast(getString(R.string.invalid_image_please_try_another_one))
                }

                else -> {
                    showShortToast(getString(R.string.unable_to_crop_image_please_try_again))
                }
            }
        }

    override val viewModel: ScanCoinVM by viewModels()

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivityScanCoinBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        cameraExecutor = Executors.newSingleThreadExecutor()
        outputDirectory = FileUtils.getImageCacheDir(this)
        initView()
        initListener()
        bindVM()
    }

    private fun initView() {
        binding.viewFinderWindow.post {

            setUpCamera()

            val viewFinderLocation = IntArray(2)
            val overlayLocation = IntArray(2)

            binding.viewFinderWindow.getLocationOnScreen(viewFinderLocation)
            binding.overlayView.getLocationOnScreen(overlayLocation)

            val offsetX = (viewFinderLocation[0] - overlayLocation[0]).toFloat()
            val offsetY = (viewFinderLocation[1] - overlayLocation[1]).toFloat()

            viewFinderRect = RectF(
                offsetX,
                offsetY,
                offsetX + binding.viewFinderWindow.width.toFloat(),
                offsetY + binding.viewFinderWindow.height.toFloat()
            )

            binding.overlayView.setCutout(viewFinderRect)
        }

        binding.imgScan.isEnabled = false
    }

    private fun initListener() {
        binding.imgClose.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.cvFlash.setOnClickListener {
            isFlashOn = if (isFlashOn) {
                camera?.cameraControl?.enableTorch(true)
                false
            } else {
                camera?.cameraControl?.enableTorch(false)
                true
            }
        }

        binding.ivTakePic.setOnClickListener {
            binding.ivTakePic.nonClickable()
            imageCapture?.let { imageCapture ->

                val photoFile = createUniqueFile(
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

        binding.imgGallery.safeClickListener {
            Fox.ads.backgroundInterstitialAdUtils.setPendingShowAd(isPending = true)
            startForSingleImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }

        binding.imgScan.safeClickListener {
            val intent = Intent(this, AddCoinActivity::class.java).apply {
                putExtra(KEY_URI_IMAGE_FRONT, imageUriFront?.path ?: "")
                putExtra(KEY_URI_IMAGE_REVERSE, imageUriReverse?.path ?: "")
            }
            startActivity(intent)
            finish()
        }

        binding.imgCloseFront.safeClickListener {
            imageFirst = false
            binding.ivTakePic.clickable()
            updateClearImageFront()
        }

        binding.imgCloseAfter.safeClickListener {
            imageReverse = false
            binding.ivTakePic.clickable()
            updateClearImageAfter()
        }
    }

    private fun bindVM() {}

    private fun setUpCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        val previewView = binding.pvCamera

        cameraProviderFuture.addListener({
            if (isDestroyed || isFinishing || !lifecycle.currentState.isAtLeast(Lifecycle.State.CREATED)) {
                return@addListener
            }
            try {
                cameraProvider = cameraProviderFuture.get()
                lensFacing = CameraSelector.LENS_FACING_BACK

                previewView.post {
                    if (!isDestroyed &&
                        !isFinishing &&
                        lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
                    ) {
                        bindCameraUseCases()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()

                if (isDestroyed || isFinishing || !lifecycle.currentState.isAtLeast(Lifecycle.State.CREATED)) {
                    return@addListener
                }

                showShortToast(getString(R.string.camera_unavailable_please_try_again))

                previewView.postDelayed({
                    if (!isDestroyed && !isFinishing) {
                        finish()
                    }
                }, 800)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun bindCameraUseCases() {
        if (isDestroyed || isFinishing || !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            return
        }
        val metrics = WindowMetricsCalculator.getOrCreate().computeCurrentWindowMetrics(this).bounds
        val screenAspectRatio = aspectRatio(metrics.width(), metrics.height())
        val rotation = binding.pvCamera.display.rotation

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
            preview?.surfaceProvider = binding.pvCamera.surfaceProvider
        } catch (_: Exception) {
        }
    }

    private fun setGalleryThumbnail(uri: Uri) {
        val maxWidth = 400
        val maxHeight = 400

        Glide.with(binding.imgFront)
            .asBitmap()
            .load(uri)
            .override(maxWidth, maxHeight)
            .centerInside()
            .into(object : CustomTarget<Bitmap>() {
                override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
                    if (isDestroyed || isFinishing) return
                    if (!lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return

                    val photoFile =
                        createUniqueFile(
                            outputDirectory,
                            FILENAME_CROP
                        )

                    val cropped = try {
                        cropImage(
                            resource,
                            Size(binding.pvCamera.width, binding.pvCamera.height),
                            viewFinderRect
                        )
                    } catch (_: IllegalArgumentException) {
                        showShortToast(getString(R.string.invalid_image_please_try_another_one))
                        return
                    }

                    val newUri = storeImageWithFullQuality(cropped, photoFile)
                    if (newUri != null) {
                        backupUriImage = newUri.toString()
                        loadUriIntoImageView(newUri)
                    } else {
                        showShortToast(getString(R.string.invalid_image_please_try_another_one))
                    }

                }

                override fun onLoadCleared(placeholder: Drawable?) {
                    // Do nothing or release resources
                }
            })
    }

    private fun startCropImage(uri: Uri?) {
        val cropIntent = CropImage.activity(uri)
            .setAspectRatio(1, 1)
            .setGuidelines(CropImageView.Guidelines.ON)
            .getIntent(this)
        cropImageLauncher.launch(cropIntent)
    }

    private fun loadUriIntoImageView(uri: Uri) {
        lifecycleScope.launch(Dispatchers.Main) {
            if (!lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return@launch

            if (!imageFirst) {
                binding.apply {
                    cVFront.visible()
                    imgCloseFront.visible()
                    imgFrontNotScan.gone()
                }
                updateImageFrontCapture(uri)
                imageUriFront = uri
                imageFirst = true
            } else {
                if (!imageReverse) {
                    binding.apply {
                        cVAfter.visible()
                        imgCloseAfter.visible()
                        imgAfterNotScan.gone()
                    }
                    updateImageReverseCapture(uri)
                    imageReverse = true
                    imageUriReverse = uri
                }
            }

            if (imageFirst && imageReverse) {
                binding.imgScan.setImageResource(R.drawable.ic_scan_next)
                binding.imgScan.isEnabled = true
                binding.ivTakePic.setImageResource(R.drawable.ic_camera_disable)
            }
        }
    }

    private fun updateImageFrontCapture(uri: Uri) = binding.apply {
        imgFront.loadCircleImage(uri)
        ivTakePic.clickable()
    }

    private fun updateImageReverseCapture(uri: Uri) = binding.apply {
        imgAfter.loadCircleImage(uri)
        imgScan.visible()
    }

    private fun updateClearImageFront() {
        binding.cVFront.gone()
        binding.imgCloseFront.gone()
        binding.imgFrontNotScan.visible()
        updateUIScan()
    }

    private fun updateClearImageAfter() {
        binding.cVAfter.gone()
        binding.imgCloseAfter.gone()
        binding.imgAfterNotScan.visible()
        updateUIScan()
    }

    private fun updateUIScan() {
        binding.imgScan.isEnabled = false
        binding.ivTakePic.setImageResource(R.drawable.ic_camera)
        binding.imgScan.setImageResource(R.drawable.ic_scan_disable)
    }

    private fun aspectRatio(width: Int, height: Int): Int {
        val previewRatio = max(width, height).toDouble() / min(width, height)
        if (abs(previewRatio - RATIO_4_3_VALUE) <= abs(previewRatio - RATIO_16_9_VALUE)) {
            return AspectRatio.RATIO_4_3
        }
        return AspectRatio.RATIO_16_9
    }

    companion object {
        private const val FILENAME = "COIN_PICTURES"
        private const val FILENAME_CROP = "COIN_PICTURES_CROP"
        private const val PHOTO_EXTENSION = ".jpg"
        private const val RATIO_4_3_VALUE = 4.0 / 3.0
        private const val RATIO_16_9_VALUE = 16.0 / 9.0
        const val KEY_URI_IMAGE_FRONT = "KEY_URI_IMAGE_FRONT"
        const val KEY_URI_IMAGE_REVERSE = "KEY_URI_IMAGE_REVERSE"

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
