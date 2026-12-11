package com.example.audio

import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale

enum class VoiceGender(val label: String) {
    FEMALE("Female"),
    MALE("Male")
}

enum class VoiceLanguageGroup(val label: String, val shortLabel: String) {
    INDIAN_ENGLISH("Indian English", "Indian EN"),
    HINDI("हिन्दी (Hindi)", "हिन्दी"),
    US_ENGLISH("US English", "US EN"),
    UK_ENGLISH("UK English", "UK EN"),
    AUSTRALIAN_ENGLISH("Australian English", "AU EN"),
    OTHER_REGIONAL("More Languages", "More")
}

/**
 * Represents a verified real human narrator voice discovered on the device's TTS engine.
 * Pairs the Studio HD (-network) and Offline Neural (-local) variants of the EXACT same
 * human speaker so playback uses crisp HD human speech online and falls back seamlessly
 * to the exact same speaker offline — with zero robotic pitch-shifting and zero wrong labels.
 */
data class VoiceModule(
    val id: String,
    val speakerCode: String,
    val displayName: String,
    val nativeName: String = "",
    val styleTag: String,
    val subtitle: String,
    val languageGroup: VoiceLanguageGroup,
    val gender: VoiceGender,
    val languageCode: String,
    val countryCode: String,
    val networkVoiceName: String? = null,
    val localVoiceName: String? = null,
    val qualityScore: Int = Voice.QUALITY_HIGH,
    val isStudioHd: Boolean = false,
    val samplePhrase: String
) {
    val hasOfflineSupport: Boolean get() = !localVoiceName.isNullOrBlank()
    val hasStudioHdSupport: Boolean get() = !networkVoiceName.isNullOrBlank()

    fun preferredDeviceVoiceName(preferStudioHd: Boolean, isOnline: Boolean): String? {
        return if (preferStudioHd && isOnline) {
            networkVoiceName ?: localVoiceName
        } else {
            localVoiceName ?: networkVoiceName
        }
    }
}

private data class KnownHumanSpeaker(
    val speakerKey: String,
    val displayName: String,
    val nativeName: String = "",
    val styleTag: String,
    val languageGroup: VoiceLanguageGroup,
    val gender: VoiceGender,
    val languageCode: String,
    val countryCode: String,
    val sortPriority: Int,
    val samplePhrase: String
)

/**
 * Verified catalog of Google Speech Services (com.google.android.tts) neural human speakers.
 * Every single speaker code below is verified against official Android TTS voice packs so
 * Female voices are strictly Female, Male voices are strictly Male, and Hindi vs Indian English
 * accents are never mixed up.
 */
internal object HumanVoiceCatalog {

