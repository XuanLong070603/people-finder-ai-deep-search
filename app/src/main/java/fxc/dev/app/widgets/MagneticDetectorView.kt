package fxc.dev.app.widgets

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.toColorInt
import androidx.core.graphics.withSave
import fxc.dev.app.R
import fxc.dev.app.ui.metal.MetalState
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

class MagneticDetectorView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    companion object{
        private const val GAP_OUTER_DP = 24f
        private const val GAP_INNER_DP = 8f
        private const val ARC_WIDTH_DP = 10f
        private const val BORDER_WIDTH_DP = 6f
        private const val GOLD_RING_WIDTH_DP = 1.5f
        private const val POINTER_HEIGHT_DP = 12f
        private const val POINTER_WIDTH_DP = 16f
        private const val START_ANGLE = 135f
        private const val SWEEP_ANGLE = 270f
    }

    private val silverColorList = intArrayOf(
        "#F2F2F2".toColorInt(),
        "#C3C3C3".toColorInt(),
        "#9A9A9A".toColorInt(),
        "#CFCFCF".toColorInt(),
        "#D8D8D8".toColorInt(),
        "#EDEDED".toColorInt(),
        "#D0D0D0".toColorInt()
    )

    private val goldColorList = intArrayOf(
        "#FBBD42".toColorInt(),
        "#8CFCCD6D".toColorInt(),
        "#38FDDD9C".toColorInt(),
        "#1AFDDD9C".toColorInt(),
        "#38FDDD9C".toColorInt(),
        "#8CFCCD6D".toColorInt(),
        "#FBBD42".toColorInt(),
    )

    private var silverShader: Shader? = null
    private var goldShader: Shader? = null
    private var rainbowShader: Shader? = null

    private var arcRadius = 0f
    private var borderCenterRadius = 0f
    private var goldRingRadius = 0f
    private var innerBgRadius = 0f
    private var centerX = 0f
    private var centerY = 0f

    var minValue: Float = 0f
    var maxValue: Float = 100f
    var value: Float = MetalState.score.value.toFloat()
        set(v) {
            field = v.coerceIn(minValue, maxValue)
            invalidate()
        }

    private fun dpToPx(dp: Float): Float = dp * context.resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        centerX = w / 2f
        centerY = h / 2f

        val arcStrokePx = dpToPx(ARC_WIDTH_DP)
        val borderStrokePx = dpToPx(BORDER_WIDTH_DP)
        val gapOuterPx = dpToPx(GAP_OUTER_DP)
        val gapInnerPx = dpToPx(GAP_INNER_DP)

        val maxRadius = min(w, h) / 2f - dpToPx(8f)
        arcRadius = maxRadius - (arcStrokePx / 2f)
        borderCenterRadius = (arcRadius - arcStrokePx / 2f) - gapOuterPx
        goldRingRadius = (borderCenterRadius - borderStrokePx / 2f) - gapInnerPx
        innerBgRadius = borderCenterRadius - (borderStrokePx / 2f)

        silverShader = LinearGradient(
            centerX, centerY - borderCenterRadius, centerX, centerY + borderCenterRadius,
            silverColorList, null, Shader.TileMode.CLAMP
        )

        goldShader = LinearGradient(
            centerX, centerY - goldRingRadius, centerX, centerY + goldRingRadius,
            goldColorList, null, Shader.TileMode.CLAMP
        )

        val rainbowColors = intArrayOf(
            "#78BF4A".toColorInt(), "#FEC431".toColorInt(),
            "#F36F32".toColorInt(), "#EB252F".toColorInt()
        )
        val positions = floatArrayOf(0.251f, 0.442f, 0.561f, 0.751f)
        val sweepGradient = SweepGradient(centerX, centerY, rainbowColors, positions)

        val matrix = Matrix()
        matrix.postRotate(90f, centerX, centerY)
        sweepGradient.setLocalMatrix(matrix)
        rainbowShader = sweepGradient
    }

    @SuppressLint("DrawAllocation")
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val centerX = width / 2f
        val centerY = height / 2f

        val arcStrokePx = dpToPx(ARC_WIDTH_DP)
        val borderStrokePx = dpToPx(BORDER_WIDTH_DP)
        val goldStrokePx = dpToPx(GOLD_RING_WIDTH_DP)
        val gapOuterPx = dpToPx(GAP_OUTER_DP)
        val gapInnerPx = dpToPx(GAP_INNER_DP)

        val maxRadius = min(width, height) / 2f - dpToPx(8f)
        val arcRadius = maxRadius - (arcStrokePx / 2f)

        val borderCenterRadius = (arcRadius - arcStrokePx / 2f) - gapOuterPx

        val goldRingRadius = (borderCenterRadius - borderStrokePx / 2f) - gapInnerPx

        val innerBgRadius = borderCenterRadius - (borderStrokePx / 2f)

        drawGradientArc(canvas, centerX, centerY, arcRadius, arcStrokePx)

        paint.shader = LinearGradient(
            centerX, centerY - borderCenterRadius, centerX, centerY + borderCenterRadius,
            silverColorList, null, Shader.TileMode.CLAMP
        )
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = borderStrokePx
        canvas.drawCircle(centerX, centerY, borderCenterRadius, paint)

        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = "#262626".toColorInt()
        canvas.drawCircle(centerX, centerY, innerBgRadius, paint)

        paint.shader = LinearGradient(
            centerX, centerY - goldRingRadius, centerX, centerY + goldRingRadius,
            goldColorList, null, Shader.TileMode.CLAMP
        )
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = goldStrokePx
        paint.alpha = 153
        canvas.drawCircle(centerX, centerY, goldRingRadius, paint)

        paint.shader = null
        drawPointer(canvas, centerX, centerY, borderCenterRadius, borderStrokePx)

        drawCenteredText(canvas, centerX, centerY, innerBgRadius)
    }

    private fun drawGradientArc(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        stroke: Float
    ) {
        val rectF = RectF(cx - radius, cy - radius, cx + radius, cy + radius)

        val colors = intArrayOf(
            "#78BF4A".toColorInt(),
            "#FEC431".toColorInt(),
            "#F36F32".toColorInt(),
            "#EB252F".toColorInt()
        )

        val positions = floatArrayOf(0.251f, 0.442f, 0.561f, 0.751f)

        val gradient = SweepGradient(cx, cy, colors, positions)

        val matrix = Matrix()
        matrix.postRotate(90f, cx, cy)
        gradient.setLocalMatrix(matrix)

        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = stroke
        paint.shader = gradient

        canvas.drawArc(rectF, START_ANGLE, SWEEP_ANGLE, false, paint)
        paint.shader = null
    }

    private fun drawPointer(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        borderRadius: Float,
        borderWidth: Float
    ) {
        canvas.withSave {
            val angle = START_ANGLE + ((value - minValue) / (maxValue - minValue)) * SWEEP_ANGLE

            rotate(angle, cx, cy)

            val h = dpToPx(POINTER_HEIGHT_DP)
            val w2 = dpToPx(POINTER_WIDTH_DP) / 2f

            val edgeX = cx + borderRadius + (borderWidth / 2f) - dpToPx(0.5f)

            val path = Path()
            path.moveTo(edgeX + h, cy)      // Đỉnh mũi tên
            path.lineTo(edgeX, cy - w2)     // Cạnh trái
            path.lineTo(edgeX, cy + w2)     // Cạnh phải
            path.close()

            paint.style = Paint.Style.FILL
            paint.color = "#EFEFEF".toColorInt()
            canvas.drawPath(path, paint)
        }
    }

    private fun drawCenteredText(canvas: Canvas, cx: Float, cy: Float, radius: Float) {
        paint.textAlign = Paint.Align.CENTER
        paint.shader = null
        paint.alpha = 255

        val formattedValue = String.format(Locale.US, "%.1f", value)

        paint.textSize = radius * 0.75f
        paint.typeface = ResourcesCompat.getFont(context, R.font.oswald_bold) ?: Typeface.DEFAULT_BOLD
        paint.color = Color.WHITE

        val valueBounds = Rect()
        paint.getTextBounds(formattedValue, 0, formattedValue.length, valueBounds)

        val valueY = cy + (valueBounds.height() / 2f) - valueBounds.bottom

        canvas.drawText(formattedValue, cx, valueY, paint)
    }

    fun updateValueSmoother(newValue: Float) {
        val diff = abs(newValue - value)
        val duration = (800 + diff * 12).toLong()
            .coerceIn(1200, 2200)

        ValueAnimator.ofFloat(value, newValue).apply {
            this.duration = duration
            interpolator = DecelerateInterpolator()
            addUpdateListener { value = it.animatedValue as Float }
            start()
        }
    }
}
