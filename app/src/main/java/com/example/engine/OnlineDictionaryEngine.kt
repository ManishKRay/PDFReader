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
 * Clean, reliable dictionary & translation engine:
 * 1. Google Translate Dictionary API (`translate.googleapis.com`, `dj=1`, `dt=t&dt=bd&dt=md&dt=ex`)
 *    for accurate bilingual dictionary meanings (no crowdsourced spam!), primary part-of-speech,
 *    clean English definitions, and usage examples.
 * 2. Free Dictionary API (`api.dictionaryapi.dev`) as secondary English definition enrichment,
 *    prioritizing common senses matching the primary part of speech.
 * 3. Strict script validation & safety filtering so spam, profanity, or Hinglish garbage can NEVER appear.
 */
object OnlineDictionaryEngine {
    private const val TAG = "OnlineDictionaryEngine"
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 10_000

    private val BLOCKED_SPAM_PATTERNS = listOf(
        "sex", "porn", "fuck", "shit", "bitch", "dick", "pussy", "nude", "xxx",
        "mymemory", "http://", "https://", "whatsapp", "telegram", "card deta"
    )

    private data class GoogleDictData(
        val primaryPos: String,
        val translations: List<String>,
        val englishDefinitions: List<String>,
        val example: String
    )

    private data class FreeDictData(
        val meaningsByPos: Map<String, List<String>>,
        val orderedPos: List<String>,
        val example: String
    )

    suspend fun lookupOnline(
        rawWord: String,
        targetLanguage: SupportedLanguage
    ): OnlineDictionaryResult? = withContext(Dispatchers.IO) {
        val cleaned = rawWord.trim().replace(Regex("[^a-zA-Z'-]"), "").trim('\'', '-')
        if (cleaned.length < 2) return@withContext null
        val wordLower = cleaned.lowercase()
        val displayWord = cleaned.replaceFirstChar { it.uppercase() }

        coroutineScope {
            val googleDeferred = async { fetchGoogleDictionary(wordLower, targetLanguage) }
            val freeDictDeferred = async { fetchFreeDictionary(wordLower) }

            val googleData = googleDeferred.await()
            val freeDictData = freeDictDeferred.await()

            if (googleData == null && freeDictData == null) {
                return@coroutineScope null
            }

            // Pick the best primary part of speech (Google bilingual dict ranks most common POS first, e.g., "verb" for "give")
            val primaryPosRaw = googleData?.primaryPos?.takeIf { it.isNotBlank() }
                ?: freeDictData?.orderedPos?.firstOrNull().orEmpty()
            val displayPos = primaryPosRaw.replaceFirstChar { it.uppercase() }.ifBlank { "Word" }

            // Pick the clearest, most common English definition(s)
            val englishMeaning = resolveBestEnglishMeaning(
                primaryPosLower = primaryPosRaw.lowercase(),
                googleDefs = googleData?.englishDefinitions.orEmpty(),
                freeDict = freeDictData
            )

            // Pick clean, script-validated target language meaning(s)
            val translatedMeaning = when (targetLanguage) {
                SupportedLanguage.ENGLISH -> englishMeaning.ifBlank { displayWord }
                else -> googleData?.translations
                    ?.filter { isCleanTargetTranslation(it, wordLower, targetLanguage) }
                    ?.distinct()
                    ?.take(4)
                    ?.joinToString(", ")
                    .orEmpty()
            }

            val example = googleData?.example?.takeIf { it.isNotBlank() && isSafeText(it) }
                ?: freeDictData?.example?.takeIf { it.isNotBlank() && isSafeText(it) }
                ?: ""

            if (englishMeaning.isBlank() && translatedMeaning.isBlank()) {
                null
            } else {
                OnlineDictionaryResult(
                    word = displayWord,
                    partOfSpeech = displayPos,
                    englishMeaning = englishMeaning,
                    translatedMeaning = translatedMeaning,
                    exampleSentence = example
                )
            }
        }
    }

