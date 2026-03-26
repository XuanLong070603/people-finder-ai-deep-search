package fxc.dev.app.extensions

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.TranslateAnimation
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.isVisible
import androidx.transition.Slide
import androidx.transition.TransitionManager
import androidx.viewbinding.ViewBinding
import com.google.android.material.snackbar.Snackbar
import fxc.dev.app.databinding.SnackBarAddCoinBinding

/**
 * Visible an view.
 */
fun View.visible() {
    visibility = View.VISIBLE
}

/**
 * Gone an view.
 */
fun View.gone() {
    visibility = View.GONE
}

/**
 * Invisible an view.
 */
fun View.invisible() {
    visibility = View.INVISIBLE
}

/**
 * This function to click view for safe
 */
fun View.safeClickListener(interval: Long = 1000, onSafeClick: (View) -> Unit) {
    val lastClickTime = 0L

    setOnClickListener { view ->
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastClickTime >= interval) {
            onSafeClick(view)
        }
    }
}


/**
 * Transition a [ViewGroup] from left.
 */
fun ViewGroup.slideFromLeft() {
    val enterTransition = Slide(Gravity.START)
    TransitionManager.beginDelayedTransition(this, enterTransition)
}

/**
 * Transition a [ViewGroup] from right.
 */
fun ViewGroup.slideFromRight() {
    val enterTransition = Slide(Gravity.END)
    TransitionManager.beginDelayedTransition(this, enterTransition)
}

fun ViewGroup.slideUp(duration: Long = 300) {
    visible()
    val animate = TranslateAnimation(0F, 0F, height.toFloat(), 0F)
    animate.duration = duration
    animate.fillAfter = true
    startAnimation(animate)
}

fun ViewGroup.slideDown(duration: Long = 300) {
    val animate = TranslateAnimation(0F, 0F, 0F, height.toFloat())
    animate.duration = duration
    animate.fillAfter = true
    startAnimation(animate)
    gone()
}

fun ViewGroup.fadeIn(duration: Long = 300, completion: () -> Unit) {
    animate()
        .alpha(1.0F)
        .setDuration(duration)
        .setListener(object : AnimatorListenerAdapter() {
            override fun onAnimationStart(animation: Animator) {
                super.onAnimationStart(animation)
                completion()
            }
        })
}

fun ViewGroup.fadeOut(duration: Long = 300, completion: () -> Unit) {
    animate()
        .alpha(0.0F)
        .setDuration(duration)
        .setListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                super.onAnimationEnd(animation)
                completion()
            }
        })
}

/**
 * Rotation a [View].
 */
fun View.rotation(degree: Float) {
    val f = this.rotation
    val animator = ObjectAnimator.ofFloat(this, "rotation", f, degree)
    animator.start()
}

fun View.hideSoftKeyboard() {
    val inputMethodManager =
        context.getSystemService(Activity.INPUT_METHOD_SERVICE) as InputMethodManager
    inputMethodManager.hideSoftInputFromWindow(this.windowToken, 0)
}

@SuppressLint("ClickableViewAccessibility")
fun View.touchHideKeyboard(isClearFocus: Boolean = true) {
    // Set up touch listener for non-text box views to hide keyboard.
    if (this !is EditText || !this.isFocusable) {
        this.setOnTouchListener { _, _ ->
            this.hideKeyboard()
            if (isClearFocus) {
                this.clearFocus()
            }
            false
        }
    }
    if (this is ViewGroup) {
        for (i in 0 until this.childCount) {
            this.getChildAt(i)
            val innerView = this.getChildAt(i)
            innerView.touchHideKeyboard()
        }
    }
}

fun View.hideKeyboard() =
    (context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager)?.apply {
        hideSoftInputFromWindow(this@hideKeyboard.windowToken, 0)
    }

fun View.clickable() {
    isClickable = true
}

fun View.nonClickable() {
    isClickable = false
}

