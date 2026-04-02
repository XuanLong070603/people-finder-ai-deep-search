package fxc.dev.common.timeAccess

import android.app.Application
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber
import java.util.concurrent.TimeUnit

class TimeAccessManager private constructor(
    private val application: Application,
    private val timeProvider: ITimeProvider
) : ITimeAccessManager {

    private val prefs = application.getSharedPreferences("time_access_prefs", Context.MODE_PRIVATE)
    private val _accessFlow = MutableStateFlow(getExpireTimeMillis())
    override val accessFlow = _accessFlow.asStateFlow()

    private fun now(): Long = timeProvider.currentTimeMillis()

    override fun getExpireTimeMillis(): Long = prefs.getLong(EXPIRE_TIME_KEY, 0L)

    override fun getRemainingTimeMillis(): Long {
        val remaining = getExpireTimeMillis() - now()
        Timber.d("🧭 getRemainingTimeMillis() = ${formatMillis(remaining)}")
        return remaining.coerceAtLeast(0L)
    }

    override fun hasActiveAccess(): Boolean {
        val active = getRemainingTimeMillis() > 0
        Timber.d("🔍 hasActiveAccess() = $active")
        return active
    }

    override fun extendAccess(days: Int) {
        val current = now()
        val currentExpire = getExpireTimeMillis()
        val baseTime = if (currentExpire > current) currentExpire else current
        val newExpire = baseTime + TimeUnit.DAYS.toMillis(days.toLong())
        prefs.edit().putLong(EXPIRE_TIME_KEY, newExpire).apply()
        _accessFlow.value = newExpire
        increasePurchaseCount(days)
        Timber.d(
            "✅ Access extended by $days days. New expire: $newExpire | Remaining=${
                formatMillis(
                    newExpire - now()
                )
            } | Total purchases = ${getTotalPurchases()}"
        )
    }

    fun extendAccessForMinutes(minutes: Int) {
        val current = now()
        val currentExpire = getExpireTimeMillis()
        val baseTime = if (currentExpire > current) currentExpire else current
        val newExpire = baseTime + TimeUnit.MINUTES.toMillis(minutes.toLong())
        prefs.edit().putLong(EXPIRE_TIME_KEY, newExpire).apply()
        _accessFlow.value = newExpire
        Timber.d(
            "⏰ Access extended by $minutes minutes. New expire: $newExpire | Remaining=${
                formatMillis(
                    newExpire - now()
                )
            }"
        )
    }

    fun getTotalPurchases(): Int {
        return prefs.getInt(PURCHASE_COUNT_KEY, 0)
    }

    private fun increasePurchaseCount(times: Int) {
        val current = getTotalPurchases()
        prefs.edit().putInt(PURCHASE_COUNT_KEY, current + times).apply()
    }

    override fun clearAccess() {
        prefs.edit().remove(EXPIRE_TIME_KEY).remove(PURCHASE_COUNT_KEY).apply()
        _accessFlow.value = 0L
        Timber.d("🧹 Access cleared.")
    }

    private fun formatMillis(ms: Long): String {
        val positive = ms.coerceAtLeast(0)
        val days = TimeUnit.MILLISECONDS.toDays(positive)
        val hours = TimeUnit.MILLISECONDS.toHours(positive) % 24
        val minutes = TimeUnit.MILLISECONDS.toMinutes(positive) % 60
        val seconds = TimeUnit.MILLISECONDS.toSeconds(positive) % 60
        return "${days}d ${hours}h ${minutes}m ${seconds}s"
    }

    companion object {
        private const val EXPIRE_TIME_KEY = "access_expire_time"
        private const val PURCHASE_COUNT_KEY = "purchase_count"

        @Volatile
        private var instance: TimeAccessManager? = null

        val INSTANCE: TimeAccessManager
            get() = instance
                ?: throw IllegalStateException("TimeAccessManager not initialized. Make sure TimeAccessInitializer is registered.")

        fun initialize(application: Application, timeProvider: ITimeProvider): TimeAccessManager {
            return instance ?: synchronized(this) {
                instance ?: TimeAccessManager(application, timeProvider).also { instance = it }
            }
        }
    }

}




