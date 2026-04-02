package fxc.dev.common.timeAccess

import android.app.Application
import android.content.Context
import androidx.startup.Initializer
import timber.log.Timber

class TimeAccessInitializer : Initializer<ITimeAccessManager> {
    override fun create(context: Context): ITimeAccessManager {
        val defaultProvider = SystemTimeProvider()
        return TimeAccessManager.initialize(context as Application, defaultProvider).apply {
            Timber.tag("Initializer").d("TimeAccessManager initialized successfully!")
        }
    }

    override fun dependencies(): MutableList<Class<out Initializer<*>>> = mutableListOf()
}
