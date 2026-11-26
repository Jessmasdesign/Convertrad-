package com.passerelle.app.translate

import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.languageid.LanguageIdentificationOptions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.tasks.await

object OnDeviceTranslator {
    private val identifier = LanguageIdentification.getClient(
        LanguageIdentificationOptions.Builder().setConfidenceThreshold(0.5f).build()
    )

    suspend fun translateIfNeeded(text: String, targetLanguage: String): String? {
        if (text.isBlank()) return null
        val detected = identifier.identifyLanguage(text).await()
        if (detected == "und" || detected == targetLanguage) return null
        val source = TranslateLanguage.fromLanguageTag(detected) ?: return null
        val target = TranslateLanguage.fromLanguageTag(targetLanguage) ?: return null
        val translator = Translation.getClient(
            TranslatorOptions.Builder()
                .setSourceLanguage(source)
                .setTargetLanguage(target)
                .build()
        )
        return try {
            translator.downloadModelIfNeeded().await()
            translator.translate(text).await()
        } finally {
            translator.close()
        }
    }
}
