package com.example.data

import android.content.Context
import android.os.Build
import java.util.UUID

object AuraLocalPrefs {
    private const val PREFS_NAME = "auraflow_local_prefs"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_SAVED_LOGIN = "saved_login_enabled"
    private const val KEY_DATA_SAVER = "data_saver"
    private const val KEY_SESSION_ID = "device_session_id"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getThemeMode(context: Context): String =
        prefs(context).getString(KEY_THEME_MODE, "dark") ?: "dark"

    fun setThemeMode(context: Context, mode: String) {
        prefs(context).edit().putString(KEY_THEME_MODE, if (mode == "light") "light" else "dark").apply()
    }

    fun isSavedLoginEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SAVED_LOGIN, true)

    fun setSavedLoginEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SAVED_LOGIN, enabled).apply()
    }

    fun isDataSaverEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DATA_SAVER, false)

    fun setDataSaverEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_DATA_SAVER, enabled).apply()
    }

    fun getOrCreateSessionId(context: Context): String {
        val p = prefs(context)
        val existing = p.getString(KEY_SESSION_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val created = "dev_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        p.edit().putString(KEY_SESSION_ID, created).apply()
        return created
    }

    fun currentDeviceLabel(): String =
        formatDeviceLabel(Build.MANUFACTURER, Build.MODEL)

    internal fun formatDeviceLabel(manufacturer: String?, model: String?): String {
        val cleanManufacturer = manufacturer.orEmpty().trim().replaceFirstChar { it.uppercase() }
        val cleanModel = model.orEmpty().trim()
        val combined = when {
            cleanModel.isBlank() -> cleanManufacturer
            cleanManufacturer.isBlank() -> cleanModel
            cleanModel.startsWith(cleanManufacturer, ignoreCase = true) -> cleanModel
            else -> "$cleanManufacturer $cleanModel"
        }
        return combined.trim().ifBlank { "Android Device" }.take(80)
    }
}