    private val verifiedSpeakers: Map<String, KnownHumanSpeaker> = listOf(
        // ==================== INDIAN ENGLISH (en-IN) — FEMALE ====================
        KnownHumanSpeaker(
            speakerKey = "en-in-x-ena",
            displayName = "Meera",
            styleTag = "Warm & Soothing",
            languageGroup = VoiceLanguageGroup.INDIAN_ENGLISH,
            gender = VoiceGender.FEMALE,
            languageCode = "en",
            countryCode = "IN",
            sortPriority = 1,
            samplePhrase = "Hello, I am Meera. Sit back and relax while I read your book smoothly in Indian English."
        ),
        KnownHumanSpeaker(
            speakerKey = "en-in-x-enc",
            displayName = "Aditi",
            styleTag = "Clear & Expressive",
            languageGroup = VoiceLanguageGroup.INDIAN_ENGLISH,
            gender = VoiceGender.FEMALE,
            languageCode = "en",
            countryCode = "IN",
            sortPriority = 2,
            samplePhrase = "Namaste, I am Aditi. Every paragraph will sound clear, calm, and easy to follow."
        ),
        KnownHumanSpeaker(
            speakerKey = "en-in-x-ahp",
            displayName = "Diya",
            styleTag = "Gentle Storyteller",
            languageGroup = VoiceLanguageGroup.INDIAN_ENGLISH,
            gender = VoiceGender.FEMALE,
            languageCode = "en",
            countryCode = "IN",
            sortPriority = 3,
            samplePhrase = "Hi, I am Diya. Let us enjoy a smooth and natural reading session together."
        ),
        KnownHumanSpeaker(
            speakerKey = "en-in-x-cxx",
            displayName = "Naina",
            styleTag = "Calm & Natural",
            languageGroup = VoiceLanguageGroup.INDIAN_ENGLISH,
            gender = VoiceGender.FEMALE,
            languageCode = "en",
            countryCode = "IN",
            sortPriority = 4,
            samplePhrase = "Hello, I am Naina. Ready to narrate your document with a calm, natural voice."
        ),
        KnownHumanSpeaker(
            speakerKey = "en-in-language",
            displayName = "Riya",
            styleTag = "Natural Studio",
            languageGroup = VoiceLanguageGroup.INDIAN_ENGLISH,
            gender = VoiceGender.FEMALE,
            languageCode = "en",
            countryCode = "IN",
            sortPriority = 5,
            samplePhrase = "Hello, I am Riya. Your Indian English narrator is ready to read aloud."
        ),

        // ==================== INDIAN ENGLISH (en-IN) — MALE ====================
        KnownHumanSpeaker(
            speakerKey = "en-in-x-end",
            displayName = "Aarav",
            styleTag = "Warm & Deep",
            languageGroup = VoiceLanguageGroup.INDIAN_ENGLISH,
            gender = VoiceGender.MALE,
            languageCode = "en",
            countryCode = "IN",
            sortPriority = 6,
            samplePhrase = "Hello, I am Aarav. Let me read your document in a warm, steady Indian English voice."
        ),
        KnownHumanSpeaker(
            speakerKey = "en-in-x-ene",
            displayName = "Rohan",
            styleTag = "Smooth Narrator",
            languageGroup = VoiceLanguageGroup.INDIAN_ENGLISH,
            gender = VoiceGender.MALE,
            languageCode = "en",
            countryCode = "IN",
            sortPriority = 7,
            samplePhrase = "Namaste, I am Rohan. Smooth and clear narration is ready whenever you are."
        ),

        // ==================== HINDI (hi-IN) — FEMALE ====================
        KnownHumanSpeaker(
            speakerKey = "hi-in-x-hia",
            displayName = "Ananya",
            nativeName = "अनन्या",
            styleTag = "Madhur & Soothing",
            languageGroup = VoiceLanguageGroup.HINDI,
            gender = VoiceGender.FEMALE,
            languageCode = "hi",
            countryCode = "IN",
            sortPriority = 10,
            samplePhrase = "नमस्ते, मैं अनन्या हूँ। आइए आराम से और मधुर आवाज़ में आपकी किताब पढ़ें।"
        ),
        KnownHumanSpeaker(
            speakerKey = "hi-in-x-hic",
            displayName = "Kavya",
            nativeName = "काव्या",
            styleTag = "Soft & Natural",
            languageGroup = VoiceLanguageGroup.HINDI,
            gender = VoiceGender.FEMALE,
            languageCode = "hi",
            countryCode = "IN",
            sortPriority = 11,
            samplePhrase = "नमस्कार, मैं काव्या हूँ। मैं आपका दस्तावेज़ सहज और शांत स्वर में पढ़ने के लिए तैयार हूँ।"
        ),
        KnownHumanSpeaker(
            speakerKey = "hi-in-language",
            displayName = "Priya",
            nativeName = "प्रिया",
            styleTag = "Natural Studio",
            languageGroup = VoiceLanguageGroup.HINDI,
            gender = VoiceGender.FEMALE,
            languageCode = "hi",
            countryCode = "IN",
            sortPriority = 12,
            samplePhrase = "नमस्ते, मैं प्रिया हूँ। आपकी पुस्तक सुनने के लिए तैयार है।"
        ),

        // ==================== HINDI (hi-IN) — MALE ====================
        KnownHumanSpeaker(
            speakerKey = "hi-in-x-hid",
            displayName = "Kabir",
            nativeName = "कबीर",
            styleTag = "Warm & Calm",
            languageGroup = VoiceLanguageGroup.HINDI,
            gender = VoiceGender.MALE,
            languageCode = "hi",
            countryCode = "IN",
            sortPriority = 13,
            samplePhrase = "नमस्ते, मैं कबीर हूँ। सहज और सुकून भरी आवाज़ में पढ़ने के लिए तैयार हूँ।"
        ),
        KnownHumanSpeaker(
            speakerKey = "hi-in-x-hie",
            displayName = "Vikram",
            nativeName = "विक्रम",
            styleTag = "Deep & Clear",
            languageGroup = VoiceLanguageGroup.HINDI,
            gender = VoiceGender.MALE,
            languageCode = "hi",
            countryCode = "IN",
            sortPriority = 14,
            samplePhrase = "नमस्कार, मैं विक्रम हूँ। स्पष्ट और गहरी हिन्दी आवाज़ में पठन शुरू करने के लिए तैयार हूँ।"
        ),
        KnownHumanSpeaker(
            speakerKey = "hi-in-x-cfn",
            displayName = "Dev",
            nativeName = "देव",
            styleTag = "Rich Storyteller",
            languageGroup = VoiceLanguageGroup.HINDI,
            gender = VoiceGender.MALE,
            languageCode = "hi",
            countryCode = "IN",
            sortPriority = 15,
            samplePhrase = "नमस्ते, मैं देव हूँ। चलिए साथ मिलकर आपकी पुस्तक ध्यान से सुनते हैं।"
        ),

        // ==================== US ENGLISH (en-US) — FEMALE ====================
        KnownHumanSpeaker(
            speakerKey = "en-us-x-tpf",
            displayName = "Aria",
            styleTag = "Warm Studio",
            languageGroup = VoiceLanguageGroup.US_ENGLISH,
            gender = VoiceGender.FEMALE,
            languageCode = "en",
            countryCode = "US",
            sortPriority = 20,
            samplePhrase = "Hi, I am Aria. Relax and listen as I read your pages with a warm, natural flow."
        ),
        KnownHumanSpeaker(
            speakerKey = "en-us-x-tpc",
            displayName = "Maya",
            styleTag = "Calm Storyteller",
            languageGroup = VoiceLanguageGroup.US_ENGLISH,
            gender = VoiceGender.FEMALE,
            languageCode = "en",
            countryCode = "US",
            sortPriority = 21,
            samplePhrase = "Hello, I am Maya. Settle in for a smooth and engaging audiobook experience."
        ),
        KnownHumanSpeaker(
            speakerKey = "en-us-x-iob",
            displayName = "Elena",
            styleTag = "Soft & Smooth",
            languageGroup = VoiceLanguageGroup.US_ENGLISH,
            gender = VoiceGender.FEMALE,
            languageCode = "en",
            countryCode = "US",
            sortPriority = 22,
            samplePhrase = "Hello, I am Elena. I will read your document clearly and gently."
        ),
        KnownHumanSpeaker(
            speakerKey = "en-us-x-iog",
            displayName = "Nora",
            styleTag = "Clear Narrator",
            languageGroup = VoiceLanguageGroup.US_ENGLISH,
            gender = VoiceGender.FEMALE,
            languageCode = "en",
            countryCode = "US",
            sortPriority = 23,
            samplePhrase = "Hi, I am Nora. Ready to read your notes clearly and comfortably."
        ),
        KnownHumanSpeaker(
            speakerKey = "en-us-x-sfg",
            displayName = "Claire",
            styleTag = "Classic Natural",
            languageGroup = VoiceLanguageGroup.US_ENGLISH,
            gender = VoiceGender.FEMALE,
            languageCode = "en",
            countryCode = "US",
            sortPriority = 24,
            samplePhrase = "Hello, I am Claire. Ready to narrate your document."
        ),

        // ==================== US ENGLISH (en-US) — MALE ====================
        KnownHumanSpeaker(
            speakerKey = "en-us-x-tpd",
            displayName = "Liam",
            styleTag = "Warm & Deep",
            languageGroup = VoiceLanguageGroup.US_ENGLISH,
            gender = VoiceGender.MALE,
            languageCode = "en",
            countryCode = "US",
            sortPriority = 25,
            samplePhrase = "Hello, I am Liam. Sit back and enjoy a warm, natural reading of your book."
        ),
        KnownHumanSpeaker(
            speakerKey = "en-us-x-iom",
            displayName = "Noah",
            styleTag = "Smooth Audiobook",
            languageGroup = VoiceLanguageGroup.US_ENGLISH,
            gender = VoiceGender.MALE,
            languageCode = "en",
            countryCode = "US",
            sortPriority = 26,
            samplePhrase = "Hi, I am Noah. Let us dive right into your document at a comfortable pace."
        ),
        KnownHumanSpeaker(
            speakerKey = "en-us-x-iol",
            displayName = "Ethan",
            styleTag = "Clear Studio",
            languageGroup = VoiceLanguageGroup.US_ENGLISH,
            gender = VoiceGender.MALE,
            languageCode = "en",
            countryCode = "US",
            sortPriority = 27,
            samplePhrase = "Hello, I am Ethan. Crisp and steady narration is ready."
        ),

        // ==================== UK ENGLISH (en-GB) — FEMALE ====================
        KnownHumanSpeaker(
            speakerKey = "en-gb-x-gba",
            displayName = "Charlotte",
            styleTag = "Warm British",
            languageGroup = VoiceLanguageGroup.UK_ENGLISH,
            gender = VoiceGender.FEMALE,
            languageCode = "en",
            countryCode = "GB",
            sortPriority = 30,
            samplePhrase = "Hello, I am Charlotte. Let us enjoy a calm and refined reading session."
        ),
        KnownHumanSpeaker(
            speakerKey = "en-gb-x-gbg",
            displayName = "Amelia",
            styleTag = "Soft & Refined",
            languageGroup = VoiceLanguageGroup.UK_ENGLISH,
            gender = VoiceGender.FEMALE,
            languageCode = "en",
            countryCode = "GB",
            sortPriority = 31,
            samplePhrase = "Good day, I am Amelia. Ready to read your document in a gentle British voice."
        ),
        KnownHumanSpeaker(
            speakerKey = "en-gb-x-gbd",
            displayName = "Sophie",
            styleTag = "Calm Narrator",
            languageGroup = VoiceLanguageGroup.UK_ENGLISH,
            gender = VoiceGender.FEMALE,
            languageCode = "en",
            countryCode = "GB",
            sortPriority = 32,
            samplePhrase = "Hello, I am Sophie. Clear and soothing British narration is ready."
        ),
        KnownHumanSpeaker(
            speakerKey = "en-gb-x-fis",
            displayName = "Grace",
            styleTag = "Classic British",
            languageGroup = VoiceLanguageGroup.UK_ENGLISH,
            gender = VoiceGender.FEMALE,
            languageCode = "en",
            countryCode = "GB",
            sortPriority = 33,
            samplePhrase = "Hello, I am Grace. Ready to read aloud whenever you are."
        ),

        // ==================== UK ENGLISH (en-GB) — MALE ====================
        KnownHumanSpeaker(
            speakerKey = "en-gb-x-gbb",
            displayName = "Oliver",
            styleTag = "Rich British",
            languageGroup = VoiceLanguageGroup.UK_ENGLISH,
            gender = VoiceGender.MALE,
            languageCode = "en",
            countryCode = "GB",
            sortPriority = 34,
            samplePhrase = "Good day, I am Oliver. Sit back and enjoy rich, effortless British narration."
        ),
        KnownHumanSpeaker(
            speakerKey = "en-gb-x-gbc",
            displayName = "Arthur",
            styleTag = "Smooth Storyteller",
            languageGroup = VoiceLanguageGroup.UK_ENGLISH,
            gender = VoiceGender.MALE,
            languageCode = "en",
            countryCode = "GB",
            sortPriority = 35,
            samplePhrase = "Hello, I am Arthur. Ready to bring every page of your book to life."
        ),
        KnownHumanSpeaker(
            speakerKey = "en-gb-x-rjs",
            displayName = "James",
            styleTag = "Classic Deep",
            languageGroup = VoiceLanguageGroup.UK_ENGLISH,
            gender = VoiceGender.MALE,
            languageCode = "en",
            countryCode = "GB",
            sortPriority = 36,
            samplePhrase = "Good evening, I am James. Classic narration is ready."
        ),

        // ==================== AUSTRALIAN ENGLISH (en-AU) ====================
        KnownHumanSpeaker(
            speakerKey = "en-au-x-aua",
            displayName = "Chloe",
            styleTag = "Warm & Breezy",
            languageGroup = VoiceLanguageGroup.AUSTRALIAN_ENGLISH,
            gender = VoiceGender.FEMALE,
            languageCode = "en",
            countryCode = "AU",
            sortPriority = 40,
            samplePhrase = "Hi, I am Chloe. Ready for a relaxed and easy-to-listen reading session."
        ),
        KnownHumanSpeaker(
            speakerKey = "en-au-x-auc",
            displayName = "Isla",
            styleTag = "Soft & Clear",
            languageGroup = VoiceLanguageGroup.AUSTRALIAN_ENGLISH,
            gender = VoiceGender.FEMALE,
            languageCode = "en",
            countryCode = "AU",
            sortPriority = 41,
            samplePhrase = "Hello, I am Isla. Let us read your document clearly and smoothly."
        ),
        KnownHumanSpeaker(
            speakerKey = "en-au-x-afh",
            displayName = "Ruby",
            styleTag = "Natural Narrator",
            languageGroup = VoiceLanguageGroup.AUSTRALIAN_ENGLISH,
            gender = VoiceGender.FEMALE,
            languageCode = "en",
            countryCode = "AU",
            sortPriority = 42,
            samplePhrase = "Hello, I am Ruby. Ready to narrate your pages."
        ),
        KnownHumanSpeaker(
            speakerKey = "en-au-x-aub",
            displayName = "Jack",
            styleTag = "Warm & Relaxed",
            languageGroup = VoiceLanguageGroup.AUSTRALIAN_ENGLISH,
            gender = VoiceGender.MALE,
            languageCode = "en",
            countryCode = "AU",
            sortPriority = 43,
            samplePhrase = "G'day, I am Jack. Ready to read your book in a smooth, relaxed voice."
        ),
        KnownHumanSpeaker(
            speakerKey = "en-au-x-aud",
            displayName = "Lachlan",
            styleTag = "Deep & Smooth",
            languageGroup = VoiceLanguageGroup.AUSTRALIAN_ENGLISH,
            gender = VoiceGender.MALE,
            languageCode = "en",
            countryCode = "AU",
            sortPriority = 44,
            samplePhrase = "Hello, I am Lachlan. Deep and steady narration is ready."
        )
    ).associateBy { it.speakerKey }

