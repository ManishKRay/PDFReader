package com.example.ai

import com.example.data.SupportedLanguage
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Real Google ML Kit on-device neural translator.
 * Automatically downloads the compact target language model on first use and translates
 * PDF line blocks or passages offline without requiring Firebase initialization.
 */
object OnDeviceTranslator {

    private fun toMlKitCode(lang: SupportedLanguage): String = when (lang) {
        SupportedLanguage.HINDI -> TranslateLanguage.HINDI
        SupportedLanguage.MARATHI -> TranslateLanguage.MARATHI
        SupportedLanguage.TAMIL -> TranslateLanguage.TAMIL
        SupportedLanguage.TELUGU -> TranslateLanguage.TELUGU
        SupportedLanguage.BENGALI -> TranslateLanguage.BENGALI
        SupportedLanguage.GUJARATI -> TranslateLanguage.GUJARATI
        SupportedLanguage.SPANISH -> TranslateLanguage.SPANISH
        SupportedLanguage.FRENCH -> TranslateLanguage.FRENCH
        SupportedLanguage.GERMAN -> TranslateLanguage.GERMAN
        SupportedLanguage.ARABIC -> TranslateLanguage.ARABIC
        SupportedLanguage.JAPANESE -> TranslateLanguage.JAPANESE
        SupportedLanguage.ENGLISH -> TranslateLanguage.ENGLISH
    }

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { exc ->
            if (cont.isActive) cont.resumeWithException(exc)
        }
        addOnCanceledListener {
            if (cont.isActive) cont.cancel()
        }
    }

    private suspend fun prepareTranslator(targetLang: SupportedLanguage): Translator {
        val targetCode = toMlKitCode(targetLang)
        val sourceCode = if (targetCode == TranslateLanguage.ENGLISH) {
            TranslateLanguage.HINDI
        } else {
            TranslateLanguage.ENGLISH
        }
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceCode)
            .setTargetLanguage(targetCode)
            .build()
        val translator = Translation.getClient(options)
        val conditions = DownloadConditions.Builder().build()
        translator.downloadModelIfNeeded(conditions).awaitResult()
        return translator
    }

    suspend fun translateBlocks(
        blocks: List<Pair<Int, String>>,
        targetLang: SupportedLanguage
    ): Map<Int, String> = withContext(Dispatchers.IO) {
        if (blocks.isEmpty()) return@withContext emptyMap()
        if (targetLang == SupportedLanguage.ENGLISH) {
            return@withContext blocks.toMap()
        }
        val translator = prepareTranslator(targetLang)
        try {
            val translated = LinkedHashMap<Int, String>(blocks.size)
            for ((id, rawText) in blocks) {
                val trimmed = rawText.trim()
                if (trimmed.isEmpty()) continue
                val out = translator.translate(trimmed).awaitResult().trim()
                if (out.isNotEmpty()) {
                    translated[id] = out
                }
            }
            translated
        } finally {
            translator.close()
        }
    }

    suspend fun translateText(
        text: String,
        targetLang: SupportedLanguage
    ): String = withContext(Dispatchers.IO) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return@withContext ""
        if (targetLang == SupportedLanguage.ENGLISH) return@withContext cleaned
        val translator = prepareTranslator(targetLang)
        try {
            val paragraphs = cleaned.split(Regex("\\n{2,}"))
            val result = StringBuilder()
            for ((index, para) in paragraphs.withIndex()) {
                val p = para.trim()
                if (p.isEmpty()) continue
                val tr = translator.translate(p).awaitResult().trim()
                if (index > 0 && result.isNotEmpty()) result.append("\n\n")
                result.append(tr.ifEmpty { p })
            }
            result.toString()
        } finally {
            translator.close()
        }
    }
}
