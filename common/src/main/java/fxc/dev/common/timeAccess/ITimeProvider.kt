package fxc.dev.common.timeAccess

interface ITimeProvider {
    fun currentTimeMillis(): Long
}
