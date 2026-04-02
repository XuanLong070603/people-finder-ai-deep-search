package fxc.dev.app.utils

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import android.telephony.TelephonyManager
import androidx.appcompat.app.AlertDialog
import fxc.dev.app.BuildConfig
import fxc.dev.core.domain.model.request.LogDeviceRequest
import java.util.Locale
import java.util.TimeZone
import kotlin.text.isNotBlank
import kotlin.text.uppercase

object DeviceUtils {

    var countUsageScan = -1
        set(value) {
            if (value >= 0) {
                field = value
            }
        }

    var countUsageChat = -1
        set(value) {
            if (value >= 0) {
                field = value
            }
        }

    fun getLogDeviceRequest(
        context: Context,
        purchaseType: String
    ): LogDeviceRequest {
        return LogDeviceRequest(
            deviceID = getDeviceId(context),
            appID = BuildConfig.APPLICATION_ID,
            controllerKey = getControllerKeyScan(),
            purchaseType = purchaseType,
            countryOrRegion = getCountryOrRegionSafe(context),
            timeZone = TimeZone.getDefault().id,
        )
    }

    @SuppressLint("HardwareIds")
    fun getDeviceId(context: Context): String {
        return Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        )
    }

    @SuppressLint("MissingPermission")
    private fun getCountryFromTelephony(context: Context): String {
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        return tm?.networkCountryIso?.uppercase(Locale.US)
            ?: tm?.simCountryIso?.uppercase(Locale.US)
            ?: ""
    }

    fun getCountryOrRegionSafe(context: Context): String {
        val fromConfig = try {
            context.resources.configuration.locales[0].country
        } catch (_: Exception) {
            ""
        }

        if (fromConfig.isNotBlank()) return fromConfig

        val fromLocale = Locale.getDefault().country
        if (fromLocale.isNotBlank()) return fromLocale

        val fromTelephony = getCountryFromTelephony(context)
        if (fromTelephony.isNotBlank()) return fromTelephony

        return ""
    }

    fun getControllerKeyScan(): List<String> {
        return listOf(
            "/coins-identifier/scan-analyze-images",
            "/coins-identifier/detail",
            "/everything/analyze-images",
            "/chat-gpt/image-assistant",
         //   "/chat-gpt/coins-assistant",
            "/stamp/detection",
            "/stamp/detail"
        )
    }

    fun checkUsageScan(onNotAvailable: () -> Unit, onLimit: () -> Unit, onAvailable: () -> Unit) {
        if (countUsageScan == -1) {
            onNotAvailable()
        } else if (countUsageScan >= LIMIT_USAGE_SCAN) {
            onLimit()
        } else {
            onAvailable()
        }
    }

    fun checkUsageChat(
        onNotAvailable: () -> Unit,
        onLimit: () -> Unit,
        onAvailable: (Int) -> Unit
    ) {
        if (countUsageChat == -1) {
            onNotAvailable()
        } else if (countUsageChat >= LIMIT_USAGE_CHAT) {
            onLimit()
        } else {
            onAvailable(countUsageChat)
        }
    }

    fun incScan() {
        countUsageScan++
    }

    fun incChat() {
        countUsageChat++
    }

    fun showUsageDebugDialog(context: Context) {
        val scan = countUsageScan
        val chat = countUsageChat

        val message = buildString {
            append("📊 USAGE DEBUG INFO\n\n")

            append("Scan Usage:\n")
            append("• Current count: $scan\n")
            append("• Limit: ${LIMIT_USAGE_SCAN}\n")
            append(
                "• State: ${
                    when {
                        scan == -1 -> "NOT LOADED"
                        scan >= LIMIT_USAGE_SCAN -> "LIMIT REACHED"
                        else -> "AVAILABLE"
                    }
                }\n\n"
            )

            append("Chat Usage:\n")
            append("• Current count: $chat\n")
            append("• Limit: ${LIMIT_USAGE_CHAT}\n")
            append(
                "• State: ${
                    when {
                        chat == -1 -> "NOT LOADED"
                        chat >= LIMIT_USAGE_CHAT -> "LIMIT REACHED"
                        else -> "AVAILABLE"
                    }
                }\n\n"
            )

            append("Device ID: ${getDeviceId(context)}\n")
        }

        AlertDialog.Builder(context)
            .setTitle("Usage Counter Debug")
            .setMessage(message)
            .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    const val LIMIT_USAGE_SCAN = 6
    const val LIMIT_USAGE_CHAT = 4
}
