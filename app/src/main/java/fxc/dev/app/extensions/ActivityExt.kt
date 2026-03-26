package fxc.dev.app.extensions

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.TextView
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
    val inflater = this.layoutInflater

    @SuppressLint("InflateParams")
    val view = inflater.inflate(R.layout.dialog_confirm, null)
    val tvMsg = view.findViewById<TextView>(R.id.tv_content_mess)
    val btnYes = view.findViewById<Button>(R.id.btnYes)
    val btnNo = view.findViewById<Button>(R.id.btnNo)
    tvMsg.text = HtmlCompat.fromHtml(message, HtmlCompat.FROM_HTML_MODE_LEGACY)
    val builder = AlertDialog.Builder(this).setView(view).setCancelable(false)
    val dialog = builder.show()
    btnYes.safeClickListener {
        dialog.cancel()
        listenerYes.invoke()
    }
    btnNo.safeClickListener {
        dialog.cancel()
        listenerNo.invoke()
    }
    return dialog
}

fun Activity.fadeStartActivity(intent: Intent){
    val options = ActivityOptionsCompat.makeCustomAnimation(
        this,
        R.anim.fade_in,
        R.anim.fade_out
    )
    startActivity(intent, options.toBundle())
}

