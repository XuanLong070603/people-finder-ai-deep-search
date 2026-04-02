package fxc.dev.core.domain.model.response

data class LogDeviceResponse(
    val message: String,
    val isExistedApp: Boolean,
    val purchaseType: String
)
