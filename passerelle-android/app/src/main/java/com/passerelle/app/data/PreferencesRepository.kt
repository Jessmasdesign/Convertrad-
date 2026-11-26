package com.passerelle.app.data

import android.content.Context

class PreferencesRepository(context: Context) {
    private val prefs = context.getSharedPreferences("passerelle_preferences", Context.MODE_PRIVATE)

    fun getTargetLanguage(): String = prefs.getString("target_language", "fr") ?: "fr"

    fun setTargetLanguage(language: String) {
        prefs.edit().putString("target_language", language).apply()
    }
}