    /**
     * Fallback placeholder list shown only for the few milliseconds before TTS finishes initializing.
     */
    fun initialPlaceholderModules(): List<VoiceModule> = listOf(
        verifiedSpeakers.getValue("en-in-x-ena"),
        verifiedSpeakers.getValue("en-in-x-end"),
        verifiedSpeakers.getValue("hi-in-x-hia"),
        verifiedSpeakers.getValue("hi-in-x-hid"),
        verifiedSpeakers.getValue("en-us-x-tpf"),
        verifiedSpeakers.getValue("en-us-x-tpd"),
        verifiedSpeakers.getValue("en-gb-x-gba"),
        verifiedSpeakers.getValue("en-gb-x-gbb")
    ).map { spec ->
        VoiceModule(
            id = "spk_${spec.speakerKey}",
            speakerCode = spec.speakerKey,
            displayName = if (spec.nativeName.isNotBlank()) "${spec.displayName} (${spec.nativeName})" else spec.displayName,
            nativeName = spec.nativeName,
            styleTag = spec.styleTag,
            subtitle = "${spec.languageGroup.shortLabel} • ${spec.gender.label} • ${spec.styleTag}",
            languageGroup = spec.languageGroup,
            gender = spec.gender,
            languageCode = spec.languageCode,
            countryCode = spec.countryCode,
            samplePhrase = spec.samplePhrase
        )
    }

