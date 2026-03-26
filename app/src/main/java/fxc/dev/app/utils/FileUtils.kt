package fxc.dev.app.utils

import android.content.Context
import android.os.Environment
import java.io.File

object FileUtils {
    fun getImageCacheDir(context: Context): String {
        val file: File? = if (Environment.MEDIA_MOUNTED == Environment.getExternalStorageState()) {
            context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        } else {
            context.cacheDir
        }
        val path = file!!.path + "/cache"
        val cachePath = File(path)
        if (!cachePath.exists()) cachePath.mkdir()
        return path
    }
}
