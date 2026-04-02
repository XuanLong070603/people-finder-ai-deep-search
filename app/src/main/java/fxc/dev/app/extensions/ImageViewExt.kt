package fxc.dev.app.extensions

import android.net.Uri
import android.widget.ImageView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import fxc.dev.app.R

fun ImageView.loadCircleImage(imageString: String?) {
    Glide.with(this)
        .load(imageString)
        .transition(DrawableTransitionOptions.withCrossFade())
        .circleCrop()
        .error(R.drawable.ic_circle_flag)
        .into(this)
}

fun ImageView.loadImage(imageString: String?) {
    Glide.with(this)
        .load(imageString)
        .transition(DrawableTransitionOptions.withCrossFade())
        .error(R.drawable.ic_circle_flag)
        .into(this)
}

fun ImageView.loadImageStamp(imageString: String?) {
    Glide.with(this)
        .load(imageString)
        .transition(DrawableTransitionOptions.withCrossFade())
        .error(R.drawable.img_default_stamp)
        .into(this)
}

fun ImageView.loadImagesSequentially(imageString1: String?) {
    val imageString2 = imageString1?.replace("180", "original")
    Glide.with(this)
        .load(imageString2)
        .thumbnail(
            Glide.with(this)
                .load(imageString1),
        )
        .transition(DrawableTransitionOptions.withCrossFade())
        .diskCacheStrategy(DiskCacheStrategy.NONE)
        .skipMemoryCache(true)
        .into(this)
}

fun ImageView.loadImageFlag(imageString: String?) {
    Glide.with(this)
        .load(imageString)
        .transition(DrawableTransitionOptions.withCrossFade())
        .transform(RoundedCorners(6))
        .error(R.drawable.ic_unknow_flag)
        .into(this)
}

fun ImageView.toggleImages(imageString1: String, imageString2: String) {
    var isImage1Visible = true

    safeClickListener {
        val imageUrl = if (isImage1Visible) imageString2 else imageString1

        Glide.with(this)
            .load(imageUrl)
            .transition(DrawableTransitionOptions.withCrossFade())
            .error(R.drawable.ic_circle_flag)
            .into(this)

        isImage1Visible = !isImage1Visible
    }
}

fun ImageView.loadCircleImage(uri: Uri) {
    Glide.with(this).load(uri).into(this)
}