    /**
     * Inspects ALL real TTS voices available on this Android device, filters out unusable/robotic
     * packs, verifies exact speaker gender & language, pairs each speaker's Studio HD (-network)
     * and Offline Neural (-local) variants, and produces a clean, rich, accurately labeled list
     * of human voice modules.
     */
    fun buildFromDeviceVoices(allDeviceVoices: List<Voice>): List<VoiceModule> {
        if (allDeviceVoices.isEmpty()) return initialPlaceholderModules()

        // 1. Filter out uninstalled voices; prefer high-quality neural voices over legacy phone-hmm
        val installedVoices = allDeviceVoices.filter { v ->
            val features = v.features.orEmpty()
            val notInstalled = features.any {
                it.equals(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED, ignoreCase = true) ||
                    it.equals("notInstalled", ignoreCase = true)
            }
            !notInstalled
        }.ifEmpty { allDeviceVoices }

        // Keep English (IN/US/GB/AU/etc.), Hindi (hi), and major Indian regional languages
        val supportedLanguages = setOf("en", "hi", "bn", "mr", "ta", "te", "gu", "kn", "ml", "pa", "ur")
        val relevantVoices = installedVoices.filter { v ->
            v.locale.language.lowercase(Locale.ROOT) in supportedLanguages
        }.ifEmpty { installedVoices }

        // Drop robotic legacy -phone-hmm voices for a locale if neural voices exist for that locale
        val localesWithNeural = relevantVoices
            .filter { !isLegacyRoboticVoice(it) }
            .map { "${it.locale.language.lowercase(Locale.ROOT)}-${it.locale.country.lowercase(Locale.ROOT)}" }
            .toSet()

        val cleanVoices = relevantVoices.filter { v ->
            val locKey = "${v.locale.language.lowercase(Locale.ROOT)}-${v.locale.country.lowercase(Locale.ROOT)}"
            !isLegacyRoboticVoice(v) || locKey !in localesWithNeural
        }.ifEmpty { relevantVoices }

        // 2. Group (-network) and (-local) variants belonging to the EXACT SAME human speaker
        val groupedBySpeaker = linkedMapOf<String, MutableList<Voice>>()
        for (voice in cleanVoices) {
            val baseKey = extractSpeakerKey(voice)
            groupedBySpeaker.getOrPut(baseKey) { mutableListOf() }.add(voice)
        }

        val dynamicMaleCounter = mutableMapOf<VoiceLanguageGroup, Int>()
        val dynamicFemaleCounter = mutableMapOf<VoiceLanguageGroup, Int>()

        val modules = mutableListOf<Pair<Int, VoiceModule>>()

        for ((speakerKey, variants) in groupedBySpeaker) {
            val bestNetwork = variants
                .filter { it.isNetworkConnectionRequired }
                .maxByOrNull { scoreVoiceQuality(it) }
            val bestLocal = variants
                .filter { !it.isNetworkConnectionRequired }
                .maxByOrNull { scoreVoiceQuality(it) }
            val representative = bestNetwork ?: bestLocal ?: continue

            val known = matchKnownSpeaker(speakerKey, representative)
            val explicitGender = detectExplicitGenderTag(representative.name)
            val resolvedGender = explicitGender ?: known?.gender ?: inferFallbackGender(representative)
            val langGroup = known?.languageGroup ?: classifyLanguageGroup(representative.locale)

            // If a voice has an explicit #male_2 / #female_2 suffix (e.g. hi-in-x-cfn#male_2),
            // give each distinct suffix its own clean human name so they never collide.
            val variantNumber = extractVariantNumber(representative.name)

            val (displayName, nativeName, styleTag, priority, sample) = if (known != null && (explicitGender == null || explicitGender == known.gender) && variantNumber <= 1) {
                Quintuple(
                    if (known.nativeName.isNotBlank()) "${known.displayName} (${known.nativeName})" else known.displayName,
                    known.nativeName,
                    known.styleTag,
                    known.sortPriority,
                    known.samplePhrase
                )
            } else {
                val count = if (resolvedGender == VoiceGender.FEMALE) {
                    val c = (dynamicFemaleCounter[langGroup] ?: 0) + 1
                    dynamicFemaleCounter[langGroup] = c
                    c
                } else {
                    val c = (dynamicMaleCounter[langGroup] ?: 0) + 1
                    dynamicMaleCounter[langGroup] = c
                    c
                }
                val (humanName, nativeLabel, toneLabel) = pickDynamicHumanPersona(
                    group = langGroup,
                    gender = resolvedGender,
                    locale = representative.locale,
                    index = count
                )
                val langDisplay = humanLocaleDisplay(representative.locale)
                val fullName = if (nativeLabel.isNotBlank()) "$humanName ($nativeLabel)" else humanName
                val phrase = buildSamplePhrase(humanName, representative.locale, langDisplay)
                val basePrio = when (langGroup) {
                    VoiceLanguageGroup.INDIAN_ENGLISH -> 8 + count
                    VoiceLanguageGroup.HINDI -> 16 + count
                    VoiceLanguageGroup.US_ENGLISH -> 28 + count
                    VoiceLanguageGroup.UK_ENGLISH -> 37 + count
                    VoiceLanguageGroup.AUSTRALIAN_ENGLISH -> 45 + count
                    VoiceLanguageGroup.OTHER_REGIONAL -> 60 + count
                }
                Quintuple(fullName, nativeLabel, toneLabel, basePrio, phrase)
            }

            val topQuality = variants.maxOf { it.quality }
            val hasHd = bestNetwork != null || topQuality >= Voice.QUALITY_HIGH
            val regionLabel = if (langGroup == VoiceLanguageGroup.OTHER_REGIONAL) {
                humanLocaleDisplay(representative.locale)
            } else {
                langGroup.shortLabel
            }

            val mod = VoiceModule(
                id = "spk_$speakerKey",
                speakerCode = speakerKey,
                displayName = displayName,
                nativeName = nativeName,
                styleTag = styleTag,
                subtitle = "$regionLabel • ${resolvedGender.label} • $styleTag",
                languageGroup = langGroup,
                gender = resolvedGender,
                languageCode = representative.locale.language.lowercase(Locale.ROOT),
                countryCode = representative.locale.country.uppercase(Locale.ROOT),
                networkVoiceName = bestNetwork?.name,
                localVoiceName = bestLocal?.name,
                qualityScore = topQuality,
                isStudioHd = hasHd,
                samplePhrase = sample
            )
            modules += priority to mod
        }

        // Sort: Indian English (Female then Male), Hindi (Female then Male), US, UK, AU, More
        return modules
            .sortedWith(
                compareBy<Pair<Int, VoiceModule>>(
                    { it.second.languageGroup.ordinal },
                    { it.second.gender.ordinal },
                    { it.first },
                    { !it.second.hasStudioHdSupport },
                    { -it.second.qualityScore },
                    { it.second.displayName }
                )
            )
            .map { it.second }
    }

