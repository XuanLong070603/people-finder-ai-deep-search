package fxc.dev.app.utils

import android.content.Context
import android.os.Environment
import java.io.File

object FileUtils {
    fun getImageCacheDir(context: Context): String {
        val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.cacheDir
        val cachePath = File(baseDir, "cache")
        if (!cachePath.exists()) {
            cachePath.mkdirs()
        }
        return cachePath.absolutePath
    }
}
