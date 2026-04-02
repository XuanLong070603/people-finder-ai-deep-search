package fxc.dev.core.domain.model.response

data class LogDeviceUsageResponse(
    val message: String,
    val countUsageScan: Int,
    val countUsageChat: Int
)
