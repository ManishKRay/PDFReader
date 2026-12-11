package com.example.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.VocabWordEntity
import com.example.engine.TranslatedTextBlock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

enum class VoiceGender(val label: String) {
    FEMALE("Female"),
    MALE("Male")
}

enum class VoiceLanguageGroup(val label: String) {
    INDIAN_ENGLISH("Indian English"),
    HINDI("हिन्दी (Hindi)"),
    GLOBAL_ENGLISH("Global English")
}

data class VoiceModule(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val languageGroup: VoiceLanguageGroup,
    val gender: VoiceGender,
    val languageCode: String,
    val countryCode: String,
    val defaultPitch: Float,
    val variantIndex: Int,
    val samplePhrase: String
)

data class ReadingHighlightBox(
    val leftNorm: Float,
    val topNorm: Float,
    val rightNorm: Float,
    val bottomNorm: Float
)

val DEFAULT_VOICE_MODULES: List<VoiceModule> = listOf(
    // Indian English — Female
    VoiceModule(
        id = "in_en_f_ananya",
        displayName = "Ananya",
        subtitle = "Indian English • Clear Female",
        languageGroup = VoiceLanguageGroup.INDIAN_ENGLISH,
        gender = VoiceGender.FEMALE,
        languageCode = "en",
        countryCode = "IN",
        defaultPitch = 1.07f,
        variantIndex = 0,
        samplePhrase = "Namaste, I am Ananya. Ready to read your PDF aloud clearly."
    ),
    VoiceModule(
        id = "in_en_f_priya",
        displayName = "Priya",
        subtitle = "Indian English • Soft Female",
        languageGroup = VoiceLanguageGroup.INDIAN_ENGLISH,
        gender = VoiceGender.FEMALE,
        languageCode = "en",
        countryCode = "IN",
        defaultPitch = 1.15f,
        variantIndex = 1,
        samplePhrase = "Hello, I am Priya. Let us read comfortably at your pace."
    ),
    VoiceModule(
        id = "in_en_f_kavya",
        displayName = "Kavya",
        subtitle = "Indian English • Study Tutor",
        languageGroup = VoiceLanguageGroup.INDIAN_ENGLISH,
        gender = VoiceGender.FEMALE,
        languageCode = "en",
        countryCode = "IN",
        defaultPitch = 1.02f,
        variantIndex = 2,
        samplePhrase = "Hi, I am Kavya. I will help you revise every line of your notes."
    ),
    // Indian English — Male
    VoiceModule(
        id = "in_en_m_arjun",
        displayName = "Arjun",
        subtitle = "Indian English • Clear Male",
        languageGroup = VoiceLanguageGroup.INDIAN_ENGLISH,
        gender = VoiceGender.MALE,
        languageCode = "en",
        countryCode = "IN",
        defaultPitch = 0.87f,
        variantIndex = 0,
        samplePhrase = "Hello, I am Arjun. Listening to your document in Indian English."
    ),
    VoiceModule(
        id = "in_en_m_kabir",
        displayName = "Kabir",
        subtitle = "Indian English • Deep Male",
        languageGroup = VoiceLanguageGroup.INDIAN_ENGLISH,
        gender = VoiceGender.MALE,
        languageCode = "en",
        countryCode = "IN",
        defaultPitch = 0.78f,
        variantIndex = 1,
        samplePhrase = "Welcome, I am Kabir. Deep studio narration is ready."
    ),
    VoiceModule(
        id = "in_en_m_dev",
        displayName = "Dev",
        subtitle = "Indian English • Crisp Male",
        languageGroup = VoiceLanguageGroup.INDIAN_ENGLISH,
        gender = VoiceGender.MALE,
        languageCode = "en",
        countryCode = "IN",
        defaultPitch = 0.94f,
        variantIndex = 2,
        samplePhrase = "Hi, I am Dev. Clear and crisp reading for fast study."
    ),
    // Hindi — Female
    VoiceModule(
        id = "in_hi_f_aarohi",
        displayName = "Aarohi (आरोही)",
        subtitle = "हिन्दी • Natural Female",
        languageGroup = VoiceLanguageGroup.HINDI,
        gender = VoiceGender.FEMALE,
        languageCode = "hi",
        countryCode = "IN",
        defaultPitch = 1.08f,
        variantIndex = 0,
        samplePhrase = "नमस्ते, मैं आरोही हूँ। आपका दस्तावेज़ पढ़ने के लिए तैयार हूँ।"
    ),
    VoiceModule(
        id = "in_hi_f_meera",
        displayName = "Meera (मीरा)",
        subtitle = "हिन्दी • Soft Female",
        languageGroup = VoiceLanguageGroup.HINDI,
        gender = VoiceGender.FEMALE,
        languageCode = "hi",
        countryCode = "IN",
        defaultPitch = 1.15f,
        variantIndex = 1,
        samplePhrase = "नमस्कार, मैं मीरा हूँ। आइए शांति से आपकी पुस्तक पढ़ें।"
    ),
    // Hindi — Male
    VoiceModule(
        id = "in_hi_m_rohan",
        displayName = "Rohan (रोहन)",
        subtitle = "हिन्दी • Clear Male",
        languageGroup = VoiceLanguageGroup.HINDI,
        gender = VoiceGender.MALE,
        languageCode = "hi",
        countryCode = "IN",
        defaultPitch = 0.86f,
        variantIndex = 0,
        samplePhrase = "नमस्ते, मैं रोहन हूँ। स्पष्ट हिन्दी वाचन शुरू करने के लिए तैयार हूँ।"
    ),
    VoiceModule(
        id = "in_hi_m_vikram",
        displayName = "Vikram (विक्रम)",
        subtitle = "हिन्दी • Deep Male",
        languageGroup = VoiceLanguageGroup.HINDI,
        gender = VoiceGender.MALE,
        languageCode = "hi",
        countryCode = "IN",
        defaultPitch = 0.78f,
        variantIndex = 1,
        samplePhrase = "नमस्कार, मैं विक्रम हूँ। गहरी और स्पष्ट आवाज़ में पठन तैयार है।"
    ),
    // Global English — Female & Male
    VoiceModule(
        id = "us_en_f_clara",
        displayName = "Clara",
        subtitle = "US English • Studio Female",
        languageGroup = VoiceLanguageGroup.GLOBAL_ENGLISH,
        gender = VoiceGender.FEMALE,
        languageCode = "en",
        countryCode = "US",
        defaultPitch = 1.06f,
        variantIndex = 0,
        samplePhrase = "Hello, I am Clara. Your studio audiobook reader is ready."
    ),
    VoiceModule(
        id = "uk_en_m_daniel",
        displayName = "Daniel",
        subtitle = "UK English • Classic Male",
        languageGroup = VoiceLanguageGroup.GLOBAL_ENGLISH,
        gender = VoiceGender.MALE,
        languageCode = "en",
        countryCode = "GB",
        defaultPitch = 0.85f,
        variantIndex = 0,
        samplePhrase = "Good day, I am Daniel. Ready to narrate your document."
    )
)

