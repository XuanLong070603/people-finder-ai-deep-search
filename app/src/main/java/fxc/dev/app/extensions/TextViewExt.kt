package fxc.dev.app.extensions

import android.graphics.LinearGradient
import android.graphics.Shader
import android.widget.TextView
import androidx.core.graphics.toColorInt

enum class GradientDirection {
    VERTICAL, HORIZONTAL, DIAGONAL_LEFT_RIGHT, DIAGONAL_RIGHT_LEFT
}

fun TextView.setTextColorGradient(
    startColor: Int = "#00FFFFFF".toColorInt(),
    endColor: Int = "#00FFFFFF".toColorInt(),
    direction: GradientDirection = GradientDirection.VERTICAL
) {
    val width = paint.measureText(text.toString())
    val height = textSize

    val (x0, y0, x1, y1) = when (direction) {
        GradientDirection.VERTICAL -> listOf(0f, 0f, 0f, height)
        GradientDirection.HORIZONTAL -> listOf(0f, 0f, width, 0f)
        GradientDirection.DIAGONAL_LEFT_RIGHT -> listOf(0f, 0f, width, height)
        GradientDirection.DIAGONAL_RIGHT_LEFT -> listOf(width, 0f, 0f, height)
    }

    val shader = LinearGradient(
        x0, y0, x1, y1,
        intArrayOf(startColor, endColor),
        null,
        Shader.TileMode.CLAMP
    )

    paint.shader = shader
    invalidate()
}