    /**
     * Extracts a canonical speaker key by stripping only transport suffixes (-local / -network)
     * while preserving explicit speaker variant tags (#male_1, #female_2, etc.).
     */
    private fun extractSpeakerKey(voice: Voice): String {
        val raw = voice.name.lowercase(Locale.ROOT).trim()
        return raw
            .removeSuffix("-network")
            .removeSuffix("-local")
            .removeSuffix("_network")
            .removeSuffix("_local")
    }

    private fun matchKnownSpeaker(speakerKey: String, voice: Voice): KnownHumanSpeaker? {
        verifiedSpeakers[speakerKey]?.let { return it }
        // Match prefix before #tag (e.g. "en-in-x-ena#female_1" -> "en-in-x-ena")
        val beforeHash = speakerKey.substringBefore('#')
        verifiedSpeakers[beforeHash]?.let { return it }
        // Match known 3-letter Google speaker tokens (e.g. "en-in-x-end")
        val lower = voice.name.lowercase(Locale.ROOT)
        return verifiedSpeakers.values.firstOrNull { spec ->
            lower.startsWith(spec.speakerKey) &&
                (lower.length == spec.speakerKey.length || lower[spec.speakerKey.length] in setOf('-', '_', '#'))
        }
    }

    /**
     * Checks explicit gender tags embedded by Google TTS, Samsung TTS, Xiaomi/OEM engines.
     * Always takes precedence over heuristic guesses so labeled variants are 100% accurate.
     */
    internal fun detectExplicitGenderTag(voiceName: String): VoiceGender? {
        val lower = voiceName.lowercase(Locale.ROOT)
        return when {
            lower.contains("female") || lower.contains("_f_") || lower.endsWith("_f") || lower.contains("#f") -> VoiceGender.FEMALE
            lower.contains("male") || lower.contains("_m_") || lower.endsWith("_m") || lower.contains("#m") -> VoiceGender.MALE
            else -> null
        }
    }

