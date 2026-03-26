package fxc.dev.app.extensions

import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet

fun ConstraintLayout.setConstraint(
    viewId: Int,
    targetViewId: Int = ConstraintLayout.LayoutParams.PARENT_ID,
    startToStart: Boolean = false,
    startToEnd: Boolean = false,
    endToStart: Boolean = false,
    endToEnd: Boolean = false,
    topToTop: Boolean = false,
    topToBottom: Boolean = false,
    bottomToTop: Boolean = false,
    bottomToBottom: Boolean = false
) {
    val constraintSet = ConstraintSet()
    constraintSet.clone(this)

    if (startToStart) {
        constraintSet.connect(viewId, ConstraintSet.START, targetViewId, ConstraintSet.START)
    }
    if (startToEnd) {
        constraintSet.connect(viewId, ConstraintSet.START, targetViewId, ConstraintSet.END)
    }
    if (endToStart) {
        constraintSet.connect(viewId, ConstraintSet.END, targetViewId, ConstraintSet.START)
    }
    if (endToEnd) {
        constraintSet.connect(viewId, ConstraintSet.END, targetViewId, ConstraintSet.END)
    }
    if (topToTop) {
        constraintSet.connect(viewId, ConstraintSet.TOP, targetViewId, ConstraintSet.TOP)
    }
    if (topToBottom) {
        constraintSet.connect(viewId, ConstraintSet.TOP, targetViewId, ConstraintSet.BOTTOM)
    }
    if (bottomToTop) {
        constraintSet.connect(viewId, ConstraintSet.BOTTOM, targetViewId, ConstraintSet.TOP)
    }
    if (bottomToBottom) {
        constraintSet.connect(viewId, ConstraintSet.BOTTOM, targetViewId, ConstraintSet.BOTTOM)
    }

    constraintSet.applyTo(this)
}

fun ConstraintLayout.clearConstraints(viewId: Int, anchors: List<Int> = listOf()) {
    val constraintSet = ConstraintSet()
    constraintSet.clone(this)

    if (anchors.isEmpty()) {
        constraintSet.clear(viewId)
    } else {
        for (anchor in anchors) {
            constraintSet.clear(viewId, anchor)
        }
    }

    constraintSet.applyTo(this)
}