data class AudiobookState(
    val isReady: Boolean = false,
    val isPlaying: Boolean = false,
    val isVocabRevisionMode: Boolean = false,
    val documentTitle: String = "",
    val readingDocId: Long? = null,
    val readingPageIndex: Int? = null,
    val sentences: List<String> = emptyList(),
    val currentSentenceIndex: Int = 0,
    val activeHighlightBoxes: List<ReadingHighlightBox> = emptyList(),
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.07f,
    val sleepTimerRemainingSec: Int = 0,
    val voiceModules: List<VoiceModule> = DEFAULT_VOICE_MODULES,
    val selectedVoiceModuleId: String = DEFAULT_VOICE_MODULES.first().id,
    val availableVoices: List<String> = emptyList(),
    val selectedVoiceName: String = ""
)

class AudiobookController(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tts: TextToSpeech? = null
    private var voicesByName: Map<String, Voice> = emptyMap()
    private var allDeviceVoices: List<Voice> = emptyList()
    private var sleepJob: Job? = null
    private var onPageFinishedCallback: (() -> Unit)? = null
    private var currentPageLineBlocks: List<TranslatedTextBlock> = emptyList()

    private val _state = MutableStateFlow(AudiobookState())
    val state: StateFlow<AudiobookState> = _state.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val voices = tts?.voices
                    ?.sortedWith(compareBy<Voice> { it.isNetworkConnectionRequired }.thenBy { it.name })
                    .orEmpty()
                allDeviceVoices = voices
                voicesByName = voices.associateBy { it.name }

                val prioritizedNames = voices
                    .sortedWith(
                        compareBy<Voice>(
                            { !(it.locale.country.equals("IN", ignoreCase = true) || it.locale.language.equals("hi", ignoreCase = true)) },
                            { it.isNetworkConnectionRequired },
                            { it.name }
                        )
                    )
                    .map { it.name }
                    .take(24)

                _state.update {
                    it.copy(
                        isReady = true,
                        availableVoices = prioritizedNames,
                        selectedVoiceName = tts?.voice?.name ?: prioritizedNames.firstOrNull().orEmpty()
                    )
                }

                // Apply default Indian English voice module smoothly on init
                applyVoiceModuleInternal(DEFAULT_VOICE_MODULES.first(), restartIfPlaying = false)

                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onError(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) {
                        if (utteranceId?.startsWith("sent_") == true) {
                            scope.launch {
                                handleSentenceFinished()
                            }
                        }
                    }
                })
            }
        }
    }

    fun cleanPdfTextForAudio(raw: String, smartClean: Boolean): List<String> {
        val prepared = if (smartClean) {
            raw
                .replace(Regex("---\\s*Page\\s*\\d+\\s*---"), " ")
                .replace(Regex("https?://\\S+"), " ")
                .replace(Regex("-\\s*\\n\\s*"), "")
                .replace(Regex("\\n+"), " ")
                .replace(Regex("\\s{2,}"), " ")
                .trim()
        } else {
            raw.trim()
        }
        if (prepared.isBlank()) return emptyList()
        return prepared
            .split(Regex("(?<=[.!?।])\\s+"))
            .map { it.trim() }
            .filter { it.length > 1 }
    }

    fun startDocumentReading(
        title: String,
        rawText: String,
        smartClean: Boolean,
        rate: Float,
        docId: Long? = null,
        pageIndex: Int? = null,
        pageLineBlocks: List<TranslatedTextBlock> = emptyList(),
        onPageFinished: () -> Unit
    ) {
        onPageFinishedCallback = onPageFinished
        currentPageLineBlocks = pageLineBlocks
        val sentences = cleanPdfTextForAudio(rawText, smartClean)
        if (sentences.isEmpty()) return
        val firstHighlights = computeHighlightsForSentence(sentences.first(), 0, sentences.size)
        _state.update {
            it.copy(
                isVocabRevisionMode = false,
                documentTitle = title,
                readingDocId = docId,
                readingPageIndex = pageIndex,
                sentences = sentences,
                currentSentenceIndex = 0,
                activeHighlightBoxes = firstHighlights,
                speechRate = rate,
                isPlaying = true
            )
        }
        startForegroundMediaService(title, sentences.first())
        speakCurrentSentence()
    }

    fun updatePageLineBlocks(docId: Long, pageIndex: Int, blocks: List<TranslatedTextBlock>) {
        val cur = _state.value
        if (cur.readingDocId == docId && cur.readingPageIndex == pageIndex) {
            currentPageLineBlocks = blocks
            val sentence = cur.sentences.getOrNull(cur.currentSentenceIndex).orEmpty()
            val boxes = computeHighlightsForSentence(sentence, cur.currentSentenceIndex, cur.sentences.size)
            _state.update { it.copy(activeHighlightBoxes = boxes) }
        }
    }

    fun startVocabRevision(words: List<VocabWordEntity>, rate: Float) {
        if (words.isEmpty()) return
        onPageFinishedCallback = null
        currentPageLineBlocks = emptyList()
        val script = words.mapIndexed { idx, w ->
            "Word ${idx + 1}: ${w.word}. Meaning: ${w.englishMeaning}. Translation: ${w.translatedMeaning}."
        }
        _state.update {
            it.copy(
                isVocabRevisionMode = true,
                documentTitle = "Vocabulary Audio Revision",
                readingDocId = null,
                readingPageIndex = null,
                sentences = script,
                currentSentenceIndex = 0,
                activeHighlightBoxes = emptyList(),
                speechRate = rate,
                isPlaying = true
            )
        }
        startForegroundMediaService("Vocabulary Revision", script.first())
        speakCurrentSentence()
    }

    fun togglePlayPause() {
        val current = _state.value
        if (current.sentences.isEmpty()) return
        if (current.isPlaying) {
            tts?.stop()
            _state.update { it.copy(isPlaying = false) }
            stopForegroundMediaService()
        } else {
            _state.update { it.copy(isPlaying = true) }
            startForegroundMediaService(current.documentTitle, current.sentences.getOrElse(current.currentSentenceIndex) { "" })
            speakCurrentSentence()
        }
    }

    fun jumpToSentence(index: Int) {
        val s = _state.value
        if (s.sentences.isEmpty()) return
        val clamped = index.coerceIn(0, s.sentences.lastIndex)
        val highlights = computeHighlightsForSentence(s.sentences[clamped], clamped, s.sentences.size)
        _state.update {
            it.copy(
                currentSentenceIndex = clamped,
                activeHighlightBoxes = highlights,
                isPlaying = true
            )
        }
        speakCurrentSentence()
    }

    fun nextSentence() {
        val s = _state.value
        if (s.sentences.isEmpty()) return
        jumpToSentence((s.currentSentenceIndex + 1).coerceAtMost(s.sentences.lastIndex))
    }

    fun prevSentence() {
        val s = _state.value
        if (s.sentences.isEmpty()) return
        jumpToSentence((s.currentSentenceIndex - 1).coerceAtLeast(0))
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.5f, 2.5f)
        tts?.setSpeechRate(clamped)
        _state.update { it.copy(speechRate = clamped) }
        if (_state.value.isPlaying) speakCurrentSentence()
    }

    fun setSpeechPitch(pitch: Float) {
        val clamped = pitch.coerceIn(0.7f, 1.35f)
        tts?.setPitch(clamped)
        _state.update { it.copy(speechPitch = clamped) }
        if (_state.value.isPlaying) speakCurrentSentence()
    }

    fun selectVoiceModule(moduleId: String) {
        val module = DEFAULT_VOICE_MODULES.firstOrNull { it.id == moduleId } ?: return
        applyVoiceModuleInternal(module, restartIfPlaying = _state.value.isPlaying)
    }

    fun previewCurrentVoice() {
        val mod = DEFAULT_VOICE_MODULES.firstOrNull { it.id == _state.value.selectedVoiceModuleId }
            ?: DEFAULT_VOICE_MODULES.first()
        val cur = _state.value
        tts?.setSpeechRate(cur.speechRate)
        tts?.setPitch(cur.speechPitch)
        tts?.speak(mod.samplePhrase, TextToSpeech.QUEUE_FLUSH, null, "preview_${System.currentTimeMillis()}")
    }

    private fun applyVoiceModuleInternal(module: VoiceModule, restartIfPlaying: Boolean) {
        val engine = tts
        val targetLocale = Locale(module.languageCode, module.countryCode)
        var chosenVoiceName = ""
        if (engine != null) {
            val matchingLocaleVoices = allDeviceVoices.filter { v ->
                v.locale.language.equals(module.languageCode, ignoreCase = true) &&
                    (module.countryCode.isBlank() || v.locale.country.equals(module.countryCode, ignoreCase = true))
            }.ifEmpty {
                allDeviceVoices.filter { it.locale.language.equals(module.languageCode, ignoreCase = true) }
            }

            // Prefer installed offline voices first, then match gender hints used by Google TTS & OEM engines
            val femaleHints = listOf("female", "woman", "-end-", "-ena-", "-ene-", "-hia-", "-hic-", "-hid-", "-sfg-", "-tpf-", "-iob-")
            val maleHints = listOf("male", "man", "-enc-", "-enf-", "-eng-", "-hib-", "-hie-", "-tpd-", "-iom-", "-iol-")
            val targetHints = if (module.gender == VoiceGender.FEMALE) femaleHints else maleHints

            val genderMatched = matchingLocaleVoices.filter { v ->
                val lower = v.name.lowercase()
                targetHints.any { hint -> lower.contains(hint) }
            }
            val pool = genderMatched.ifEmpty { matchingLocaleVoices }
            val picked = if (pool.isNotEmpty()) {
                val baseIdx = if (genderMatched.isEmpty() && module.gender == VoiceGender.MALE && pool.size > 1) {
                    (pool.size / 2 + module.variantIndex) % pool.size
                } else {
                    module.variantIndex % pool.size
                }
                pool[baseIdx]
            } else null

            if (picked != null) {
                engine.voice = picked
                chosenVoiceName = picked.name
            } else {
                val langRes = engine.setLanguage(targetLocale)
                if (langRes == TextToSpeech.LANG_MISSING_DATA || langRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale(module.languageCode))
                }
                chosenVoiceName = engine.voice?.name.orEmpty()
            }
            engine.setPitch(module.defaultPitch)
        }

        _state.update {
            it.copy(
                selectedVoiceModuleId = module.id,
                selectedVoiceName = chosenVoiceName.ifBlank { it.selectedVoiceName },
                speechPitch = module.defaultPitch
            )
        }
        if (restartIfPlaying) {
            speakCurrentSentence()
        }
    }

    fun selectVoice(voiceName: String) {
        voicesByName[voiceName]?.let { v ->
            tts?.voice = v
            _state.update { it.copy(selectedVoiceName = voiceName, selectedVoiceModuleId = "") }
            if (_state.value.isPlaying) speakCurrentSentence()
        }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(sleepTimerRemainingSec = 0) }
            return
        }
        val totalSec = minutes * 60
        _state.update { it.copy(sleepTimerRemainingSec = totalSec) }
        sleepJob = scope.launch {
            var remaining = totalSec
            while (remaining > 0) {
                delay(1000L)
                remaining--
                _state.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            stop()
        }
    }

    fun speakSingleWord(word: String) {
        tts?.setSpeechRate(0.95f)
        tts?.setPitch(_state.value.speechPitch)
        tts?.speak(word, TextToSpeech.QUEUE_FLUSH, null, "word_${System.currentTimeMillis()}")
    }

    fun stop() {
        tts?.stop()
        sleepJob?.cancel()
        currentPageLineBlocks = emptyList()
        _state.update {
            it.copy(
                isPlaying = false,
                sleepTimerRemainingSec = 0,
                activeHighlightBoxes = emptyList(),
                sentences = emptyList(),
                readingDocId = null,
                readingPageIndex = null
            )
        }
        stopForegroundMediaService()
    }

    private fun handleSentenceFinished() {
        val cur = _state.value
        if (!cur.isPlaying) return
        if (cur.currentSentenceIndex + 1 < cur.sentences.size) {
            val nextIdx = cur.currentSentenceIndex + 1
            val nextHighlights = computeHighlightsForSentence(cur.sentences[nextIdx], nextIdx, cur.sentences.size)
            _state.update {
                it.copy(
                    currentSentenceIndex = nextIdx,
                    activeHighlightBoxes = nextHighlights
                )
            }
            startForegroundMediaService(cur.documentTitle, cur.sentences[nextIdx])
            speakCurrentSentence()
        } else {
            val callback = onPageFinishedCallback
            if (callback != null && !cur.isVocabRevisionMode) {
                callback.invoke()
            } else {
                stop()
            }
        }
    }

    private fun speakCurrentSentence() {
        val cur = _state.value
        val sentence = cur.sentences.getOrNull(cur.currentSentenceIndex) ?: return
        tts?.setSpeechRate(cur.speechRate)
        tts?.setPitch(cur.speechPitch)
        tts?.speak(sentence, TextToSpeech.QUEUE_FLUSH, null, "sent_${cur.currentSentenceIndex}")
    }

    private fun computeHighlightsForSentence(
        sentence: String,
        sentenceIndex: Int,
        totalSentences: Int
    ): List<ReadingHighlightBox> {
        val blocks = currentPageLineBlocks
        if (blocks.isEmpty() || sentence.isBlank()) return emptyList()

        val approxY = (sentenceIndex.toFloat() / totalSentences.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
        val sentenceTokens = tokenizeForMatch(sentence)
        val normalizedSentence = sentence.lowercase().replace(Regex("\\s+"), " ").trim()

        val scored = blocks.mapIndexed { idx, block ->
            val blockNorm = block.originalText.lowercase().replace(Regex("\\s+"), " ").trim()
            val blockTokens = tokenizeForMatch(blockNorm)
            val overlap = if (blockTokens.isEmpty()) 0f else {
                val matched = blockTokens.count { it in sentenceTokens }
                matched.toFloat() / blockTokens.size.toFloat()
            }
            val directContain = blockNorm.length >= 6 &&
                (normalizedSentence.contains(blockNorm) || blockNorm.contains(normalizedSentence))
            val posBonus = (1f - kotlin.math.abs(block.topNorm - approxY)).coerceIn(0f, 1f) * 0.25f
            val score = (if (directContain) 1.0f else overlap) + posBonus
            Triple(idx, block, score to (directContain || overlap >= 0.45f))
        }

        val strongMatches = scored.filter { it.third.second }
        if (strongMatches.isNotEmpty()) {
            // Pick the anchor block closest to expected reading position and include adjacent matching lines
            val best = strongMatches.maxByOrNull { it.third.first }!!
            val anchorIdx = best.first
            val cluster = strongMatches
                .filter { kotlin.math.abs(it.first - anchorIdx) <= 3 }
                .map { it.second }
            return cluster.map { b ->
                ReadingHighlightBox(b.leftNorm, b.topNorm, b.rightNorm, b.bottomNorm)
            }
        }

        // Smooth positional fallback so user always sees live reading progress on the PDF page
        val fallbackIdx = ((approxY * blocks.lastIndex).toInt()).coerceIn(0, blocks.lastIndex)
        val fb = blocks[fallbackIdx]
        return listOf(ReadingHighlightBox(fb.leftNorm, fb.topNorm, fb.rightNorm, fb.bottomNorm))
    }

    private fun tokenizeForMatch(text: String): Set<String> =
        text.lowercase()
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.length >= 2 }
            .toSet()

    private fun startForegroundMediaService(title: String, line: String) {
        try {
            val intent = Intent(context, AudiobookPlaybackService::class.java).apply {
                action = AudiobookPlaybackService.ACTION_START
                putExtra(AudiobookPlaybackService.EXTRA_TITLE, title)
                putExtra(AudiobookPlaybackService.EXTRA_SUBTITLE, line.take(80))
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } catch (_: Exception) {
            // Gracefully ignore if notification permission not granted yet; TTS continues cleanly.
        }
    }

    private fun stopForegroundMediaService() {
        try {
            context.stopService(Intent(context, AudiobookPlaybackService::class.java))
        } catch (_: Exception) {
        }
    }

    fun release() {
        stop()
        tts?.shutdown()
    }
}

