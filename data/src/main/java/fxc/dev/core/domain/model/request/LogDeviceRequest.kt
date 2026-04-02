package fxc.dev.core.domain.model.request

import fxc.dev.data.BuildConfig

data class LogDeviceRequest(
    val deviceID: String,
    val appID: String,
    val controllerKey: List<String>,
    val purchaseType: String,
    val countryOrRegion: String,
    val timeZone: String,
    val platform: String = "android",
    val isDeviceIdDev: Boolean = BuildConfig.DEBUG
)

