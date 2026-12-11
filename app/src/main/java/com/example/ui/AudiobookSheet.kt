package com.example.ui

import android.graphics.Bitmap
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudiobookState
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

internal val READ_ALOUD_SPEED_PRESETS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

internal fun formatSpeedLabel(rate: Float): String {
    val nearest = READ_ALOUD_SPEED_PRESETS.minByOrNull { abs(it - rate) } ?: rate
    val r = if (abs(nearest - rate) < 0.04f) nearest else rate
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
    onOpenAiAssistant: () -> Unit = {},
    onDismiss: () -> Unit,
    onStartPageRead: () -> Unit,
    onStartVocabRevision: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevSentence: () -> Unit,
    onNextSentence: () -> Unit,
    onJumpToSentence: (Int) -> Unit,
    onStop: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onSelectVoiceModule: (String) -> Unit,
    onPreviewVoice: () -> Unit,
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
                onOpenAi = {
                    onDismiss()
                    onOpenAiAssistant()
                },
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

            AudiobookSubView.SELECT_VOICE -> MinimalistSelectVoiceView(
                audioState = audioState,
                accentBlue = accentBlue,
                sheetInk = sheetInk,
                sheetSubtle = sheetSubtle,
                onBack = { subView = AudiobookSubView.PLAYER },
                onSelectVoiceModule = { modId ->
                    onSelectVoiceModule(modId)
                    if (!audioState.isPlaying) onPreviewVoice()
                },
                onSelectDeviceVoice = { voiceName ->
                    onSelectVoice(voiceName)
                    if (!audioState.isPlaying) onPreviewVoice()
                },
                onPreviewVoice = onPreviewVoice
            )

            AudiobookSubView.OPTIONS -> MinimalistAudioOptionsView(
                audioState = audioState,
                settings = settings,
                accentBlue = accentBlue,
                sheetInk = sheetInk,
                sheetSubtle = sheetSubtle,
                onBack = { subView = AudiobookSubView.PLAYER },
                onPitchChange = onPitchChange,
                onSleepTimerSelect = onSleepTimerSelect,
                onToggleSmartClean = onToggleSmartClean,
                onToggleAutoPageTurn = onToggleAutoPageTurn,
                onStartVocabRevision = {
                    onStartVocabRevision()
                    subView = AudiobookSubView.PLAYER
                },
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
    onOpenAi: () -> Unit,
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

    // Estimate natural audiobook elapsed/total duration based on word counts & current speech speed
    val wordsPerSec = (2.6f * audioState.speechRate).coerceAtLeast(1.0f)
    val totalWords = remember(audioState.sentences) {
        audioState.sentences.sumOf { it.split(Regex("\\s+")).count { w -> w.isNotBlank() } }
    }
    val elapsedWords = remember(audioState.sentences, currentIdx) {
        audioState.sentences.take(currentIdx).sumOf { it.split(Regex("\\s+")).count { w -> w.isNotBlank() } }
    }
    val totalSec = (totalWords / wordsPerSec).roundToInt()
    val elapsedSec = (elapsedWords / wordsPerSec).roundToInt().coerceAtMost(totalSec)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 26.dp)
    ) {
        // Top Header: Circular Down Chevron + Ask AI Assistant pill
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
            Spacer(Modifier.weight(1f))
            Surface(
                onClick = onOpenAi,
                shape = RoundedCornerShape(24.dp),
                color = sheetSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.testTag("audiobook_ask_ai_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFE11D48),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        "Ask AI Assistant",
                        style = MaterialTheme.typography.labelLarge,
                        color = sheetInk
                    )
                }
            }
        }

        Spacer(Modifier.height(26.dp))

        // Minimalist Centered PDF Cover Card (matches screenshot!)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = sheetSurface,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .width(210.dp)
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

        Spacer(Modifier.height(26.dp))

        // Centered Bold Document Title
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

        if (audioState.sleepTimerRemainingSec > 0) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Sleep timer • ${formatDurationMmSs(audioState.sleepTimerRemainingSec)}",
                style = MaterialTheme.typography.labelSmall,
                color = accentBlue
            )
        }

        Spacer(Modifier.height(22.dp))

        // Minimalist Blue Progress Scrubber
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

        Spacer(Modifier.height(22.dp))

        // Primary Minimalist Transport Controls: Back | Play/Pause | Forward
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

        Spacer(Modifier.height(26.dp))

        // Bottom 4-Icon Minimalist Row: Voice Picker | Speed Menu (1.75x) | Options | Transcript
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
                    contentDescription = "Select voice",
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
                        val selected = abs(audioState.speechRate - preset) < 0.06f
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
private fun MinimalistSelectVoiceView(
    audioState: AudiobookState,
    accentBlue: Color,
    sheetInk: Color,
    sheetSubtle: Color,
    onBack: () -> Unit,
    onSelectVoiceModule: (String) -> Unit,
    onSelectDeviceVoice: (String) -> Unit,
    onPreviewVoice: () -> Unit
) {
    var expandedGroup by remember { mutableStateOf("English (India)") }

    val groupedModules: List<Pair<String, List<VoiceModule>>> = remember(audioState.voiceModules) {
        listOf(
            "English (India)" to audioState.voiceModules.filter { it.languageGroup == VoiceLanguageGroup.INDIAN_ENGLISH },
            "Hindi (India) • हिन्दी" to audioState.voiceModules.filter { it.languageGroup == VoiceLanguageGroup.HINDI },
            "English (US & UK)" to audioState.voiceModules.filter { it.languageGroup == VoiceLanguageGroup.GLOBAL_ENGLISH }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 18.dp)
    ) {
        // Header: < Select voice  + speaker preview icon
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
            Text(
                text = "Select voice",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = sheetInk,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onPreviewVoice,
                modifier = Modifier.size(44.dp).testTag("audiobook_test_voice_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Preview selected voice",
                    tint = accentBlue
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            groupedModules.forEach { (groupTitle, modules) ->
                val isExpanded = expandedGroup == groupTitle
                item(key = "hdr_$groupTitle") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedGroup = if (isExpanded) "" else groupTitle }
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = groupTitle,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = sheetInk,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            if (isExpanded) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = sheetSubtle,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (isExpanded) {
                    items(modules, key = { it.id }) { mod ->
                        val selected = audioState.selectedVoiceModuleId == mod.id
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectVoiceModule(mod.id) }
                                .padding(start = 28.dp, end = 20.dp, top = 12.dp, bottom = 12.dp)
                                .testTag("voice_module_${mod.id}")
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mod.displayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (selected) accentBlue else sheetInk,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                                Text(
                                    text = mod.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = sheetSubtle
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

                item(key = "div_$groupTitle") {
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            // Installed System Voices (matching the clean expandable list in screenshot 2)
            if (audioState.availableVoices.isNotEmpty()) {
                val sysExpanded = expandedGroup == "Device Voices"
                item(key = "hdr_device_voices") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedGroup = if (sysExpanded) "" else "Device Voices" }
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = "Device System Voices (${audioState.availableVoices.size})",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = sheetInk,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            if (sysExpanded) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = sheetSubtle,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (sysExpanded) {
                    items(audioState.availableVoices, key = { "sys_$it" }) { voiceName ->
                        val selected = audioState.selectedVoiceModuleId.isBlank() && audioState.selectedVoiceName == voiceName
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectDeviceVoice(voiceName) }
                                .padding(start = 28.dp, end = 20.dp, top = 12.dp, bottom = 12.dp)
                        ) {
                            Text(
                                text = voiceName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selected) accentBlue else sheetInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = accentBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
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
    onSleepTimerSelect: (Int) -> Unit,
    onToggleSmartClean: (Boolean) -> Unit,
    onToggleAutoPageTurn: (Boolean) -> Unit,
    onStartVocabRevision: () -> Unit,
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
            Text(
                "Voice Tone / Pitch: ${String.format("%.2fx", audioState.speechPitch)}",
                style = MaterialTheme.typography.labelLarge,
                color = sheetInk
            )
            Slider(
                value = audioState.speechPitch,
                onValueChange = onPitchChange,
                valueRange = 0.72f..1.30f,
                colors = SliderDefaults.colors(thumbColor = accentBlue, activeTrackColor = accentBlue)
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
            Text("Smart PDF Text Cleaning", style = MaterialTheme.typography.bodyMedium, color = sheetInk, modifier = Modifier.weight(1f))
            Switch(checked = settings.smartAudioTextCleaning, onCheckedChange = onToggleSmartClean)
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Auto-Page-Turn on Finish", style = MaterialTheme.typography.bodyMedium, color = sheetInk, modifier = Modifier.weight(1f))
            Switch(checked = settings.autoPageTurnOnAudio, onCheckedChange = onToggleAutoPageTurn)
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onStartVocabRevision,
                modifier = Modifier.weight(1f).testTag("audiobook_vocab_revision_button")
            ) {
                Icon(Icons.Default.Headphones, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Vocab Revision", color = sheetInk)
            }
            OutlinedButton(
                onClick = onStop,
                modifier = Modifier.weight(1f)
            ) {
                Text("Stop Reading", color = sheetSubtle)
            }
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
                OutlinedButton(onClick = onStartPageRead, modifier = Modifier.testTag("audiobook_read_page_button")) {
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
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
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