    /**
     * Uses Google's structured dictionary endpoint (dj=1) with:
     * - dt=t  : direct translation
     * - dt=bd : ranked bilingual dictionary entries with part of speech
     * - dt=md : clean Oxford/Google English definitions
     * - dt=ex : clean usage examples
     */
    private fun fetchGoogleDictionary(
        wordLower: String,
        targetLanguage: SupportedLanguage
    ): GoogleDictData? {
        return try {
            val encoded = URLEncoder.encode(wordLower, "UTF-8")
            val tl = if (targetLanguage == SupportedLanguage.ENGLISH) "en" else targetLanguage.code
            val endpoint = "https://translate.googleapis.com/translate_a/single" +
                "?client=gtx&sl=en&tl=$tl&dt=t&dt=bd&dt=md&dt=ex&dj=1&q=$encoded"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            try {
                if (conn.responseCode !in 200..299) return null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(body)

                var primaryPos = ""
                val translations = linkedSetOf<String>()

                // 1. Primary direct translation from "sentences"
                val sentences = root.optJSONArray("sentences")
                if (sentences != null) {
                    val directBuf = StringBuilder()
                    for (i in 0 until sentences.length()) {
                        val s = sentences.optJSONObject(i)?.optString("trans", "").orEmpty()
                        if (s.isNotBlank()) directBuf.append(s)
                    }
                    val direct = directBuf.toString().trim()
                    if (isCleanTargetTranslation(direct, wordLower, targetLanguage)) {
                        translations.add(direct)
                    }
                }

                // 2. Structured bilingual dictionary ("dict") — ranked by frequency/relevance
                val dictArr = root.optJSONArray("dict")
                if (dictArr != null) {
                    for (i in 0 until dictArr.length()) {
                        val dObj = dictArr.optJSONObject(i) ?: continue
                        val pos = dObj.optString("pos", "").trim()
                        if (primaryPos.isBlank() && pos.isNotBlank()) {
                            primaryPos = pos
                        }
                        val terms = dObj.optJSONArray("terms")
                        if (terms != null) {
                            for (j in 0 until minOf(terms.length(), 4)) {
                                val term = terms.optString(j, "").trim()
                                if (isCleanTargetTranslation(term, wordLower, targetLanguage)) {
                                    translations.add(term)
                                }
                                if (translations.size >= 5) break
                            }
                        }
                        if (translations.size >= 5) break
                    }
                }

                // 3. Clean English definitions ("definitions")
                val englishDefs = mutableListOf<String>()
                val defsArr = root.optJSONArray("definitions")
                if (defsArr != null) {
                    // Prioritize matching primaryPos first, then remaining POS
                    val orderedDefBlocks = mutableListOf<JSONObject>()
                    for (i in 0 until defsArr.length()) {
                        defsArr.optJSONObject(i)?.let { orderedDefBlocks.add(it) }
                    }
                    orderedDefBlocks.sortByDescending { blk ->
                        val p = blk.optString("pos", "").lowercase()
                        if (primaryPos.isNotBlank() && p == primaryPos.lowercase()) 1 else 0
                    }
                    for (blk in orderedDefBlocks) {
                        val pos = blk.optString("pos", "").trim()
                        if (primaryPos.isBlank() && pos.isNotBlank()) primaryPos = pos
                        val entries = blk.optJSONArray("entry") ?: continue
                        for (j in 0 until entries.length()) {
                            val eObj = entries.optJSONObject(j) ?: continue
                            val gloss = cleanDefinitionText(eObj.optString("gloss", ""))
                            if (gloss.isNotBlank() && isSafeText(gloss) && englishDefs.none { it.equals(gloss, ignoreCase = true) }) {
                                englishDefs.add(gloss)
                            }
                            if (englishDefs.size >= 2) break
                        }
                        if (englishDefs.size >= 2) break
                    }
                }

                // 4. Clean example sentence ("examples")
                var example = ""
                val exArr = root.optJSONObject("examples")?.optJSONArray("example")
                if (exArr != null && exArr.length() > 0) {
                    val rawEx = exArr.optJSONObject(0)?.optString("text", "").orEmpty()
                    val cleanEx = rawEx.replace(Regex("<[^>]+>"), "").trim()
                    if (cleanEx.isNotBlank() && cleanEx.length <= 160 && isSafeText(cleanEx)) {
                        example = cleanEx
                    }
                }

                if (translations.isEmpty() && englishDefs.isEmpty()) {
                    null
                } else {
                    GoogleDictData(
                        primaryPos = primaryPos,
                        translations = translations.toList(),
                        englishDefinitions = englishDefs,
                        example = example
                    )
                }
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Google dictionary lookup failed for '$wordLower': ${e.message}")
            null
        }
    }

    private fun fetchFreeDictionary(wordLower: String): FreeDictData? {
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
                val meaningsByPos = linkedMapOf<String, MutableList<String>>()
                var example = ""

                for (eIdx in 0 until arr.length()) {
                    val entry = arr.optJSONObject(eIdx) ?: continue
                    val meanings = entry.optJSONArray("meanings") ?: continue
                    for (i in 0 until meanings.length()) {
                        val m = meanings.optJSONObject(i) ?: continue
                        val pos = m.optString("partOfSpeech", "").trim().lowercase()
                        if (pos.isBlank()) continue
                        val defArr = m.optJSONArray("definitions") ?: continue
                        val list = meaningsByPos.getOrPut(pos) { mutableListOf() }
                        for (j in 0 until defArr.length()) {
                            val dObj = defArr.optJSONObject(j) ?: continue
                            val dText = cleanDefinitionText(dObj.optString("definition", ""))
                            if (dText.isNotBlank() && isSafeText(dText) && list.size < 3 && list.none { it.equals(dText, ignoreCase = true) }) {
                                list.add(dText)
                            }
                            if (example.isEmpty()) {
                                val ex = dObj.optString("example", "").trim()
                                if (ex.isNotBlank() && ex.length <= 160 && isSafeText(ex)) {
                                    example = ex
                                }
                            }
                        }
                    }
                }
                if (meaningsByPos.isEmpty()) null
                else FreeDictData(meaningsByPos, meaningsByPos.keys.toList(), example)
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Log.w(TAG, "FreeDictionary lookup failed for '$wordLower': ${e.message}")
            null
        }
    }

