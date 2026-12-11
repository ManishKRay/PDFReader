package com.example.engine

import android.util.Log
import com.example.data.SupportedLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class OnlineDictionaryResult(
    val word: String,
    val partOfSpeech: String,
    val englishMeaning: String,
    val translatedMeaning: String,
    val exampleSentence: String = ""
)

/**
 * Real online internet dictionary engine combining:
 * 1. Free Dictionary API (https://api.dictionaryapi.dev) for English definitions, part of speech & examples.
 * 2. MyMemory Translation API (https://api.mymemory.translated.net) for accurate Hindi / target-language meanings.
 */
object OnlineDictionaryEngine {
    private const val TAG = "OnlineDictionaryEngine"
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 10_000

    suspend fun lookupOnline(
        rawWord: String,
        targetLanguage: SupportedLanguage
    ): OnlineDictionaryResult? = withContext(Dispatchers.IO) {
        val cleaned = rawWord.trim().replace(Regex("[^a-zA-Z'-]"), "").trim('\'', '-')
        if (cleaned.length < 2) return@withContext null
        val displayWord = cleaned.replaceFirstChar { it.uppercase() }

        coroutineScope {
            val dictDeferred = async { fetchFreeDictionary(cleaned.lowercase()) }
            val transDeferred = async {
                if (targetLanguage == SupportedLanguage.ENGLISH) null
                else fetchTranslation(cleaned.lowercase(), targetLanguage.code)
            }

            val dictEntry = dictDeferred.await()
            val translation = transDeferred.await()

            if (dictEntry == null && translation.isNullOrBlank()) {
                return@coroutineScope null
            }

            val pos = dictEntry?.first?.replaceFirstChar { it.uppercase() }?.ifBlank { "Word" } ?: "Word"
            val englishMeaning = dictEntry?.second.orEmpty()
            val example = dictEntry?.third.orEmpty()
            val finalTranslation = when {
                targetLanguage == SupportedLanguage.ENGLISH -> englishMeaning.ifBlank { displayWord }
                !translation.isNullOrBlank() -> translation
                else -> ""
            }

            if (englishMeaning.isBlank() && finalTranslation.isBlank()) {
                null
            } else {
                OnlineDictionaryResult(
                    word = displayWord,
                    partOfSpeech = pos,
                    englishMeaning = englishMeaning,
                    translatedMeaning = finalTranslation,
                    exampleSentence = example
                )
            }
        }
    }

    private fun fetchFreeDictionary(wordLower: String): Triple<String, String, String>? {
        return try {
            val encoded = URLEncoder.encode(wordLower, "UTF-8")
            val url = URL("https://api.dictionaryapi.dev/api/v2/entries/en/$encoded")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (conn.responseCode !in 200..299) return null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val arr = JSONArray(body)
                if (arr.length() == 0) return null
                val entry = arr.getJSONObject(0)
                val meanings = entry.optJSONArray("meanings") ?: return null
                var primaryPos = "Word"
                val defs = mutableListOf<String>()
                var example = ""
                for (i in 0 until meanings.length()) {
                    val m = meanings.optJSONObject(i) ?: continue
                    val pos = m.optString("partOfSpeech", "").trim()
                    if (i == 0 && pos.isNotEmpty()) primaryPos = pos
                    val defArr = m.optJSONArray("definitions") ?: continue
                    for (j in 0 until defArr.length()) {
                        val dObj = defArr.optJSONObject(j) ?: continue
                        val dText = dObj.optString("definition", "").trim()
                        if (dText.isNotEmpty() && defs.size < 2) {
                            defs.add(dText)
                        }
                        if (example.isEmpty()) {
                            example = dObj.optString("example", "").trim()
                        }
                    }
                    if (defs.size >= 2) break
                }
                if (defs.isEmpty()) null else Triple(primaryPos, defs.joinToString("; "), example)
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Log.w(TAG, "FreeDictionary lookup failed for '$wordLower': ${e.message}")
            null
        }
    }

    private fun fetchTranslation(wordLower: String, targetLangCode: String): String? {
        return try {
            val encoded = URLEncoder.encode(wordLower, "UTF-8")
            val pair = URLEncoder.encode("en|$targetLangCode", "UTF-8")
            val url = URL("https://api.mymemory.translated.net/get?q=$encoded&langpair=$pair")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (conn.responseCode !in 200..299) return null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(body)
                val candidates = linkedSetOf<String>()

                val primary = root.optJSONObject("responseData")
                    ?.optString("translatedText", "")
                    ?.trim()
                    .orEmpty()
                if (isValidTranslationCandidate(primary, wordLower)) {
                    candidates.add(primary)
                }

                val matches = root.optJSONArray("matches")
                if (matches != null) {
                    for (i in 0 until matches.length()) {
                        if (candidates.size >= 3) break
                        val m = matches.optJSONObject(i) ?: continue
                        val tr = m.optString("translation", "").trim()
                        if (isValidTranslationCandidate(tr, wordLower)) {
                            candidates.add(tr)
                        }
                    }
                }
                if (candidates.isEmpty()) null else candidates.joinToString(", ")
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Log.w(TAG, "MyMemory translation failed for '$wordLower': ${e.message}")
            null
        }
    }

    private fun isValidTranslationCandidate(text: String, sourceWord: String): Boolean {
        if (text.isBlank()) return false
        if (text.equals(sourceWord, ignoreCase = true)) return false
        if (text.length > 90) return false
        if (text.contains("MYMEMORY WARNING", ignoreCase = true)) return false
        return true
    }
}