fun View.setMargin(
    left: Int = 0,
    top: Int = 0,
    right: Int = 0,
    bottom: Int = 0
) {
    val params = this.layoutParams as? ViewGroup.MarginLayoutParams
    params?.setMargins(left, top, right, bottom)
    this.layoutParams = params
}

fun View.setConstraintDimensionRatio(ratio: String) {
    val params = this.layoutParams as? ConstraintLayout.LayoutParams
    params?.dimensionRatio = ratio
    this.layoutParams = params
}

fun View.animateShow() {
    if (isVisible) return

    alpha = 0f
    scaleX = 0.95f
    scaleY = 0.95f
    visible()

    animate()
        .alpha(1f)
        .scaleX(1f)
        .scaleY(1f)
        .setDuration(140)
        .start()
}

fun View.animateHide() {
    if (visibility != View.VISIBLE) return

    animate()
        .alpha(0f)
        .scaleX(0.95f)
        .scaleY(0.95f)
        .setDuration(120)
        .withEndAction {
            gone()
            alpha = 1f
            scaleX = 1f
            scaleY = 1f
        }
        .start()
}

fun View.animateFadeUp() {
    if (isVisible) return

    post {
        translationY = 24f
        alpha = 0f
        visible()

        animate()
            .translationY(0f)
            .alpha(1f)
            .setDuration(350)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }
}

enum class MarginSide {
    LEFT, TOP, RIGHT, BOTTOM
}

fun View.animateMargin(
    side: MarginSide,
    to: Int,
    duration: Long = 300
) {
    val params = layoutParams as? ViewGroup.MarginLayoutParams ?: return

    val from = when (side) {
        MarginSide.LEFT -> params.leftMargin
        MarginSide.TOP -> params.topMargin
        MarginSide.RIGHT -> params.rightMargin
        MarginSide.BOTTOM -> params.bottomMargin
    }

    ValueAnimator.ofInt(from, to).apply {
        this.duration = duration
        interpolator = DecelerateInterpolator()

        addUpdateListener { animator ->
            val value = animator.animatedValue as Int

            when (side) {
                MarginSide.LEFT -> params.leftMargin = value
                MarginSide.TOP -> params.topMargin = value
                MarginSide.RIGHT -> params.rightMargin = value
                MarginSide.BOTTOM -> params.bottomMargin = value
            }

            layoutParams = params
        }
        start()
    }
}

fun View.animatePremiumFlash() {
    animate().cancel()

    animate()
        .scaleX(1.04f)
        .scaleY(1.04f)
        .translationZ(20f)
        .setDuration(120)
        .withEndAction {
            animate()
                .scaleX(1f)
                .scaleY(1f)
                .translationZ(0f)
                .setDuration(300)
                .start()
        }
        .start()
}

fun View.showAddCoinSnackBar(duration: Int = Snackbar.LENGTH_LONG) {
    val snackBar = Snackbar.make(this, "", duration)
    val binding = SnackBarAddCoinBinding.inflate(LayoutInflater.from(context))

    val snackBarView = snackBar.view
    snackBarView.setBackgroundColor(Color.TRANSPARENT)

    val snackBarLayout = (snackBarView as ViewGroup).getChildAt(0) as ViewGroup

    snackBarLayout.removeAllViews()

    snackBarLayout.layoutParams = (snackBarLayout.layoutParams as FrameLayout.LayoutParams).apply {
        width = FrameLayout.LayoutParams.MATCH_PARENT
        height = FrameLayout.LayoutParams.WRAP_CONTENT
        gravity = Gravity.BOTTOM
    }

    binding.root.layoutParams = FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT,
        FrameLayout.LayoutParams.WRAP_CONTENT
    ).apply {
        gravity = Gravity.CENTER_HORIZONTAL
        bottomMargin = 80.dpToPx(context)
    }

    binding.btnClose.setOnClickListener { snackBar.dismiss() }

    snackBarLayout.addView(binding.root)

    snackBar.show()
}









