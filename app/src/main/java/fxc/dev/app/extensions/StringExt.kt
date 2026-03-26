package fxc.dev.app.extensions

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody

fun String.toTextRequestBody(): RequestBody =
    this.toRequestBody("text/plain".toMediaType())