    private fun resolveBestEnglishMeaning(
        primaryPosLower: String,
        googleDefs: List<String>,
        freeDict: FreeDictData?
    ): String {
        // Google's Oxford-style definitions ("dt=md") are clean, concise, and ranked by everyday usage
        if (googleDefs.isNotEmpty()) {
            return googleDefs.take(2).joinToString(" • ")
        }
        if (freeDict != null) {
            // Prefer definitions matching the primary part of speech (e.g., verb for "give", not obscure noun sense!)
            val matched = if (primaryPosLower.isNotBlank()) freeDict.meaningsByPos[primaryPosLower] else null
            if (!matched.isNullOrEmpty()) {
                return matched.take(2).joinToString(" • ")
            }
            // Otherwise prefer standard core parts of speech (verb/noun/adjective/adverb) with most definitions
            val bestBlock = freeDict.meaningsByPos.entries
                .sortedByDescending { it.value.size }
                .firstOrNull()?.value
            if (!bestBlock.isNullOrEmpty()) {
                return bestBlock.take(2).joinToString(" • ")
            }
        }
        return ""
    }

    private fun cleanDefinitionText(raw: String): String {
        return raw.trim()
            .replace(Regex("^\\((ditransitive|transitive|intransitive|countable|uncountable|archaic|informal|formal|figurative|literally)\\)\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .replaceFirstChar { it.uppercase() }
    }

    fun isSafeText(text: String): Boolean {
        val lower = text.lowercase()
        return BLOCKED_SPAM_PATTERNS.none { lower.contains(it) }
    }

    fun isCleanTargetTranslation(
        text: String,
        sourceWord: String,
        targetLanguage: SupportedLanguage
    ): Boolean {
        val t = text.trim()
        if (t.isBlank()) return false
        if (t.equals(sourceWord, ignoreCase = true)) return false
        // Single-word dictionary lookup should never return a long spam sentence
        if (t.length > 55) return false
        if (t.split(Regex("\\s+")).size > 6) return false
        if (!isSafeText(t)) return false

        // Enforce native script for non-Latin languages so Hinglish / spam garbage can NEVER slip in
        return when (targetLanguage) {
            SupportedLanguage.HINDI, SupportedLanguage.MARATHI ->
                t.any { it in '\u0900'..'\u097F' } && !t.any { it in 'a'..'z' || it in 'A'..'Z' }
            SupportedLanguage.BENGALI ->
                t.any { it in '\u0980'..'\u09FF' } && !t.any { it in 'a'..'z' || it in 'A'..'Z' }
            SupportedLanguage.GUJARATI ->
                t.any { it in '\u0A80'..'\u0AFF' } && !t.any { it in 'a'..'z' || it in 'A'..'Z' }
            SupportedLanguage.TAMIL ->
                t.any { it in '\u0B80'..'\u0BFF' } && !t.any { it in 'a'..'z' || it in 'A'..'Z' }
            SupportedLanguage.TELUGU ->
                t.any { it in '\u0C00'..'\u0C7F' } && !t.any { it in 'a'..'z' || it in 'A'..'Z' }
            SupportedLanguage.ARABIC ->
                t.any { it in '\u0600'..'\u06FF' }
            SupportedLanguage.JAPANESE ->
                t.any { it in '\u3040'..'\u30FF' || it in '\u4E00'..'\u9FFF' }
            else -> true
        }
    }
}