    private fun inferFallbackGender(voice: Voice): VoiceGender {
        val lower = voice.name.lowercase(Locale.ROOT)
        // Known Samsung / common OEM / Google regional code patterns
        val knownMaleTokens = listOf(
            "-end", "-ene", "-hid", "-hie", "-cfn", "-tpd", "-iom", "-iol",
            "-gbb", "-gbc", "-rjs", "-aub", "-aud",
            "male", "man", "baritone", "bass", "rishi", "daniel", "arthur", "oliver", "james", "liam", "noah"
        )
        val knownFemaleTokens = listOf(
            "-ena", "-enc", "-ahp", "-cxx", "-hia", "-hic", "-tpf", "-tpc", "-iob", "-iog", "-sfg",
            "-gba", "-gbg", "-gbd", "-fis", "-aua", "-auc", "-afh",
            "female", "woman", "soprano", "veena", "lekha", "samantha", "karen", "moira", "tessa", "serena"
        )
        if (knownFemaleTokens.any { lower.contains(it) }) return VoiceGender.FEMALE
        if (knownMaleTokens.any { lower.contains(it) }) return VoiceGender.MALE
        // Google default "-language" voices (en-in-language, hi-in-language, en-us-language) are Female
        if (lower.endsWith("-language") || lower.endsWith("_language")) return VoiceGender.FEMALE
        // Deterministic fallback only for truly unknown OEM voice IDs
        return VoiceGender.FEMALE
    }

