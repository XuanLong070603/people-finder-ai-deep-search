package fxc.dev.core.domain.model.request

data class UpdateDeviceAppRequest(
    val appID: String,
    val purchaseType: String,
    val packageAmount: Double
)