class AudiobookPlaybackService : Service() {
    companion object {
        const val CHANNEL_ID = "foliopdf_audiobook_channel"
        const val NOTIFICATION_ID = 4401
        const val ACTION_START = "com.example.AUDIO_START"
        const val ACTION_STOP = "com.example.AUDIO_STOP"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_SUBTITLE = "extra_subtitle"
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        createChannel()
        val title = intent?.getStringExtra(EXTRA_TITLE) ?: "FolioPDF Audiobook"
        val subtitle = intent?.getStringExtra(EXTRA_SUBTITLE) ?: "Reading aloud…"
        val notification = buildNotification(title, subtitle)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        return START_NOT_STICKY
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.audiobook_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.audiobook_channel_desc)
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    private fun buildNotification(title: String, subtitle: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, AudiobookPlaybackService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setContentIntent(openIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_media_pause, "Stop", stopIntent)
            .build()
    }
}

class VoiceNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var activeFile: File? = null
    private var startTimestampMs: Long = 0L

    fun startRecording(outputFile: File): Boolean {
        return try {
            stopRecording()
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setOutputFile(outputFile.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            activeFile = outputFile
            startTimestampMs = System.currentTimeMillis()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun stopRecording(): Pair<File, Int>? {
        val file = activeFile ?: return null
        val durationSec = ((System.currentTimeMillis() - startTimestampMs) / 1000L).toInt().coerceAtLeast(1)
        return try {
            recorder?.stop()
            recorder?.release()
            recorder = null
            activeFile = null
            file to durationSec
        } catch (_: Exception) {
            recorder?.release()
            recorder = null
            activeFile = null
            null
        }
    }

    fun playAudio(filePath: String, onCompleted: () -> Unit = {}) {
        stopPlayback()
        val f = File(filePath)
        if (!f.exists()) return
        try {
            player = MediaPlayer().apply {
                setDataSource(filePath)
                setOnCompletionListener {
                    stopPlayback()
                    onCompleted()
                }
                prepare()
                start()
            }
        } catch (_: Exception) {
            stopPlayback()
        }
    }

    fun stopPlayback() {
        try {
            player?.stop()
            player?.release()
        } catch (_: Exception) {
        }
        player = null
    }
}
