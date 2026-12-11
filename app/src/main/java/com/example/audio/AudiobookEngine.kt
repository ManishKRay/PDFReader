package com.example.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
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

data class ReadingHighlightBox(
    val leftNorm: Float,
    val topNorm: Float,
    val rightNorm: Float,
    val bottomNorm: Float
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
    val speechRate: Float = 0.96f,
    val speechPitch: Float = 1.0f,
    val preferStudioHdVoices: Boolean = true,
    val autoMatchHindiEnglish: Boolean = true,
    val sleepTimerRemainingSec: Int = 0,
    val voiceModules: List<VoiceModule> = HumanVoiceCatalog.initialPlaceholderModules(),
    val selectedVoiceModuleId: String = HumanVoiceCatalog.initialPlaceholderModules().first().id,
    val previewingVoiceModuleId: String? = null,
    val activeEngineName: String = "",
    val availableVoices: List<String> = emptyList(),
    val selectedVoiceName: String = ""
) {
    val selectedVoiceModule: VoiceModule?
        get() = voiceModules.firstOrNull { it.id == selectedVoiceModuleId }
}

class AudiobookController(private val context: Context) {
    companion object {
        private const val GOOGLE_TTS_ENGINE = "com.google.android.tts"
        private const val NATURAL_BREATH_MS = 140L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tts: TextToSpeech? = null
    private var voicesByName: Map<String, Voice> = emptyMap()
    private var allDeviceVoices: List<Voice> = emptyList()
    private var sleepJob: Job? = null
    private var onPageFinishedCallback: (() -> Unit)? = null
    private var currentPageLineBlocks: List<TranslatedTextBlock> = emptyList()
    private var triedDefaultEngineFallback = false
    private var retriedLocalForUtteranceId: String? = null

    private val _state = MutableStateFlow(AudiobookState())
    val state: StateFlow<AudiobookState> = _state.asStateFlow()

    init {
        AudiobookPlaybackService.activeController = this
        initTtsEngine(preferGoogleEngine = true)
    }

    private fun initTtsEngine(preferGoogleEngine: Boolean) {
        val listener = TextToSpeech.OnInitListener { status ->
            if (status == TextToSpeech.SUCCESS) {
                onTtsReady(if (preferGoogleEngine) GOOGLE_TTS_ENGINE else "system")
            } else if (preferGoogleEngine && !triedDefaultEngineFallback) {
                triedDefaultEngineFallback = true
                tts?.shutdown()
                initTtsEngine(preferGoogleEngine = false)
            }
        }
        tts = if (preferGoogleEngine && isPackageInstalled(GOOGLE_TTS_ENGINE)) {
            TextToSpeech(context.applicationContext, listener, GOOGLE_TTS_ENGINE)
        } else {
            triedDefaultEngineFallback = true
            TextToSpeech(context.applicationContext, listener)
        }
    }

    private fun isPackageInstalled(pkg: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(pkg, 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun onTtsReady(engineTag: String) {
        val engine = tts ?: return
        engine.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        refreshVoicesInternal(engineTag)
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                handleUtteranceError(utteranceId)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                handleUtteranceError(utteranceId)
            }

            override fun onDone(utteranceId: String?) {
                when {
                    utteranceId?.startsWith("sent_") == true -> {
                        scope.launch { handleSentenceFinished() }
                    }
                    utteranceId?.startsWith("preview_") == true -> {
                        scope.launch {
                            _state.update { it.copy(previewingVoiceModuleId = null) }
                        }
                    }
                }
            }
        })
    }

    fun refreshAvailableVoices() {
        refreshVoicesInternal(_state.value.activeEngineName)
    }

    private fun refreshVoicesInternal(engineTag: String) {
        val engine = tts ?: return
        val voices = runCatching { engine.voices.orEmpty().toList() }.getOrDefault(emptyList())
        allDeviceVoices = voices
        voicesByName = voices.associateBy { it.name }

        val discoveredModules = HumanVoiceCatalog.buildFromDeviceVoices(voices)
        val currentSelectedId = _state.value.selectedVoiceModuleId
        val chosenModule = discoveredModules.firstOrNull { it.id == currentSelectedId }
            ?: discoveredModules.firstOrNull {
                it.languageGroup == VoiceLanguageGroup.INDIAN_ENGLISH && it.gender == VoiceGender.FEMALE
            }
            ?: discoveredModules.firstOrNull()

        val sortedRawNames = voices
            .sortedWith(
                compareBy<Voice>(
                    { !(it.locale.country.equals("IN", ignoreCase = true) || it.locale.language.equals("hi", ignoreCase = true)) },
                    { -it.quality },
                    { it.name }
                )
            )
            .map { it.name }

        _state.update {
            it.copy(
                isReady = true,
                activeEngineName = engineTag,
                voiceModules = discoveredModules,
                selectedVoiceModuleId = chosenModule?.id ?: it.selectedVoiceModuleId,
                availableVoices = sortedRawNames
            )
        }

        if (chosenModule != null) {
            applyVoiceModuleInternal(chosenModule, restartIfPlaying = false)
        }
    }

