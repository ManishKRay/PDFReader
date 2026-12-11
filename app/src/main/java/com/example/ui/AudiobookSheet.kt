package com.example.ui

import android.content.Intent
import android.graphics.Bitmap
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Face3
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudiobookState
import com.example.audio.VoiceGender
import com.example.audio.VoiceLanguageGroup
import com.example.audio.VoiceModule
import com.example.data.UserSettings
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class AudiobookSubView {
    PLAYER,
    SELECT_VOICE,
    OPTIONS,
    TRANSCRIPT
}

internal val READ_ALOUD_SPEED_PRESETS = listOf(0.5f, 0.75f, 0.9f, 1.0f, 1.15f, 1.25f, 1.5f, 1.75f, 2.0f)

internal fun formatSpeedLabel(rate: Float): String {
    val nearest = READ_ALOUD_SPEED_PRESETS.minByOrNull { abs(it - rate) } ?: rate
    val r = if (abs(nearest - rate) < 0.03f) nearest else rate
    return when {
        abs(r - r.roundToInt()) < 0.01f -> "${r.roundToInt()}.0x"
        abs(r * 10f - (r * 10f).roundToInt()) < 0.05f -> String.format("%.1fx", r)
        else -> String.format("%.2fx", r)
    }
}

private fun formatDurationMmSs(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val m = safe / 60
    val s = safe % 60
    return String.format("%02d:%02d", m, s)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudiobookBottomSheet(
    audioState: AudiobookState,
    settings: UserSettings,
    documentTitleFallback: String = "",
    coverBitmap: Bitmap? = null,
    onDismiss: () -> Unit,
    onStartPageRead: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevSentence: () -> Unit,
    onNextSentence: () -> Unit,
    onJumpToSentence: (Int) -> Unit,
    onStop: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onResetNaturalTone: () -> Unit = {},
    onToggleStudioHdVoices: (Boolean) -> Unit = {},
    onToggleAutoMatchLanguage: (Boolean) -> Unit = {},
    onSelectVoiceModule: (String) -> Unit,
    onPreviewVoiceModule: (String) -> Unit = {},
    onPreviewVoice: () -> Unit,
    onRefreshVoices: () -> Unit = {},
    onSelectVoice: (String) -> Unit,
    onSleepTimerSelect: (Int) -> Unit,
    onToggleAutoPageTurn: (Boolean) -> Unit,
    onToggleSmartClean: (Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var subView by remember { mutableStateOf(AudiobookSubView.PLAYER) }

    val sheetBg = MaterialTheme.colorScheme.surface
    val sheetSurface = MaterialTheme.colorScheme.surfaceContainerHigh
    val sheetInk = MaterialTheme.colorScheme.onSurface
    val sheetSubtle = MaterialTheme.colorScheme.onSurfaceVariant
    val accentBlue = MaterialTheme.colorScheme.primary

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        contentColor = sheetInk,
        tonalElevation = 0.dp
    ) {
        when (subView) {
            AudiobookSubView.PLAYER -> MinimalistPlayerView(
                audioState = audioState,
                documentTitle = audioState.documentTitle.ifBlank { documentTitleFallback.ifBlank { "Read Aloud" } },
                coverBitmap = coverBitmap,
                accentBlue = accentBlue,
                sheetSurface = sheetSurface,
                sheetInk = sheetInk,
                sheetSubtle = sheetSubtle,
                onCollapse = onDismiss,
                onPrimaryPlayPause = {
                    if (audioState.sentences.isEmpty()) {
                        onStartPageRead()
                    } else {
                        onTogglePlayPause()
                    }
                },
                onPrevSentence = onPrevSentence,
                onNextSentence = onNextSentence,
                onJumpToSentence = onJumpToSentence,
                onSpeedChange = onSpeedChange,
                onOpenVoicePicker = { subView = AudiobookSubView.SELECT_VOICE },
                onOpenOptions = { subView = AudiobookSubView.OPTIONS },
                onOpenTranscript = { subView = AudiobookSubView.TRANSCRIPT }
            )

            AudiobookSubView.SELECT_VOICE -> HumanVoicePickerView(
                audioState = audioState,
                accentBlue = accentBlue,
                sheetSurface = sheetSurface,
                sheetInk = sheetInk,
                sheetSubtle = sheetSubtle,
                onBack = { subView = AudiobookSubView.PLAYER },
                onSelectVoiceModule = { modId ->
                    onSelectVoiceModule(modId)
                    if (!audioState.isPlaying) onPreviewVoiceModule(modId)
                },
                onPreviewVoiceModule = onPreviewVoiceModule,
                onPreviewCurrentVoice = onPreviewVoice,
                onToggleStudioHdVoices = onToggleStudioHdVoices,
                onRefreshVoices = onRefreshVoices
            )

            AudiobookSubView.OPTIONS -> MinimalistAudioOptionsView(
                audioState = audioState,
                settings = settings,
                accentBlue = accentBlue,
                sheetInk = sheetInk,
                sheetSubtle = sheetSubtle,
                onBack = { subView = AudiobookSubView.PLAYER },
                onPitchChange = onPitchChange,
                onResetNaturalTone = onResetNaturalTone,
                onToggleStudioHdVoices = onToggleStudioHdVoices,
                onToggleAutoMatchLanguage = onToggleAutoMatchLanguage,
                onSleepTimerSelect = onSleepTimerSelect,
                onToggleSmartClean = onToggleSmartClean,
                onToggleAutoPageTurn = onToggleAutoPageTurn,
                onStop = {
                    onStop()
                    onDismiss()
                }
            )

            AudiobookSubView.TRANSCRIPT -> MinimalistTranscriptView(
                audioState = audioState,
                accentBlue = accentBlue,
                sheetInk = sheetInk,
                sheetSubtle = sheetSubtle,
                onBack = { subView = AudiobookSubView.PLAYER },
                onStartPageRead = onStartPageRead,
                onJumpToSentence = onJumpToSentence
            )
        }
    }
}

@Composable
private fun MinimalistPlayerView(
    audioState: AudiobookState,
    documentTitle: String,
    coverBitmap: Bitmap?,
    accentBlue: Color,
    sheetSurface: Color,
    sheetInk: Color,
    sheetSubtle: Color,
    onCollapse: () -> Unit,
    onPrimaryPlayPause: () -> Unit,
    onPrevSentence: () -> Unit,
    onNextSentence: () -> Unit,
    onJumpToSentence: (Int) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onOpenVoicePicker: () -> Unit,
    onOpenOptions: () -> Unit,
    onOpenTranscript: () -> Unit
) {
    var showSpeedMenu by remember { mutableStateOf(false) }

    val totalCount = audioState.sentences.size.coerceAtLeast(1)
    val currentIdx = audioState.currentSentenceIndex.coerceIn(0, totalCount - 1)
    val progressFraction = if (audioState.sentences.isEmpty()) 0f else {
        (currentIdx.toFloat() / (totalCount - 1).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    }

    val wordsPerSec = (2.6f * audioState.speechRate).coerceAtLeast(1.0f)
    val totalWords = remember(audioState.sentences) {
        audioState.sentences.sumOf { it.split(Regex("\\s+")).count { w -> w.isNotBlank() } }
    }
    val elapsedWords = remember(audioState.sentences, currentIdx) {
        audioState.sentences.take(currentIdx).sumOf { it.split(Regex("\\s+")).count { w -> w.isNotBlank() } }
    }
    val totalSec = (totalWords / wordsPerSec).roundToInt()
    val elapsedSec = (elapsedWords / wordsPerSec).roundToInt().coerceAtMost(totalSec)

    val activeVoice = audioState.selectedVoiceModule

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 26.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                onClick = onCollapse,
                shape = CircleShape,
                color = sheetSurface,
                modifier = Modifier.size(40.dp).testTag("audiobook_collapse_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.KeyboardArrowDown,
                        contentDescription = "Minimize player",
                        tint = sheetInk,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = sheetSurface,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .width(196.dp)
                .aspectRatio(0.72f)
        ) {
            if (coverBitmap != null) {
                Image(
                    bitmap = coverBitmap.asImageBitmap(),
                    contentDescription = documentTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        Icons.Default.PictureAsPdf,
                        contentDescription = null,
                        tint = sheetSubtle,
                        modifier = Modifier.size(56.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = documentTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = sheetInk,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )

        if (activeVoice != null) {
            Spacer(Modifier.height(10.dp))
            Surface(
                onClick = onOpenVoicePicker,
                shape = CircleShape,
                color = sheetSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.testTag("audiobook_active_narrator_chip")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = if (activeVoice.gender == VoiceGender.FEMALE) Icons.Default.Face3 else Icons.Default.Face,
                        contentDescription = null,
                        tint = accentBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = buildString {
                            append(activeVoice.displayName)
                            append(" • ")
                            append(activeVoice.languageGroup.shortLabel)
                            append(" • ")
                            append(activeVoice.gender.label)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = sheetInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (audioState.sleepTimerRemainingSec > 0) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Sleep timer • ${formatDurationMmSs(audioState.sleepTimerRemainingSec)}",
                style = MaterialTheme.typography.labelSmall,
                color = accentBlue
            )
        }

        Spacer(Modifier.height(18.dp))

        Slider(
            value = progressFraction,
            onValueChange = { frac ->
                if (audioState.sentences.isNotEmpty()) {
                    val target = (frac * (audioState.sentences.lastIndex)).roundToInt()
                    onJumpToSentence(target)
                }
            },
            enabled = audioState.sentences.isNotEmpty(),
            colors = SliderDefaults.colors(
                thumbColor = accentBlue,
                activeTrackColor = accentBlue,
                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
        ) {
            Text(
                text = if (audioState.sentences.isEmpty()) "00:00" else formatDurationMmSs(elapsedSec),
                style = MaterialTheme.typography.labelMedium,
                color = sheetSubtle
            )
            Text(
                text = if (audioState.sentences.isEmpty()) "00:00" else formatDurationMmSs(totalSec),
                style = MaterialTheme.typography.labelMedium,
                color = sheetSubtle
            )
        }

        Spacer(Modifier.height(18.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(
                onClick = onPrevSentence,
                enabled = audioState.sentences.isNotEmpty(),
                modifier = Modifier.size(54.dp).testTag("audiobook_prev_button")
            ) {
                Icon(
                    Icons.Default.Replay10,
                    contentDescription = "Previous sentence",
                    tint = if (audioState.sentences.isNotEmpty()) sheetInk else sheetSubtle.copy(alpha = 0.4f),
                    modifier = Modifier.size(34.dp)
                )
            }

            IconButton(
                onClick = onPrimaryPlayPause,
                modifier = Modifier.size(64.dp).testTag("audiobook_play_pause_button")
            ) {
                Icon(
                    if (audioState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (audioState.isPlaying) "Pause" else "Play",
                    tint = sheetInk,
                    modifier = Modifier.size(46.dp)
                )
            }

            IconButton(
                onClick = onNextSentence,
                enabled = audioState.sentences.isNotEmpty(),
                modifier = Modifier.size(54.dp).testTag("audiobook_next_button")
            ) {
                Icon(
                    Icons.Default.Forward10,
                    contentDescription = "Next sentence",
                    tint = if (audioState.sentences.isNotEmpty()) sheetInk else sheetSubtle.copy(alpha = 0.4f),
                    modifier = Modifier.size(34.dp)
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(
                onClick = onOpenVoicePicker,
                modifier = Modifier.size(48.dp).testTag("audiobook_select_voice_button")
            ) {
                Icon(
                    Icons.Default.RecordVoiceOver,
                    contentDescription = "Select human voice",
                    tint = sheetInk,
                    modifier = Modifier.size(24.dp)
                )
            }

            Box {
                TextButton(
                    onClick = { showSpeedMenu = true },
                    modifier = Modifier.testTag("audiobook_speed_menu_button")
                ) {
                    Text(
                        text = formatSpeedLabel(audioState.speechRate),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = sheetInk
                    )
                }
                DropdownMenu(
                    expanded = showSpeedMenu,
                    onDismissRequest = { showSpeedMenu = false },
                    containerColor = sheetSurface
                ) {
                    READ_ALOUD_SPEED_PRESETS.forEach { preset ->
                        val selected = abs(audioState.speechRate - preset) < 0.04f
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = formatSpeedLabel(preset),
                                    color = sheetInk,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    fontSize = 15.sp
                                )
                            },
                            trailingIcon = {
                                if (selected) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = "Selected speed",
                                        tint = accentBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            onClick = {
                                showSpeedMenu = false
                                onSpeedChange(preset)
                            }
                        )
                    }
                }
            }

            IconButton(
                onClick = onOpenOptions,
                modifier = Modifier.size(48.dp).testTag("audiobook_options_button")
            ) {
                Icon(
                    Icons.Default.Tune,
                    contentDescription = "Audio settings & timer",
                    tint = sheetInk,
                    modifier = Modifier.size(23.dp)
                )
            }

            IconButton(
                onClick = onOpenTranscript,
                modifier = Modifier.size(48.dp).testTag("audiobook_transcript_button")
            ) {
                Icon(
                    Icons.Default.ChatBubbleOutline,
                    contentDescription = "Reading lines transcript",
                    tint = sheetInk,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun HumanVoicePickerView(
    audioState: AudiobookState,
    accentBlue: Color,
    sheetSurface: Color,
    sheetInk: Color,
    sheetSubtle: Color,
    onBack: () -> Unit,
    onSelectVoiceModule: (String) -> Unit,
    onPreviewVoiceModule: (String) -> Unit,
    onPreviewCurrentVoice: () -> Unit,
    onToggleStudioHdVoices: (Boolean) -> Unit,
    onRefreshVoices: () -> Unit
) {
    val context = LocalContext.current
    var selectedLanguageFilter by remember { mutableStateOf<VoiceLanguageGroup?>(null) }
    var selectedGenderFilter by remember { mutableStateOf<VoiceGender?>(null) }

    val availableGroups = remember(audioState.voiceModules) {
        VoiceLanguageGroup.entries.filter { group ->
            audioState.voiceModules.any { it.languageGroup == group }
        }
    }

    val filteredModules = remember(audioState.voiceModules, selectedLanguageFilter, selectedGenderFilter) {
        audioState.voiceModules.filter { mod ->
            val langOk = selectedLanguageFilter == null || mod.languageGroup == selectedLanguageFilter
            val genderOk = selectedGenderFilter == null || mod.gender == selectedGenderFilter
            langOk && genderOk
        }
    }

    val femaleCount = remember(audioState.voiceModules, selectedLanguageFilter) {
        audioState.voiceModules.count {
            (selectedLanguageFilter == null || it.languageGroup == selectedLanguageFilter) && it.gender == VoiceGender.FEMALE
        }
    }
    val maleCount = remember(audioState.voiceModules, selectedLanguageFilter) {
        audioState.voiceModules.count {
            (selectedLanguageFilter == null || it.languageGroup == selectedLanguageFilter) && it.gender == VoiceGender.MALE
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 16.dp)
    ) {
        // Header: < Human Voices + Refresh + Preview
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Back", tint = sheetInk)
            }
            Spacer(Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Human voices",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = sheetInk
                )
                Text(
                    text = "${audioState.voiceModules.size} verified voices • natural 1.0x human tone",
                    style = MaterialTheme.typography.labelSmall,
                    color = sheetSubtle
                )
            }
            IconButton(
                onClick = onRefreshVoices,
                modifier = Modifier.size(42.dp).testTag("audiobook_refresh_voices_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh voices", tint = sheetSubtle)
            }
            IconButton(
                onClick = onPreviewCurrentVoice,
                modifier = Modifier.size(42.dp).testTag("audiobook_test_voice_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Preview selected voice",
                    tint = accentBlue
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Language accent filter chips (All | Indian EN | हिन्दी | US EN | UK EN | AU EN)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item(key = "lang_all") {
                FilterChip(
                    selected = selectedLanguageFilter == null,
                    onClick = { selectedLanguageFilter = null },
                    label = { Text("All (${audioState.voiceModules.size})") },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accentBlue.copy(alpha = 0.18f),
                        selectedLabelColor = accentBlue
                    ),
                    modifier = Modifier.testTag("voice_filter_lang_all")
                )
            }
            items(availableGroups, key = { it.name }) { group ->
                val count = audioState.voiceModules.count { it.languageGroup == group }
                FilterChip(
                    selected = selectedLanguageFilter == group,
                    onClick = { selectedLanguageFilter = if (selectedLanguageFilter == group) null else group },
                    label = { Text("${group.shortLabel} ($count)") },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accentBlue.copy(alpha = 0.18f),
                        selectedLabelColor = accentBlue
                    ),
                    modifier = Modifier.testTag("voice_filter_lang_${group.name.lowercase()}")
                )
            }
        }

        // Gender filter chips (All | Female | Male) + Studio HD toggle
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 10.dp)
        ) {
            FilterChip(
                selected = selectedGenderFilter == null,
                onClick = { selectedGenderFilter = null },
                label = { Text("All") },
                shape = CircleShape,
                modifier = Modifier.testTag("voice_filter_gender_all")
            )
            FilterChip(
                selected = selectedGenderFilter == VoiceGender.FEMALE,
                onClick = {
                    selectedGenderFilter = if (selectedGenderFilter == VoiceGender.FEMALE) null else VoiceGender.FEMALE
                },
                leadingIcon = {
                    Icon(Icons.Default.Face3, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = { Text("Female ($femaleCount)") },
                shape = CircleShape,
                modifier = Modifier.testTag("voice_filter_gender_female")
            )
            FilterChip(
                selected = selectedGenderFilter == VoiceGender.MALE,
                onClick = {
                    selectedGenderFilter = if (selectedGenderFilter == VoiceGender.MALE) null else VoiceGender.MALE
                },
                leadingIcon = {
                    Icon(Icons.Default.Face, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = { Text("Male ($maleCount)") },
                shape = CircleShape,
                modifier = Modifier.testTag("voice_filter_gender_male")
            )
        }

        // Compact Studio HD Human Voice switch card
        Surface(
            shape = FolioDialogShape,
            color = sheetSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(
                    Icons.Default.GraphicEq,
                    contentDescription = null,
                    tint = accentBlue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Studio HD Human Voices",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = sheetInk
                    )
                    Text(
                        text = "Uses high-definition neural speech online with automatic offline fallback",
                        style = MaterialTheme.typography.labelSmall,
                        color = sheetSubtle
                    )
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = audioState.preferStudioHdVoices,
                    onCheckedChange = onToggleStudioHdVoices,
                    modifier = Modifier.testTag("voice_studio_hd_switch")
                )
            }
        }

        // Verified Human Voice List
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(380.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (filteredModules.isEmpty()) {
                item(key = "empty_voices") {
                    Surface(
                        shape = FolioDialogShape,
                        color = sheetSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Text(
                                text = "No voices in this filter yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = sheetInk
                            )
                            Text(
                                text = "Tap 'Download More Voices' below to install additional Hindi & Indian English voice packs on your phone.",
                                style = MaterialTheme.typography.bodySmall,
                                color = sheetSubtle,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(filteredModules, key = { it.id }) { mod ->
                    HumanVoiceRowCard(
                        module = mod,
                        selected = audioState.selectedVoiceModuleId == mod.id,
                        isPreviewing = audioState.previewingVoiceModuleId == mod.id,
                        preferStudioHd = audioState.preferStudioHdVoices,
                        accentBlue = accentBlue,
                        sheetSurface = sheetSurface,
                        sheetInk = sheetInk,
                        sheetSubtle = sheetSubtle,
                        onSelect = { onSelectVoiceModule(mod.id) },
                        onPreview = { onPreviewVoiceModule(mod.id) }
                    )
                }
            }

            // Install more official Google Speech voices directly from Android TTS settings
            item(key = "install_more_voices") {
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val installIntent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(installIntent)
                        }.onFailure {
                            runCatching {
                                val settingsIntent = Intent("com.android.settings.TTS_SETTINGS").apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(settingsIntent)
                            }
                        }
                    },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("download_more_voices_button")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Download More Hindi & English Voices")
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun HumanVoiceRowCard(
    module: VoiceModule,
    selected: Boolean,
    isPreviewing: Boolean,
    preferStudioHd: Boolean,
    accentBlue: Color,
    sheetSurface: Color,
    sheetInk: Color,
    sheetSubtle: Color,
    onSelect: () -> Unit,
    onPreview: () -> Unit
) {
    val avatarTint = if (module.gender == VoiceGender.FEMALE) Color(0xFFEC4899) else Color(0xFF38BDF8)
    val qualityLabel = when {
        preferStudioHd && module.hasStudioHdSupport && module.hasOfflineSupport -> "HD + Offline"
        module.hasStudioHdSupport && !module.hasOfflineSupport -> "Studio HD"
        module.isStudioHd -> "Neural Offline"
        else -> "Offline"
    }

    Surface(
        onClick = onSelect,
        shape = FolioDialogShape,
        color = if (selected) accentBlue.copy(alpha = 0.14f) else sheetSurface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accentBlue else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("voice_module_${module.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(avatarTint.copy(alpha = 0.16f))
            ) {
                Icon(
                    imageVector = if (module.gender == VoiceGender.FEMALE) Icons.Default.Face3 else Icons.Default.Face,
                    contentDescription = module.gender.label,
                    tint = avatarTint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = module.displayName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) accentBlue else sheetInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = avatarTint.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = module.gender.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = avatarTint,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "${module.languageGroup.shortLabel} • ${module.styleTag} • $qualityLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = sheetSubtle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onPreview,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("preview_voice_${module.id}")
            ) {
                Icon(
                    imageVector = if (isPreviewing) Icons.Default.GraphicEq else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Sample ${module.displayName}",
                    tint = if (isPreviewing || selected) accentBlue else sheetSubtle,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (selected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = "Selected voice",
                    tint = accentBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun MinimalistAudioOptionsView(
    audioState: AudiobookState,
    settings: UserSettings,
    accentBlue: Color,
    sheetInk: Color,
    sheetSubtle: Color,
    onBack: () -> Unit,
    onPitchChange: (Float) -> Unit,
    onResetNaturalTone: () -> Unit,
    onToggleStudioHdVoices: (Boolean) -> Unit,
    onToggleAutoMatchLanguage: (Boolean) -> Unit,
    onSleepTimerSelect: (Int) -> Unit,
    onToggleSmartClean: (Boolean) -> Unit,
    onToggleAutoPageTurn: (Boolean) -> Unit,
    onStop: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Back", tint = sheetInk)
            }
            Spacer(Modifier.width(4.dp))
            Text("Playback settings", style = MaterialTheme.typography.titleLarge, color = sheetInk)
        }

        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Voice Tone: ${String.format("%.2fx", audioState.speechPitch)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = sheetInk,
                    modifier = Modifier.weight(1f)
                )
                if (abs(audioState.speechPitch - 1.0f) > 0.01f) {
                    TextButton(onClick = onResetNaturalTone) {
                        Text("Reset Natural (1.00x)")
                    }
                }
            }
            Slider(
                value = audioState.speechPitch,
                onValueChange = onPitchChange,
                valueRange = 0.85f..1.15f,
                colors = SliderDefaults.colors(thumbColor = accentBlue, activeTrackColor = accentBlue)
            )
            Text(
                text = "Keep at 1.00x for the most authentic, soothing human voice",
                style = MaterialTheme.typography.labelSmall,
                color = sheetSubtle
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Sleep Timer", style = MaterialTheme.typography.labelLarge, color = sheetInk)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(0, 5, 15, 30, 45, 60)) { mins ->
                    FilterChip(
                        selected = (mins == 0 && audioState.sleepTimerRemainingSec == 0),
                        onClick = { onSleepTimerSelect(mins) },
                        label = { Text(if (mins == 0) "Off" else "${mins}m") }
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Studio HD Human Voices", style = MaterialTheme.typography.bodyMedium, color = sheetInk)
                Text(
                    "Stream neural HD voices online with seamless offline fallback",
                    style = MaterialTheme.typography.labelSmall,
                    color = sheetSubtle
                )
            }
            Switch(checked = audioState.preferStudioHdVoices, onCheckedChange = onToggleStudioHdVoices)
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Auto-Match Hindi / English", style = MaterialTheme.typography.bodyMedium, color = sheetInk)
                Text(
                    "Automatically uses a same-gender Hindi or Indian English voice to match page text",
                    style = MaterialTheme.typography.labelSmall,
                    color = sheetSubtle
                )
            }
            Switch(checked = audioState.autoMatchHindiEnglish, onCheckedChange = onToggleAutoMatchLanguage)
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Smart PDF Text Cleaning", style = MaterialTheme.typography.bodyMedium, color = sheetInk, modifier = Modifier.weight(1f))
            Switch(checked = settings.smartAudioTextCleaning, onCheckedChange = onToggleSmartClean)
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Auto-Page-Turn on Finish", style = MaterialTheme.typography.bodyMedium, color = sheetInk, modifier = Modifier.weight(1f))
            Switch(checked = settings.autoPageTurnOnAudio, onCheckedChange = onToggleAutoPageTurn)
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        OutlinedButton(
            onClick = onStop,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Stop Reading", color = sheetSubtle)
        }
    }
}

@Composable
private fun MinimalistTranscriptView(
    audioState: AudiobookState,
    accentBlue: Color,
    sheetInk: Color,
    sheetSubtle: Color,
    onBack: () -> Unit,
    onStartPageRead: () -> Unit,
    onJumpToSentence: (Int) -> Unit
) {
    val listState = rememberLazyListState()
    LaunchedEffect(audioState.currentSentenceIndex, audioState.sentences.size) {
        if (audioState.sentences.isNotEmpty() && audioState.currentSentenceIndex in audioState.sentences.indices) {
            listState.animateScrollToItem(audioState.currentSentenceIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 18.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Back", tint = sheetInk)
            }
            Spacer(Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Reading now", style = MaterialTheme.typography.titleLarge, color = sheetInk)
                if (audioState.sentences.isNotEmpty()) {
                    Text(
                        "Line ${audioState.currentSentenceIndex + 1} of ${audioState.sentences.size} • tap any line to jump",
                        style = MaterialTheme.typography.labelSmall,
                        color = sheetSubtle
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (audioState.sentences.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                OutlinedButton(
                    onClick = onStartPageRead,
                    shape = CircleShape,
                    modifier = Modifier.testTag("audiobook_read_page_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Start Reading This Page", color = sheetInk)
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(440.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(audioState.sentences) { idx, line ->
                    val active = idx == audioState.currentSentenceIndex
                    Surface(
                        color = if (active) Color(0x33FDE047) else Color.Transparent,
                        border = if (active) BorderStroke(1.dp, Color(0xCCFACC15)) else null,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onJumpToSentence(idx) }
                    ) {
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (active) Color(0xFFFEF08A) else sheetSubtle,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}
