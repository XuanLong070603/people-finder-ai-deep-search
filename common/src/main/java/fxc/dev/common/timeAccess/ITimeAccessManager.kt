package fxc.dev.common.timeAccess

import kotlinx.coroutines.flow.StateFlow

interface ITimeAccessManager {
    fun getExpireTimeMillis(): Long
    fun getRemainingTimeMillis(): Long
    fun hasActiveAccess(): Boolean
    fun extendAccess(days: Int)
    fun clearAccess()
    val accessFlow: StateFlow<Long>
}