    private fun handleUtteranceError(utteranceId: String?) {
        if (utteranceId == null) return
        scope.launch {
            if (utteranceId.startsWith("preview_")) {
                val modId = _state.value.previewingVoiceModuleId
                val mod = _state.value.voiceModules.firstOrNull { it.id == modId }
                if (mod != null && mod.hasOfflineSupport && retriedLocalForUtteranceId != utteranceId) {
                    retriedLocalForUtteranceId = utteranceId
                    bindModuleVoiceToEngine(mod, forceOfflineLocal = true)
                    tts?.setSpeechRate(_state.value.speechRate)
                    tts?.setPitch(_state.value.speechPitch)
                    tts?.speak(mod.samplePhrase, TextToSpeech.QUEUE_FLUSH, null, "preview_local_${System.currentTimeMillis()}")
                } else {
                    _state.update { it.copy(previewingVoiceModuleId = null) }
                }
                return@launch
            }
            if (utteranceId.startsWith("sent_") && _state.value.isPlaying) {
                // If an online HD (-network) voice timed out or failed, immediately switch to the
                // exact same speaker's local offline neural voice and retry the sentence seamlessly!
                if (retriedLocalForUtteranceId != utteranceId) {
                    retriedLocalForUtteranceId = utteranceId
                    speakCurrentSentence(forceOfflineLocal = true)
                } else {
                    handleSentenceFinished()
                }
            }
        }
    }

