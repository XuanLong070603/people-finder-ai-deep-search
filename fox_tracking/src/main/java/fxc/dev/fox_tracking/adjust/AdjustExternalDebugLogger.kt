package fxc.dev.fox_tracking.adjust

import com.adjust.sdk.ILogger
import com.adjust.sdk.LogLevel
import com.adjust.sdk.Logger
import fxc.dev.fox_tracking.logExternalRawTimber
import java.util.Locale

/**
 * DO NOT MODIFY this parser unless maintaining AndroidAdsDebugKit external logs.
 * It forwards only meaningful raw Adjust response lines; app-side logcat capture is not reliable.
 */
internal class AdjustExternalDebugLogger : ILogger {

    private val delegate = Logger()

    override fun setLogLevel(logLevel: LogLevel?, isProductionEnvironment: Boolean) {
        delegate.setLogLevel(logLevel, isProductionEnvironment)
    }

    override fun setLogLevelString(logLevelString: String?, isProductionEnvironment: Boolean) {
        delegate.setLogLevelString(logLevelString, isProductionEnvironment)
    }

    override fun verbose(message: String?, vararg parameters: Any?) {
        delegate.verbose(message, *parameters)
        logAdjustResponseTimber(message, parameters)
    }

    override fun debug(message: String?, vararg parameters: Any?) {
        delegate.debug(message, *parameters)
        logAdjustResponseTimber(message, parameters)
    }

    override fun info(message: String?, vararg parameters: Any?) {
        delegate.info(message, *parameters)
        logAdjustResponseTimber(message, parameters)
    }

    override fun warn(message: String?, vararg parameters: Any?) {
        delegate.warn(message, *parameters)
        logAdjustResponseTimber(message, parameters)
    }

    override fun warnInProduction(message: String?, vararg parameters: Any?) {
        delegate.warnInProduction(message, *parameters)
        logAdjustResponseTimber(message, parameters)
    }

    override fun error(message: String?, vararg parameters: Any?) {
        delegate.error(message, *parameters)
        logAdjustResponseTimber(message, parameters)
    }

    override fun Assert(message: String?, vararg parameters: Any?) {
        delegate.Assert(message, *parameters)
        logAdjustResponseTimber(message, parameters)
    }

    override fun lockLogLevel() {
        delegate.lockLogLevel()
    }

    private fun logAdjustResponseTimber(message: String?, parameters: Array<out Any?>) {
        val line = formatAdjustLogLine(message, parameters)
        if (line.isBlank()) return
        if (line.isAdjustDebugResponseLine()) {
            logExternalRawTimber("Adjust $line")
        }
    }

    private fun formatAdjustLogLine(message: String?, parameters: Array<out Any?>): String {
        if (message.isNullOrBlank()) return ""
        if (parameters.isEmpty()) return message
        return runCatching { String.format(Locale.US, message, *parameters) }
            .getOrElse { message }
    }

    private fun String.isAdjustDebugResponseLine(): Boolean {
        return contains("\"message\":\"Ad revenue tracked\"", ignoreCase = true) ||
                contains("\"purchase\"", ignoreCase = true) ||
                contains("\"message\":\"Event tracked", ignoreCase = true) ||
                contains("Response message: Event tracked", ignoreCase = true) ||
                isAdjustFailedResponseLine()
    }

    private fun String.isAdjustFailedResponseLine(): Boolean {
        return (contains("Response string:", ignoreCase = true) ||
                contains("Response message:", ignoreCase = true) ||
                contains("Event Failure", ignoreCase = true)) &&
                (contains("fail", ignoreCase = true) ||
                        contains("error", ignoreCase = true))
    }
}