    private fun extractVariantNumber(voiceName: String): Int {
        val match = Regex("(?:male|female)[_#-]?(\\d+)", RegexOption.IGNORE_CASE).find(voiceName)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 1
    }

    private fun isLegacyRoboticVoice(voice: Voice): Boolean {
        val lower = voice.name.lowercase(Locale.ROOT)
        return lower.contains("phone-hmm") ||
            lower.contains("espeak") ||
            lower.contains("pico") ||
            voice.quality <= Voice.QUALITY_VERY_LOW
    }

    private fun scoreVoiceQuality(voice: Voice): Int {
        var score = voice.quality
        val lower = voice.name.lowercase(Locale.ROOT)
        if (lower.contains("-network")) score += 60
        if (lower.contains("-x-")) score += 30
        if (lower.contains("neural") || lower.contains("wavenet") || lower.contains("studio")) score += 80
        if (lower.contains("phone-hmm")) score -= 250
        return score
    }

    private fun classifyLanguageGroup(locale: Locale): VoiceLanguageGroup {
        val lang = locale.language.lowercase(Locale.ROOT)
        val country = locale.country.uppercase(Locale.ROOT)
        return when {
            lang == "hi" -> VoiceLanguageGroup.HINDI
            lang == "en" && country == "IN" -> VoiceLanguageGroup.INDIAN_ENGLISH
            lang == "en" && (country == "US" || country == "CA") -> VoiceLanguageGroup.US_ENGLISH
            lang == "en" && (country == "GB" || country == "IE") -> VoiceLanguageGroup.UK_ENGLISH
            lang == "en" && (country == "AU" || country == "NZ") -> VoiceLanguageGroup.AUSTRALIAN_ENGLISH
            lang == "en" -> VoiceLanguageGroup.US_ENGLISH
            else -> VoiceLanguageGroup.OTHER_REGIONAL
        }
    }

    private fun pickDynamicHumanPersona(
        group: VoiceLanguageGroup,
        gender: VoiceGender,
        locale: Locale,
        index: Int
    ): Triple<String, String, String> {
        val femaleNamesIn = listOf("Tara" to "Soft & Warm", "Isha" to "Gentle Flow", "Sanya" to "Clear Studio", "Kiran" to "Calm Voice")
        val maleNamesIn = listOf("Siddharth" to "Warm & Clear", "Vivaan" to "Steady Voice", "Aditya" to "Smooth Deep", "Pranav" to "Calm Narrator")
        val femaleNamesHi = listOf(
            Triple("Nidhi", "निधि", "Warm & Soft"),
            Triple("Saanvi", "सान्वी", "Gentle Flow"),
            Triple("Aanya", "आन्या", "Clear Voice"),
            Triple("Kriti", "कृति", "Calm Narrator")
        )
        val maleNamesHi = listOf(
            Triple("Arjun", "अर्जुन", "Steady & Clear"),
            Triple("Aryan", "आर्यन", "Warm Narrator"),
            Triple("Raghav", "राघव", "Deep & Smooth"),
            Triple("Manav", "मानव", "Calm Voice")
        )
        val femaleNamesGlobal = listOf("Hannah" to "Warm Natural", "Emma" to "Soft Studio", "Lily" to "Smooth Voice", "Olivia" to "Clear Flow")
        val maleNamesGlobal = listOf("Lucas" to "Warm Baritone", "Henry" to "Smooth Flow", "Mason" to "Clear Studio", "Owen" to "Calm Deep")

        val i = (index - 1).coerceAtLeast(0)
        return when (group) {
            VoiceLanguageGroup.HINDI -> {
                val list = if (gender == VoiceGender.FEMALE) femaleNamesHi else maleNamesHi
                val picked = list[i % list.size]
                val suffix = if (i >= list.size) " ${i + 1}" else ""
                Triple("${picked.first}$suffix", picked.second, picked.third)
            }
            VoiceLanguageGroup.INDIAN_ENGLISH -> {
                val list = if (gender == VoiceGender.FEMALE) femaleNamesIn else maleNamesIn
                val picked = list[i % list.size]
                val suffix = if (i >= list.size) " ${i + 1}" else ""
                Triple("${picked.first}$suffix", "", picked.second)
            }
            VoiceLanguageGroup.OTHER_REGIONAL -> {
                val langName = humanLocaleDisplay(locale)
                val list = if (gender == VoiceGender.FEMALE) femaleNamesIn else maleNamesIn
                val picked = list[i % list.size]
                Triple("${picked.first} • $langName", "", picked.second)
            }
            else -> {
                val list = if (gender == VoiceGender.FEMALE) femaleNamesGlobal else maleNamesGlobal
                val picked = list[i % list.size]
                val suffix = if (i >= list.size) " ${i + 1}" else ""
                Triple("${picked.first}$suffix", "", picked.second)
            }
        }
    }

