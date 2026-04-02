package fxc.dev.app.widgets

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.toColorInt
import fxc.dev.app.R
import fxc.dev.app.ui.metal.MetalState
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class MagneticGaugeView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var maxValue = 100f
    var currentValue = MetalState.score.value.toFloat()
        set(value) {
            field = value.coerceIn(0f, maxValue)
            invalidate()
        }

    private var centerX = 0f
    private var centerY = 0f
    private var radiusX = 0f
    private var radiusY = 0f

    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val innerSectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#989897".toColorInt()
        textAlign = Paint.Align.CENTER
        // Mặc định ban đầu, sẽ được override bên dưới
        typeface = Typeface.DEFAULT_BOLD
    }

    private val needlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
        setShadowLayer(6f, 0f, 3f, "#80000000".toColorInt())
    }

    private val hubBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }

    private val hubBackgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#262626".toColorInt()
        style = Paint.Style.FILL
    }

    private val hubInnerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#B8860B".toColorInt()
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }

    // Paint cho số ở giữa Hub
    private val valueTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }

    // --- COLORS ---
    private val mainColors = intArrayOf(
        "#78BF4A".toColorInt(),
        "#FEC431".toColorInt(),
        "#F36F32".toColorInt(),
        "#EB252F".toColorInt()
    )

    private val gradientPositions = floatArrayOf(0.251f, 0.442f, 0.561f, 0.751f)

    private val sectionColors = intArrayOf(
        "#A878BF4A".toColorInt(),
        "#A8FEC431".toColorInt(),
        "#A8F36F32".toColorInt(),
        "#A8EB252F".toColorInt()
    )

    val colorStartEnd = "#FBBD42".toColorInt() // Màu ngoài cùng
    val colorMidOut = "#FCCD6D".toColorInt()   // Màu lớp thứ 2 (55%)
    val colorMidIn = "#FDDD9C".toColorInt()    // Màu lớp trong (22% và 10%)

    val goldenColors = intArrayOf(
        colorStartEnd,
        colorMidOut,
        colorMidIn,
        colorMidIn,
        colorMidOut,
        colorStartEnd
    )

    val goldenPositions = floatArrayOf(
        0.0f,   // Bắt đầu
        0.2f,   // Khoảng 20%
        0.45f,  // Gần giữa
        0.55f,  // Qua giữa một chút
        0.8f,   // Khoảng 80%
        1.0f    // Kết thúc
    )

    init {
        try {
            val poppinsFont = ResourcesCompat.getFont(context, R.font.poppins)
            if (poppinsFont != null) {
                textPaint.typeface = poppinsFont
            }
            val oswaldFont = ResourcesCompat.getFont(context, R.font.oswald_bold)

            if (oswaldFont != null) {
                valueTextPaint.typeface = oswaldFont
            } else {
                valueTextPaint.typeface = poppinsFont ?: Typeface.DEFAULT_BOLD
            }
        } catch (_: Exception) {
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            valueTextPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }


    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        centerX = w / 2f
        centerY = h * 0.80f
        val safeRadiusX = (w / 2f) * 0.75f
        val availableHeight = centerY * 0.90f
        radiusX = safeRadiusX
        radiusY = min(radiusX * 0.95f, availableHeight)
    }


    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        drawInnerSections(canvas)
        drawGradientArc(canvas)
        drawTicks(canvas)
        drawLabels(canvas)
        drawNeedle(canvas)
        drawCenterHub(canvas)
    }

    private fun drawInnerSections(canvas: Canvas) {
        val rX = radiusX * 0.94f
        val rY = radiusY * 0.94f
        val rect = RectF(centerX - rX, centerY - rY, centerX + rX, centerY + rY)

        val startAngle = 180f
        val sweepPerSection = 180f / sectionColors.size

        for (i in sectionColors.indices) {
            innerSectionPaint.color = sectionColors[i]
            canvas.drawArc(
                rect,
                startAngle + (i * sweepPerSection),
                sweepPerSection,
                true,
                innerSectionPaint
            )
        }
    }

    private fun drawGradientArc(canvas: Canvas) {
        val strokeWidth = radiusX * 0.14f
        arcPaint.strokeWidth = strokeWidth

        val rX = radiusX - (strokeWidth / 2)
        val rY = radiusY - (strokeWidth / 2)

        val sweepGradient = SweepGradient(centerX, centerY, mainColors, gradientPositions)
        val matrix = Matrix()
        matrix.setRotate(90f, centerX, centerY)
        sweepGradient.setLocalMatrix(matrix)

        arcPaint.shader = sweepGradient
        val rect = RectF(centerX - rX, centerY - rY, centerX + rX, centerY + rY)
        canvas.drawArc(rect, 180f, 180f, false, arcPaint)
    }

    private fun drawTicks(canvas: Canvas) {
        val outerScale = 0.86f
        val innerScale = 0.8f

        for (i in 0..20) {
            val value = i * 5
            val isMajorTick = (value % 10 == 0)

            val angleDeg = 180f + (value / maxValue * 180f)
            val angleRad = Math.toRadians(angleDeg.toDouble())

            if (isMajorTick) {
                tickPaint.strokeWidth = 3f
                tickPaint.color = "#99424242".toColorInt()
            } else {
                tickPaint.strokeWidth = 2f
                tickPaint.color = "#50424242".toColorInt()
            }

            val startX = centerX + (radiusX * innerScale) * cos(angleRad).toFloat()
            val startY = centerY + (radiusY * innerScale) * sin(angleRad).toFloat()
            val endX = centerX + (radiusX * outerScale) * cos(angleRad).toFloat()
            val endY = centerY + (radiusY * outerScale) * sin(angleRad).toFloat()

            canvas.drawLine(startX, startY, endX, endY, tickPaint)
        }
    }

    private fun drawLabels(canvas: Canvas) {
        val labelScale = 1.15f
        textPaint.textSize = radiusX * 0.1f

        for (i in 0..10) {
            val value = i * 10
            val angleDeg = 180f + (i * 18f)
            val angleRad = Math.toRadians(angleDeg.toDouble())

            val x = centerX + (radiusX * labelScale) * cos(angleRad).toFloat()
            val y = centerY + (radiusY * labelScale) * sin(angleRad).toFloat()

            val textOffset = (textPaint.descent() + textPaint.ascent()) / 2
            canvas.drawText(value.toString(), x, y - textOffset, textPaint)
        }
    }

    private fun drawNeedle(canvas: Canvas) {
        val angleDeg = 180f + (currentValue / maxValue * 180f)
        val angleRad = Math.toRadians(angleDeg.toDouble())

        val needleScale = 0.68f

        val tipX = centerX + (radiusX * needleScale) * cos(angleRad).toFloat()
        val tipY = centerY + (radiusY * needleScale) * sin(angleRad).toFloat()

        val needleBaseWidth = min(radiusX, radiusY) * 0.06f
        val path = Path()

        val baseRightX = centerX + (needleBaseWidth * cos(angleRad + Math.PI / 2)).toFloat()
        val baseRightY = centerY + (needleBaseWidth * sin(angleRad + Math.PI / 2)).toFloat()
        val baseLeftX = centerX + (needleBaseWidth * cos(angleRad - Math.PI / 2)).toFloat()
        val baseLeftY = centerY + (needleBaseWidth * sin(angleRad - Math.PI / 2)).toFloat()

        path.moveTo(tipX, tipY)
        path.lineTo(baseRightX, baseRightY)
        path.lineTo(baseLeftX, baseLeftY)
        path.close()

        canvas.drawPath(path, needlePaint)
    }

    private fun drawCenterHub(canvas: Canvas) {
        val hubRadius = min(radiusX, radiusY) * 0.28f

        val borderWidth = hubRadius * 0.15f
        hubBorderPaint.strokeWidth = borderWidth
        val borderShader = LinearGradient(
            centerX - hubRadius, centerY - hubRadius,
            centerX + hubRadius, centerY + hubRadius,
            intArrayOf(Color.GRAY, Color.WHITE, Color.LTGRAY, Color.GRAY),
            null,
            Shader.TileMode.MIRROR
        )
        hubBorderPaint.shader = borderShader
        canvas.drawCircle(centerX, centerY, hubRadius, hubBorderPaint)

        canvas.drawCircle(centerX, centerY, hubRadius - (borderWidth / 2), hubBackgroundPaint)

        val paddingFromBorder = 10f
        val goldenRingRadius = hubRadius - (borderWidth / 2) - paddingFromBorder

        val goldenGradient = LinearGradient(
            centerX, centerY - goldenRingRadius,
            centerX, centerY + goldenRingRadius,
            goldenColors,
            goldenPositions,
            Shader.TileMode.CLAMP
        )

        hubInnerRingPaint.shader = goldenGradient

        hubInnerRingPaint.alpha = 153

        canvas.drawCircle(centerX, centerY, goldenRingRadius, hubInnerRingPaint)

        valueTextPaint.textSize = hubRadius * 0.62f
        val textHeight = valueTextPaint.descent() - valueTextPaint.ascent()
        val textOffset = (textHeight / 2) - valueTextPaint.descent()

        canvas.drawText(
            String.format(Locale.US, "%.1f", currentValue),
            centerX,
            centerY + textOffset,
            valueTextPaint
        )
    }

    fun updateValueSmoother(newValue: Float) {
        val diff = abs(newValue - currentValue)
        val duration = (800 + diff * 12).toLong()
            .coerceIn(1200, 2200)

        ValueAnimator.ofFloat(currentValue, newValue).apply {
            this.duration = duration
            interpolator = DecelerateInterpolator()
            addUpdateListener { currentValue = it.animatedValue as Float }
            start()
        }
    }
}
