package com.example.ui

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import com.example.model.DeviceFormFactor
import com.example.model.UiModePreference
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DeviceUtils {

    fun isAndroidTvDevice(context: Context): Boolean {
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val isTvMode = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
        val hasLeanback = context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
        return isTvMode || hasLeanback
    }

    fun isTabletDevice(context: Context): Boolean {
        if (isAndroidTvDevice(context)) return false
        val smallestWidthDp = context.resources.configuration.smallestScreenWidthDp
        return smallestWidthDp >= 600
    }

    fun resolveDeviceFormFactor(
        context: Context,
        preference: UiModePreference,
    ): DeviceFormFactor {
        return when (preference) {
            UiModePreference.TV -> DeviceFormFactor.TV
            UiModePreference.TABLET -> DeviceFormFactor.TABLET
            UiModePreference.PHONE -> DeviceFormFactor.PHONE
            UiModePreference.AUTO -> when {
                isAndroidTvDevice(context) -> DeviceFormFactor.TV
                isTabletDevice(context) -> DeviceFormFactor.TABLET
                else -> DeviceFormFactor.PHONE
            }
        }
    }

    fun shouldUseTvUi(context: Context, preference: UiModePreference): Boolean {
        return resolveDeviceFormFactor(context, preference) == DeviceFormFactor.TV
    }

    fun formatCacheTimestampTr(timestampMillis: Long?): String {
        if (timestampMillis == null || timestampMillis <= 0L) {
            return "Henüz önbellek oluşturulmadı"
        }
        val elapsedMinutes = ((System.currentTimeMillis() - timestampMillis) / 60_000L).coerceAtLeast(0L)
        val relative = when {
            elapsedMinutes < 1L -> "Az önce güncellendi"
            elapsedMinutes < 60L -> "$elapsedMinutes dakika önce güncellendi"
            elapsedMinutes < 24 * 60L -> "${elapsedMinutes / 60L} saat önce güncellendi"
            else -> "${elapsedMinutes / (24 * 60L)} gün önce güncellendi"
        }
        val formattedDate = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.forLanguageTag("tr"))
            .format(Date(timestampMillis))
        return "$relative ($formattedDate)"
    }

    fun formatRemoteDateTr(rawDate: String?): String? {
        if (rawDate.isNullOrBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "EEE, dd MMM yyyy HH:mm:ss zzz",
        )
        for (pattern in patterns) {
            try {
                val parser = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = java.util.TimeZone.getTimeZone("UTC")
                }
                val parsed = parser.parse(rawDate.trim()) ?: continue
                return SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.forLanguageTag("tr"))
                    .format(parsed)
            } catch (_: Exception) {
                // Try next format
            }
        }
        return rawDate
    }
}
