package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "PdfAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class ExtractedKeyWord(
    val word: String,
    val partOfSpeech: String,
    val englishMeaning: String,
    val translatedMeaning: String,
    val topicTag: String,
    val exampleSentence: String
)

class PdfAiService {

    private fun createGeneralModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createGeneralModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createGeneralModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val keyWordsSchema = Schema.obj(
        properties = mapOf(
            "keywords" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "word" to Schema.string("Important vocabulary word or technical term"),
                        "partOfSpeech" to Schema.string("Noun, Verb, Adjective, or Adverb"),
                        "englishMeaning" to Schema.string("Clear concise English definition"),
                        "translatedMeaning" to Schema.string("Translation in the requested target language"),
                        "topicTag" to Schema.string("Short topic category such as Science, Legal, Finance, Literature"),
                        "exampleSentence" to Schema.string("Short natural example sentence using the word")
                    )
                ),
                description = "List of 6 to 10 key vocabulary terms extracted from the document"
            )
        )
    )

    private fun keyWordConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = keyWordsSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryKeywordModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = keyWordConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackKeywordModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = keyWordConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val blockTranslationSchema = Schema.obj(
        properties = mapOf(
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "id" to Schema.integer("Exact numeric ID of the input line"),
                        "text" to Schema.string("Concise natural translation matching the line length closely")
                    )
                ),
                description = "Translated text lines preserving the exact numeric id of every input item"
            )
        )
    )

    private fun blockTranslationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = blockTranslationSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryBlockTranslateModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = blockTranslationConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackBlockTranslateModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = blockTranslationConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryModel,
        fallback: GenerativeModel = fallbackModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun chatWithDocumentStream(
        documentTitle: String,
        documentContext: String,
        historyPairs: List<Pair<String, String>>,
        userQuestion: String,
        pageBitmap: Bitmap? = null,
        onChunk: (String) -> Unit
    ): String {
        val clippedContext = documentContext.take(14_000)
        val history = mutableListOf<Content>()
        history.add(
            content("user") {
                text(
                    "You are FolioPDF's expert document analyst. Answer accurately using the document '$documentTitle'. " +
                        "Cite sections or page numbers when available. Document content:\n\n$clippedContext"
                )
            }
        )
        history.add(
            content("model") {
                text("I have read '$documentTitle'. Ask any question about its contents, concepts, or figures.")
            }
        )
        historyPairs.takeLast(8).forEach { (role, msg) ->
            history.add(content(if (role == "user") "user" else "model") { text(msg) })
        }

        val promptContent = content("user") {
            if (pageBitmap != null) {
                image(pageBitmap)
            }
            text(userQuestion)
        }

        return runWithFallback { model ->
            val chat = model.startChat(history = history)
            val accumulated = StringBuilder()
            chat.sendMessageStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun summarizeDocumentStream(
        documentTitle: String,
        documentText: String,
        pageBitmap: Bitmap? = null,
        onChunk: (String) -> Unit
    ): String {
        val prompt = content {
            if (pageBitmap != null && documentText.length < 200) {
                image(pageBitmap)
            }
            text(
                "Create a crisp, structured executive summary of '$documentTitle'. " +
                    "Include: 1) Core Thesis (2 sentences), 2) Key Takeaways (4-6 bullet points), and 3) Actionable Insights or Study Notes.\n\n" +
                    "Document text:\n${documentText.take(16_000)}"
            )
        }
        return streamPrompt(prompt, onChunk)
    }

    suspend fun simplifyPlainLanguageStream(
        textToSimplify: String,
        onChunk: (String) -> Unit
    ): String {
        val prompt = content {
            text(
                "Explain the following passage in simple, plain, everyday language that a high-school student can effortlessly understand. " +
                    "Break down jargon with short analogies:\n\n${textToSimplify.take(6_000)}"
            )
        }
        return streamPrompt(prompt, onChunk)
    }

    suspend fun translatePassageStream(
        textToTranslate: String,
        targetLanguageName: String,
        onChunk: (String) -> Unit
    ): String {
        val prompt = content {
            text(
                "Translate the following text accurately and naturally into $targetLanguageName. " +
                    "Preserve paragraph structure and tone. Return the translation directly:\n\n${textToTranslate.take(6_000)}"
            )
        }
        return streamPrompt(prompt, onChunk)
    }

    suspend fun translatePdfPageStream(
        pageText: String,
        targetLanguageName: String,
        pageBitmap: Bitmap? = null,
        onChunk: (String) -> Unit
    ): String {
        val hasText = pageText.trim().length >= 20
        val prompt = content {
            if (!hasText && pageBitmap != null) {
                image(pageBitmap)
            }
            text(
                if (hasText) {
                    "Translate this entire PDF page accurately and naturally into $targetLanguageName. " +
                        "Preserve headings, numbered/bulleted lists, and paragraph breaks cleanly. " +
                        "Output ONLY the translated page text in $targetLanguageName (no intro or commentary):\n\n${pageText.take(10_000)}"
                } else {
                    "Read all text visible on this PDF page image and translate the entire page accurately and naturally into $targetLanguageName. " +
                        "Preserve headings, lists, and paragraph breaks cleanly. Output ONLY the translated text in $targetLanguageName."
                }
            )
        }
        return streamPrompt(prompt, onChunk)
    }

    private fun extractCleanJson(raw: String): String {
        val trimmed = raw.trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val firstBrace = trimmed.indexOf('{')
        val lastBrace = trimmed.lastIndexOf('}')
        return if (firstBrace >= 0 && lastBrace > firstBrace) {
            trimmed.substring(firstBrace, lastBrace + 1)
        } else trimmed
    }

    suspend fun translatePageBlocks(
        blocks: List<Pair<Int, String>>,
        targetLanguageName: String
    ): Map<Int, String> {
        if (blocks.isEmpty()) return emptyMap()
        val result = mutableMapOf<Int, String>()
        // Translate in reliable chunks of 35 lines so structured JSON never truncates or times out
        val chunks = blocks.take(140).chunked(35)
        for (chunk in chunks) {
            val chunkTranslated = translateBlockChunkJson(chunk, targetLanguageName)
                .ifEmpty { translateBlockChunkPlainFallback(chunk, targetLanguageName) }
            result.putAll(chunkTranslated)
        }
        return result
    }

    private suspend fun translateBlockChunkJson(
        chunk: List<Pair<Int, String>>,
        targetLanguageName: String
    ): Map<Int, String> {
        return try {
            val linesPrompt = buildString {
                appendLine("Translate each numbered PDF text line concisely and accurately into $targetLanguageName.")
                appendLine("Keep each translation compact so it fits inside the original PDF bounding box. Preserve numbers, dates, and codes.")
                appendLine("Return every input id in items.")
                chunk.forEach { (id, txt) ->
                    appendLine("$id: $txt")
                }
            }
            val raw = runWithFallback(
                primary = primaryBlockTranslateModel,
                fallback = fallbackBlockTranslateModel
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(linesPrompt).collect { part ->
                    buffer.append(part.text.orEmpty())
                }
                buffer.toString()
            }
            val cleaned = extractCleanJson(raw)
            if (cleaned.isBlank()) return emptyMap()
            val root = JSONObject(cleaned)
            val arr = root.optJSONArray("items") ?: return emptyMap()
            val map = mutableMapOf<Int, String>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optInt("id", -1)
                val txt = obj.optString("text").trim()
                if (id >= 0 && txt.isNotEmpty()) {
                    map[id] = txt
                }
            }
            map
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Structured JSON block translation failed, using plain fallback", e)
            emptyMap()
        }
    }

    private suspend fun translateBlockChunkPlainFallback(
        chunk: List<Pair<Int, String>>,
        targetLanguageName: String
    ): Map<Int, String> {
        val promptText = buildString {
            appendLine("Translate every line below into natural $targetLanguageName.")
            appendLine("Output ONLY lines in the exact format: ID|TRANSLATED_TEXT (one per line, no extra commentary).")
            chunk.forEach { (id, txt) ->
                appendLine("$id|${txt.replace("\n", " ")}")
            }
        }
        val raw = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptText).collect { part ->
                buffer.append(part.text.orEmpty())
            }
            buffer.toString()
        }
        val map = mutableMapOf<Int, String>()
        raw.lines().forEach { line ->
            val clean = line.trim().removePrefix("- ").removePrefix("* ")
            val sep = clean.indexOf('|').takeIf { it > 0 } ?: clean.indexOf(':').takeIf { it > 0 }
            if (sep != null) {
                val id = clean.substring(0, sep).trim().filter { it.isDigit() }.toIntOrNull()
                val text = clean.substring(sep + 1).trim()
                if (id != null && text.isNotEmpty()) {
                    map[id] = text
                }
            }
        }
        return map
    }

    suspend fun generateStudyGuideStream(
        documentTitle: String,
        documentText: String,
        pageBitmap: Bitmap? = null,
        onChunk: (String) -> Unit
    ): String {
        val prompt = content {
            if (pageBitmap != null && documentText.trim().length < 220) {
                image(pageBitmap)
            }
            text(
                "Create a well-structured Study Guide for '$documentTitle'. Include:\n" +
                    "1) Overview\n2) Key Concepts & Definitions (bulleted)\n3) Important Facts / Formulas / Dates\n4) 3 Review Questions.\n\n" +
                    "Document:\n${documentText.take(15_000)}"
            )
        }
        return streamPrompt(prompt, onChunk)
    }

    suspend fun generateMindMapStream(
        documentTitle: String,
        documentText: String,
        pageBitmap: Bitmap? = null,
        onChunk: (String) -> Unit
    ): String {
        val prompt = content {
            if (pageBitmap != null && documentText.trim().length < 220) {
                image(pageBitmap)
            }
            text(
                "Create a crisp visual text Mind Map of '$documentTitle' using indented tree branches (├──, └──, │) " +
                    "showing the Central Topic, 4-6 Major Branches, and concise child nodes connecting all key ideas:\n\n" +
                    documentText.take(14_000)
            )
        }
        return streamPrompt(prompt, onChunk)
    }

    suspend fun generateQuizStream(
        documentTitle: String,
        documentText: String,
        pageBitmap: Bitmap? = null,
        onChunk: (String) -> Unit
    ): String {
        val prompt = content {
            if (pageBitmap != null && documentText.trim().length < 220) {
                image(pageBitmap)
            }
            text(
                "Create a 5-question multiple-choice practice Quiz based on '$documentTitle'. " +
                    "Format each question with options A, B, C, D, and place a clear Answer Key with 1-sentence explanations at the bottom:\n\n" +
                    documentText.take(14_000)
            )
        }
        return streamPrompt(prompt, onChunk)
    }

    suspend fun generatePodcastScriptStream(
        documentTitle: String,
        documentText: String,
        pageBitmap: Bitmap? = null,
        onChunk: (String) -> Unit
    ): String {
        val prompt = content {
            if (pageBitmap != null && documentText.trim().length < 220) {
                image(pageBitmap)
            }
            text(
                "Turn '$documentTitle' into an engaging 2-minute spoken audio recap podcast script that sounds natural when read aloud. " +
                    "Keep sentences smooth, clear, and conversational without markdown symbols:\n\n" +
                    documentText.take(14_000)
            )
        }
        return streamPrompt(prompt, onChunk)
    }

    suspend fun lookupWordOnline(
        word: String,
        contextSnippet: String,
        targetLanguageName: String
    ): ExtractedKeyWord {
        val prompt = "Give the dictionary entry for \"$word\" (context: \"${contextSnippet.take(250)}\"). " +
            "Return 1 entry in keywords with: " +
            "partOfSpeech (exact word type like Noun, Verb, Adjective, Adverb), " +
            "englishMeaning (2-3 clear, distinct English meanings separated by commas/semicolons, e.g. 'sharp, insightful, discerning'), and " +
            "translatedMeaning (2-3 natural, distinct $targetLanguageName meanings in native script separated by commas, e.g. for Hindi: 'अच्छा, उत्तम, बढ़िया')."
        val list = extractKeyWords(prompt, targetLanguageName)
        return list.firstOrNull() ?: ExtractedKeyWord(
            word = word,
            partOfSpeech = "Word",
            englishMeaning = "",
            translatedMeaning = "",
            topicTag = "",
            exampleSentence = ""
        )
    }

    suspend fun extractKeyWords(
        documentText: String,
        targetLanguageName: String,
        pageBitmap: Bitmap? = null
    ): List<ExtractedKeyWord> {
        val promptContent = content {
            if (pageBitmap != null && documentText.trim().length < 220) {
                image(pageBitmap)
            }
            text(
                "Extract 6 to 8 high-value vocabulary or key domain words from the following content. " +
                    "For every word, provide 2-3 concise English meanings separated by commas AND 2-3 natural $targetLanguageName meanings (in native script, e.g. Devanagari for Hindi) separated by commas:\n\n" +
                    documentText.take(12_000)
            )
        }

        val jsonString = runWithFallback(
            primary = primaryKeywordModel,
            fallback = fallbackKeywordModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val cleaned = extractCleanJson(jsonString)
        if (cleaned.isBlank()) return emptyList()
        val root = JSONObject(cleaned)
        val arr = root.optJSONArray("keywords") ?: return emptyList()
        val results = mutableListOf<ExtractedKeyWord>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val word = obj.optString("word").trim()
            if (word.isNotEmpty()) {
                results.add(
                    ExtractedKeyWord(
                        word = word,
                        partOfSpeech = obj.optString("partOfSpeech", "Term"),
                        englishMeaning = obj.optString("englishMeaning", ""),
                        translatedMeaning = obj.optString("translatedMeaning", ""),
                        topicTag = obj.optString("topicTag", "Study"),
                        exampleSentence = obj.optString("exampleSentence", "")
                    )
                )
            }
        }
        return results
    }

    private suspend fun streamPrompt(prompt: Content, onChunk: (String) -> Unit): String {
        return runWithFallback { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }
}