    fun cleanPdfTextForAudio(raw: String, smartClean: Boolean): List<String> =
        HumanVoiceCatalog.smoothTextForNaturalNarration(raw, smartClean)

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
                isPlaying = true,
                previewingVoiceModuleId = null
            )
        }
        updateForegroundMediaService(title, sentences.first(), isPlaying = true)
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
            "Word ${idx + 1}, ${w.word}. Meaning: ${w.englishMeaning}. Translation: ${w.translatedMeaning}."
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
                isPlaying = true,
                previewingVoiceModuleId = null
            )
        }
        updateForegroundMediaService("Vocabulary Revision", script.first(), isPlaying = true)
        speakCurrentSentence()
    }

    fun togglePlayPause() {
        val current = _state.value
        if (current.sentences.isEmpty()) return
        val currentLine = current.sentences.getOrElse(current.currentSentenceIndex) { "" }
        if (current.isPlaying) {
            tts?.stop()
            _state.update { it.copy(isPlaying = false) }
            updateForegroundMediaService(current.documentTitle, currentLine, isPlaying = false)
        } else {
            _state.update { it.copy(isPlaying = true) }
            updateForegroundMediaService(current.documentTitle, currentLine, isPlaying = true)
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
        updateForegroundMediaService(s.documentTitle, s.sentences[clamped], isPlaying = true)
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
        // Keep pitch strictly in natural human range so voices never sound robotic or distorted
        val clamped = pitch.coerceIn(0.85f, 1.15f)
        tts?.setPitch(clamped)
        _state.update { it.copy(speechPitch = clamped) }
        if (_state.value.isPlaying) speakCurrentSentence()
    }

    fun resetNaturalTone() {
        setSpeechPitch(1.0f)
    }

    fun setPreferStudioHdVoices(enabled: Boolean) {
        _state.update { it.copy(preferStudioHdVoices = enabled) }
        _state.value.selectedVoiceModule?.let { mod ->
            applyVoiceModuleInternal(mod, restartIfPlaying = _state.value.isPlaying)
        }
    }

    fun setAutoMatchHindiEnglish(enabled: Boolean) {
        _state.update { it.copy(autoMatchHindiEnglish = enabled) }
        if (_state.value.isPlaying) speakCurrentSentence()
    }

    fun selectVoiceModule(moduleId: String) {
        val module = _state.value.voiceModules.firstOrNull { it.id == moduleId } ?: return
        applyVoiceModuleInternal(module, restartIfPlaying = _state.value.isPlaying)
    }

    fun previewVoiceModule(moduleId: String) {
        val mod = _state.value.voiceModules.firstOrNull { it.id == moduleId } ?: return
        val wasPlaying = _state.value.isPlaying
        if (wasPlaying) {
            tts?.stop()
            _state.update { it.copy(isPlaying = false) }
        }
        applyVoiceModuleInternal(mod, restartIfPlaying = false)
        _state.update { it.copy(previewingVoiceModuleId = mod.id) }
        tts?.setSpeechRate(_state.value.speechRate)
        // Always preview at pure 1.0f natural human pitch
        tts?.setPitch(1.0f)
        tts?.speak(mod.samplePhrase, TextToSpeech.QUEUE_FLUSH, null, "preview_${System.currentTimeMillis()}")
    }

    fun previewCurrentVoice() {
        val mod = _state.value.selectedVoiceModule ?: _state.value.voiceModules.firstOrNull() ?: return
        previewVoiceModule(mod.id)
    }

    fun selectVoice(voiceName: String) {
        voicesByName[voiceName]?.let { v ->
            tts?.voice = v
            tts?.setPitch(1.0f)
            _state.update {
                it.copy(
                    selectedVoiceName = voiceName,
                    selectedVoiceModuleId = "",
                    speechPitch = 1.0f
                )
            }
            if (_state.value.isPlaying) speakCurrentSentence()
        }
    }

    private fun applyVoiceModuleInternal(module: VoiceModule, restartIfPlaying: Boolean) {
        val boundVoiceName = bindModuleVoiceToEngine(module, forceOfflineLocal = false)
        // Always reset pitch to pure 1.0f when switching human voices so each real voice
        // sounds 100% authentic and smooth (never distorted by a previous pitch slider value).
        tts?.setPitch(1.0f)
        _state.update {
            it.copy(
                selectedVoiceModuleId = module.id,
                selectedVoiceName = boundVoiceName.ifBlank { it.selectedVoiceName },
                speechPitch = 1.0f
            )
        }
        if (restartIfPlaying) {
            speakCurrentSentence()
        }
    }

    /**
     * Binds the exact verified Voice object for [module] on the Android TTS engine.
     * Never falls back to an opposite-gender voice!
     */
    private fun bindModuleVoiceToEngine(module: VoiceModule, forceOfflineLocal: Boolean): String {
        val engine = tts ?: return ""
        val online = !forceOfflineLocal && isNetworkAvailable()
        val preferredName = module.preferredDeviceVoiceName(
            preferStudioHd = _state.value.preferStudioHdVoices && !forceOfflineLocal,
            isOnline = online
        )
        val exactVoice = preferredName?.let { voicesByName[it] }
            ?: module.localVoiceName?.let { voicesByName[it] }
            ?: module.networkVoiceName?.let { voicesByName[it] }

        if (exactVoice != null) {
            engine.voice = exactVoice
            return exactVoice.name
        }

        // Clean locale fallback if voices list was temporarily empty during cold start
        val targetLocale = if (module.countryCode.isNotBlank()) {
            Locale(module.languageCode, module.countryCode)
        } else {
            Locale(module.languageCode)
        }
        val langRes = engine.setLanguage(targetLocale)
        if (langRes == TextToSpeech.LANG_MISSING_DATA || langRes == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale(module.languageCode))
        }
        return engine.voice?.name.orEmpty()
    }

    /**
     * Picks the best voice module for a specific sentence. When Auto-Match Hindi/English is ON:
     * - Devanagari Hindi sentences spoken with an English voice automatically borrow a verified
     *   same-gender Hindi human voice (Female -> Hindi Female, Male -> Hindi Male).
     * - English sentences spoken with a Hindi voice automatically borrow a verified same-gender
     *   Indian English human voice so English words sound crisp and natural!
     */
    private fun resolveVoiceModuleForSentence(sentence: String): VoiceModule? {
        val cur = _state.value
        val selected = cur.selectedVoiceModule ?: return null
        if (!cur.autoMatchHindiEnglish) return selected

        val isHindiText = HumanVoiceCatalog.isPredominantlyHindi(sentence)
        val selectedIsHindi = selected.languageCode.equals("hi", ignoreCase = true)

        if (isHindiText && !selectedIsHindi) {
            return cur.voiceModules.firstOrNull {
                it.languageGroup == VoiceLanguageGroup.HINDI && it.gender == selected.gender
            } ?: cur.voiceModules.firstOrNull {
                it.languageGroup == VoiceLanguageGroup.HINDI
            } ?: selected
        }
        if (!isHindiText && selectedIsHindi) {
            return cur.voiceModules.firstOrNull {
                it.languageGroup == VoiceLanguageGroup.INDIAN_ENGLISH && it.gender == selected.gender
            } ?: cur.voiceModules.firstOrNull {
                it.languageGroup == VoiceLanguageGroup.INDIAN_ENGLISH
            } ?: selected
        }
        return selected
    }

    private fun isNetworkAvailable(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (_: Exception) {
            false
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
        val clean = word.trim()
        if (clean.isBlank()) return
        val mod = resolveVoiceModuleForSentence(clean)
        if (mod != null) {
            bindModuleVoiceToEngine(mod, forceOfflineLocal = false)
        }
        tts?.setSpeechRate(0.92f)
        tts?.setPitch(1.0f)
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "word_${System.currentTimeMillis()}")
    }

    fun stop() {
        tts?.stop()
        sleepJob?.cancel()
        currentPageLineBlocks = emptyList()
        _state.update {
            it.copy(
                isPlaying = false,
                previewingVoiceModuleId = null,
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
            updateForegroundMediaService(cur.documentTitle, cur.sentences[nextIdx], isPlaying = true)
            speakCurrentSentence(addLeadingBreath = true)
        } else {
            val callback = onPageFinishedCallback
            if (callback != null && !cur.isVocabRevisionMode) {
                callback.invoke()
            } else {
                stop()
            }
        }
    }

    private fun speakCurrentSentence(
        forceOfflineLocal: Boolean = false,
        addLeadingBreath: Boolean = false
    ) {
        val cur = _state.value
        val sentence = cur.sentences.getOrNull(cur.currentSentenceIndex) ?: return
        val engine = tts ?: return

        val mod = resolveVoiceModuleForSentence(sentence)
        if (mod != null) {
            bindModuleVoiceToEngine(mod, forceOfflineLocal = forceOfflineLocal)
        }

        engine.setSpeechRate(cur.speechRate)
        engine.setPitch(cur.speechPitch)

        val uttId = "sent_${cur.currentSentenceIndex}_${System.currentTimeMillis()}"
        if (addLeadingBreath) {
            engine.playSilentUtterance(NATURAL_BREATH_MS, TextToSpeech.QUEUE_FLUSH, "breath_${cur.currentSentenceIndex}")
            engine.speak(sentence, TextToSpeech.QUEUE_ADD, null, uttId)
        } else {
            engine.speak(sentence, TextToSpeech.QUEUE_FLUSH, null, uttId)
        }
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
            val best = strongMatches.maxByOrNull { it.third.first }!!
            val anchorIdx = best.first
            val cluster = strongMatches
                .filter { kotlin.math.abs(it.first - anchorIdx) <= 3 }
                .map { it.second }
            return cluster.map { b ->
                ReadingHighlightBox(b.leftNorm, b.topNorm, b.rightNorm, b.bottomNorm)
            }
        }

        val fallbackIdx = ((approxY * blocks.lastIndex).toInt()).coerceIn(0, blocks.lastIndex)
        val fb = blocks[fallbackIdx]
        return listOf(ReadingHighlightBox(fb.leftNorm, fb.topNorm, fb.rightNorm, fb.bottomNorm))
    }

    private fun tokenizeForMatch(text: String): Set<String> =
        text.lowercase()
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.length >= 2 }
            .toSet()

    fun refreshNotificationIfActive() {
        val cur = _state.value
        if (cur.sentences.isNotEmpty()) {
            val line = cur.sentences.getOrElse(cur.currentSentenceIndex) { "" }
            updateForegroundMediaService(cur.documentTitle, line, isPlaying = cur.isPlaying)
        }
    }

    private fun updateForegroundMediaService(title: String, line: String, isPlaying: Boolean) {
        try {
            val intent = Intent(context, AudiobookPlaybackService::class.java).apply {
                action = AudiobookPlaybackService.ACTION_UPDATE
                putExtra(AudiobookPlaybackService.EXTRA_TITLE, title)
                putExtra(AudiobookPlaybackService.EXTRA_SUBTITLE, line.take(120))
                putExtra(AudiobookPlaybackService.EXTRA_IS_PLAYING, isPlaying)
            }
            if (isPlaying) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.startService(intent)
            }
        } catch (_: Exception) {
        }
    }

    private fun stopForegroundMediaService() {
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.cancel(AudiobookPlaybackService.NOTIFICATION_ID)
            context.stopService(Intent(context, AudiobookPlaybackService::class.java))
        } catch (_: Exception) {
        }
    }

    fun release() {
        stop()
        if (AudiobookPlaybackService.activeController === this) {
            AudiobookPlaybackService.activeController = null
        }
        tts?.shutdown()
    }
}

class AudiobookNotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val controller = AudiobookPlaybackService.activeController
        when (intent?.action) {
            AudiobookPlaybackService.ACTION_PLAY_PAUSE -> {
                if (controller != null) {
                    controller.togglePlayPause()
                } else {
                    clearStaleNotification(context)
                }
            }
            AudiobookPlaybackService.ACTION_PREV -> {
                controller?.prevSentence()
            }
            AudiobookPlaybackService.ACTION_NEXT -> {
                controller?.nextSentence()
            }
            AudiobookPlaybackService.ACTION_STOP -> {
                if (controller != null) {
                    controller.stop()
                } else {
                    clearStaleNotification(context)
                }
            }
        }
    }

    private fun clearStaleNotification(context: Context) {
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.cancel(AudiobookPlaybackService.NOTIFICATION_ID)
            context.stopService(Intent(context, AudiobookPlaybackService::class.java))
        } catch (_: Exception) {
        }
    }
}

class AudiobookPlaybackService : Service() {
    companion object {
        const val CHANNEL_ID = "foliopdf_audiobook_channel"
        const val NOTIFICATION_ID = 4401
        const val ACTION_START = "com.example.AUDIO_START"
        const val ACTION_UPDATE = "com.example.AUDIO_UPDATE"
        const val ACTION_PLAY_PAUSE = "com.example.AUDIO_PLAY_PAUSE"
        const val ACTION_PREV = "com.example.AUDIO_PREV"
        const val ACTION_NEXT = "com.example.AUDIO_NEXT"
        const val ACTION_STOP = "com.example.AUDIO_STOP"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_SUBTITLE = "extra_subtitle"
        const val EXTRA_IS_PLAYING = "extra_is_playing"

        @Volatile
        internal var activeController: AudiobookController? = null
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                val nm = getSystemService(NotificationManager::class.java)
                nm?.cancel(NOTIFICATION_ID)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PLAY_PAUSE -> {
                activeController?.togglePlayPause()
                return START_NOT_STICKY
            }
            ACTION_PREV -> {
                activeController?.prevSentence()
                return START_NOT_STICKY
            }
            ACTION_NEXT -> {
                activeController?.nextSentence()
                return START_NOT_STICKY
            }
        }

