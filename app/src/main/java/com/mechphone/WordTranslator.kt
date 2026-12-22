package com.mechphone

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions

class WordTranslator {
    private val translators = mutableMapOf<String, Translator>()

    private fun languageCode(language: String): String? = when (language) {
        "HI" -> TranslateLanguage.HINDI
        "RU" -> TranslateLanguage.RUSSIAN
        "AR" -> TranslateLanguage.ARABIC
        "JA" -> TranslateLanguage.JAPANESE
        else -> null
    }

    fun translate(word: String, language: String, onComplete: (String) -> Unit) {
        val target = languageCode(language)
        if (target == null || word.isBlank()) {
            onComplete(word)
            return
        }

        val translator = translators.getOrPut(target) {
            val options = TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.ENGLISH)
                .setTargetLanguage(target)
                .build()
            Translation.getClient(options)
        }

        translator.downloadModelIfNeeded(DownloadConditions.Builder().build())
            .addOnSuccessListener {
                translator.translate(word)
                    .addOnSuccessListener { translated -> onComplete(translated) }
                    .addOnFailureListener { onComplete(word) }
            }
            .addOnFailureListener { onComplete(word) }
    }

    fun close() {
        translators.values.forEach { it.close() }
        translators.clear()
    }
}
