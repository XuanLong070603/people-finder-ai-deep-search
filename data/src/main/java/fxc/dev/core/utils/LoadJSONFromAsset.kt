package fxc.dev.core.utils

import android.content.Context
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import kotlin.also
import kotlin.io.use

fun Context.loadJSONFromAsset(jsonFile: String): String? {
    try {
        assets.open(jsonFile).use { `is` ->
            BufferedReader(InputStreamReader(`is`, "UTF-8")).use { reader ->
                val sb = kotlin.text.StringBuilder()
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    sb.append(line)
                }
                return sb.toString()
            }
        }
    } catch (ex: IOException) {
        ex.printStackTrace()
        return null
    }
}
