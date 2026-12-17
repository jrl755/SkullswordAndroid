package com.jrl755.skullsword.data

import android.content.Context
import androidx.annotation.StringRes
import androidx.core.content.edit
import com.jrl755.skullsword.R

enum class ThemeMode(@get:StringRes val labelRes: Int) {
    SYSTEM(R.string.theme_system),
    DARK(R.string.theme_dark),
    LIGHT(R.string.theme_light),
}

class ThemePreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    fun load(): ThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, null) ?: return ThemeMode.SYSTEM
        return runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.SYSTEM)
    }

    fun save(mode: ThemeMode) {
        prefs.edit { putString(KEY_THEME_MODE, mode.name) }
    }

    companion object {
        private const val PREFS_NAME = "skullsword_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
    }
}
