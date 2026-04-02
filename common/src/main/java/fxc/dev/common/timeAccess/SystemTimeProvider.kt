package fxc.dev.common.timeAccess

import timber.log.Timber

class SystemTimeProvider : ITimeProvider {
    override fun currentTimeMillis(): Long {
        val time = System.currentTimeMillis()
        Timber.v("SystemTimeProvider currentTime: $time")
        return time
    }
}
