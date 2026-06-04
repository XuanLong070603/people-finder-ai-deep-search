package fxc.dev.app.extensions

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityOptionsCompat
import androidx.core.text.HtmlCompat
import fxc.dev.app.R

fun Activity.hideKeyboard() {
    val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    val view = currentFocus ?: View(this)
    imm?.hideSoftInputFromWindow(view.windowToken, 0)
}

fun Activity.showMessageConfirm(
    message: String,
    listenerYes: () -> Unit = {},
    listenerNo: () -> Unit = {},
): AlertDialog {
    return AlertDialog.Builder(this)
        .setMessage(HtmlCompat.fromHtml(message, HtmlCompat.FROM_HTML_MODE_LEGACY))
        .setPositiveButton(R.string.confirm) { dialog, _ ->
            listenerYes.invoke()
            dialog.dismiss()
        }
        .setNegativeButton(R.string.cancel) { dialog, _ ->
            listenerNo.invoke()
            dialog.dismiss()
        }
        .setCancelable(false)
        .show()
}

fun Activity.fadeStartActivity(intent: Intent){
    val options = ActivityOptionsCompat.makeCustomAnimation(
        this,
        R.anim.fade_in,
        R.anim.fade_out
    )
    startActivity(intent, options.toBundle())
}
