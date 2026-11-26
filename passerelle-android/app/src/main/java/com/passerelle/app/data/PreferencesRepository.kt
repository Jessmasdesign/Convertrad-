package com.passerelle.app.data

import android.content.Context

class PreferencesRepository(context: Context) {
    private val prefs = context.getSharedPreferences(
        "passerelle_preferences",
        Context.MODE_PRIVATE
    )

    fun getTargetLanguage(): String =
        prefs.getString("target_language", "fr") ?: "fr"

    fun setTargetLanguage(language: String) {
        prefs.edit().putString("target_language", language).apply()
    }

    fun getSelectedCurrency(): String =
        prefs.getString("selected_currency", "CDF") ?: "CDF"

    fun setSelectedCurrency(currency: String) {
        prefs.edit().putString("selected_currency", currency).apply()
    }

    fun getUsdToCdfRate(): Double =
        prefs.getString("usd_cdf_rate", null)?.toDoubleOrNull()
            ?: DEFAULT_USD_CDF_RATE

    fun saveUsdToCdfRate(rate: Double) {
        prefs.edit().putString("usd_cdf_rate", rate.toString()).apply()
    }

    fun resetUsdToCdfRate() {
        prefs.edit().remove("usd_cdf_rate").apply()
    }

    companion object {
        // Taux de départ indicatif : le client peut le modifier.
        const val DEFAULT_USD_CDF_RATE = 2850.0
    }
}
