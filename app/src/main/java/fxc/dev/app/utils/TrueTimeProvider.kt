package fxc.dev.app.utils

import com.instacart.library.truetime.TrueTime
import fxc.dev.common.timeAccess.ITimeProvider
import timber.log.Timber

class TrueTimeProvider : ITimeProvider {
    override fun currentTimeMillis(): Long {
        return try {
            if (TrueTime.isInitialized()) {
                TrueTime.now().time
            } else {
                Timber.w("TrueTime not initialized, fallback to System time")
                System.currentTimeMillis()
            }
        } catch (e: Exception) {
            Timber.e(e, "TrueTime error — fallback to system time")
            System.currentTimeMillis()
        }
    }
}