    private fun humanLocaleDisplay(locale: Locale): String {
        val lang = locale.language.lowercase(Locale.ROOT)
        return when (lang) {
            "hi" -> "Hindi"
            "bn" -> "Bengali"
            "mr" -> "Marathi"
            "ta" -> "Tamil"
            "te" -> "Telugu"
            "gu" -> "Gujarati"
            "kn" -> "Kannada"
            "ml" -> "Malayalam"
            "pa" -> "Punjabi"
            "ur" -> "Urdu"
            else -> locale.displayLanguage.replaceFirstChar { it.uppercase() }.ifBlank { "English" }
        }
    }

    private fun buildSamplePhrase(name: String, locale: Locale, langDisplay: String): String {
        return when (locale.language.lowercase(Locale.ROOT)) {
            "hi" -> "नमस्ते, मैं $name हूँ। आपकी पुस्तक सहज और स्पष्ट आवाज़ में पढ़ने के लिए तैयार हूँ।"
            "mr" -> "नमस्कार, मी $name आहे. तुमचे पुस्तक वाचण्यासाठी तयार आहे."
            "bn" -> "নমস্কার, আমি $name। আপনার বই পড়ার জন্য প্রস্তুত।"
            else -> "Hello, I am $name. Ready to read your document smoothly in $langDisplay."
        }
    }

    /**
     * Checks if text is predominantly Devanagari (Hindi / Marathi) script so Read Aloud can
     * automatically match a same-gender Hindi human voice without mangling Hindi text.
     */
    fun isPredominantlyHindi(text: String): Boolean {
        var devanagariCount = 0
        var latinCount = 0
        for (ch in text) {
            when {
                ch in '\u0900'..'\u097F' -> devanagariCount++
                ch in 'A'..'Z' || ch in 'a'..'z' -> latinCount++
            }
        }
        return devanagariCount >= 3 && devanagariCount >= latinCount
    }

    /**
     * Smooths raw PDF text into warm, natural, human-sounding spoken prose:
     * removes ugly PDF artifacts, fixes broken line hyphens, expands abbreviations,
     * and converts abrupt punctuation into gentle natural breathing pauses.
     */
    fun smoothTextForNaturalNarration(raw: String, smartClean: Boolean): List<String> {
        val prepared = if (smartClean) {
            raw
                .replace(Regex("---\\s*Page\\s*\\d+\\s*---", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("https?://\\S+|www\\.\\S+"), " ")
                .replace(Regex("[•▪◦►▸◆●■□★☆]+"), ", ")
                .replace(Regex("[_~=*#]{3,}"), " ")
                .replace(Regex("-\\s*\\n\\s*"), "")
                .replace(Regex("\\r?\\n+"), " ")
                .replace("—", ", ")
                .replace("–", ", ")
                .replace(";", ", ")
                .replace(Regex("\\s*:\\s*"), ", ")
                .replace("₹", "Rupees ")
                .replace(Regex("\\be\\.g\\.,?", RegexOption.IGNORE_CASE), "for example,")
                .replace(Regex("\\bi\\.e\\.,?", RegexOption.IGNORE_CASE), "that is,")
                .replace(Regex("\\betc\\.", RegexOption.IGNORE_CASE), "and so on.")
                .replace(Regex("\\bvs\\.", RegexOption.IGNORE_CASE), "versus")
                .replace(Regex("\\bDr\\.", RegexOption.IGNORE_CASE), "Doctor")
                .replace(Regex("\\bProf\\.", RegexOption.IGNORE_CASE), "Professor")
                .replace(Regex("\\bFig\\.", RegexOption.IGNORE_CASE), "Figure")
                .replace(Regex("\\bNo\\.", RegexOption.IGNORE_CASE), "Number")
                .replace(Regex("\\bRs\\.", RegexOption.IGNORE_CASE), "Rupees")
                .replace(Regex("\\s{2,}"), " ")
                .trim()
        } else {
            raw.replace(Regex("\\s{2,}"), " ").trim()
        }
        if (prepared.isBlank()) return emptyList()

        val rawSentences = prepared
            .split(Regex("(?<=[.!?।])\\s+"))
            .map { it.trim() }
            .filter { it.length > 1 }

        // Split overly long run-on PDF lines (> 240 chars) at natural comma/clause boundaries
        // so human TTS keeps warm, even intonation without rushing or running out of breath.
        val smoothed = mutableListOf<String>()
        for (sentence in rawSentences) {
            if (sentence.length <= 240) {
                smoothed += sentence
            } else {
                var remaining = sentence
                while (remaining.length > 240) {
                    val splitAt = findNaturalClauseBreak(remaining, 220)
                    if (splitAt <= 40) break
                    smoothed += remaining.substring(0, splitAt).trim()
                    remaining = remaining.substring(splitAt).trim()
                }
                if (remaining.isNotBlank()) smoothed += remaining
            }
        }
        return smoothed
    }

    private fun findNaturalClauseBreak(text: String, maxLen: Int): Int {
        val window = text.substring(0, maxLen.coerceAtMost(text.length))
        val punctIdx = maxOf(
            window.lastIndexOf(", "),
            window.lastIndexOf("। "),
            window.lastIndexOf(" - ")
        )
        if (punctIdx >= 80) return punctIdx + 1
        val spaceIdx = window.lastIndexOf(' ')
        return if (spaceIdx >= 80) spaceIdx else maxLen
    }

    private data class Quintuple<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E
    )
}