        createChannel()
        val title = intent?.getStringExtra(EXTRA_TITLE)?.takeIf { it.isNotBlank() } ?: "FolioPDF Read Aloud"
        val subtitle = intent?.getStringExtra(EXTRA_SUBTITLE)?.takeIf { it.isNotBlank() } ?: "Reading aloud…"
        val isPlaying = intent?.getBooleanExtra(EXTRA_IS_PLAYING, true) ?: true
        val notification = buildNotification(title, subtitle, isPlaying)

        if (isPlaying) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } else {
            stopForeground(STOP_FOREGROUND_DETACH)
            val nm = getSystemService(NotificationManager::class.java)
            nm?.notify(NOTIFICATION_ID, notification)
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
                    setShowBadge(false)
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    private fun actionBroadcastPendingIntent(actionName: String, requestCode: Int): PendingIntent {
        val actionIntent = Intent(this, AudiobookNotificationActionReceiver::class.java).apply {
            action = actionName
        }
        return PendingIntent.getBroadcast(
            this,
            requestCode,
            actionIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun buildNotification(title: String, subtitle: String, isPlaying: Boolean): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val prevIntent = actionBroadcastPendingIntent(ACTION_PREV, 10)
        val playPauseIntent = actionBroadcastPendingIntent(ACTION_PLAY_PAUSE, 11)
        val stopIntent = actionBroadcastPendingIntent(ACTION_STOP, 12)

        val playPauseIcon = if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val playPauseLabel = if (isPlaying) "Pause" else "Play"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setSubText(if (isPlaying) "Playing" else "Paused")
            .setStyle(NotificationCompat.BigTextStyle().bigText(subtitle))
            .setContentIntent(openIntent)
            .setDeleteIntent(stopIntent)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setOngoing(isPlaying)
            .addAction(android.R.drawable.ic_media_previous, "Previous", prevIntent)
            .addAction(playPauseIcon, playPauseLabel, playPauseIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopIntent)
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
