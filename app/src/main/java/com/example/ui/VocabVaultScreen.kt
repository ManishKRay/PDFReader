package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.OfflineDictionary
import com.example.data.SupportedLanguage
import com.example.data.VocabWordEntity
import com.example.viewmodel.WordLookupState

private enum class VocabularyMode(val label: String) {
    WORDS("Words"),
    FLASHCARDS("Flashcards"),
    QUIZ("Quiz")
}

@Composable
fun VocabVaultScreen(
    words: List<VocabWordEntity>,
    language: SupportedLanguage,
    onlineLookup: WordLookupState? = null,
    resumePdfLabel: String? = null,
    onResumePdf: (() -> Unit)? = null,
    onLookupOnline: (String) -> Unit = {},
    onClearOnlineLookup: () -> Unit = {},
    onRefreshWordOnline: (VocabWordEntity) -> Unit = {},
    onSpeakWord: (String) -> Unit,
    onSaveWord: (String, String, String, String, String, String) -> Unit,
    onReviewSpacedRep: (VocabWordEntity, Int) -> Unit,
    onDeleteWord: (Long) -> Unit,
    onExport: (String) -> Unit
) {
    var mode by remember { mutableStateOf(VocabularyMode.WORDS) }
    var search by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val filteredWords = remember(words, search) {
        words.filter { w ->
            search.isBlank() ||
                w.word.contains(search, ignoreCase = true) ||
                w.translatedMeaning.contains(search, ignoreCase = true) ||
                w.englishMeaning.contains(search, ignoreCase = true) ||
                w.partOfSpeech.contains(search, ignoreCase = true)
        }
    }

    val offlineDictMatch = remember(search, language) {
        if (search.trim().length >= 2) OfflineDictionary.lookup(search.trim()) else null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick Return to Open PDF banner when Vocabulary was opened in between reading
        if (resumePdfLabel != null && onResumePdf != null) {
            Surface(
                onClick = onResumePdf,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vocab_return_to_pdf_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Return to open PDF",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Resume PDF • $resumePdfLabel",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1
                    )
                }
            }
        }

        // Header
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "ONLINE DICTIONARY • ${language.displayName.uppercase()} • ${words.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text("Vocabulary", style = MaterialTheme.typography.headlineMedium)
            }
            IconButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("vocab_add_word_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add word")
            }
        }

        // Mode Switcher: Words / Flashcards / Quiz
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            VocabularyMode.entries.forEachIndexed { idx, m ->
                SegmentedButton(
                    selected = mode == m,
                    onClick = { mode = m },
                    shape = SegmentedButtonDefaults.itemShape(idx, VocabularyMode.entries.size),
                    modifier = Modifier.testTag("vocab_mode_${m.name.lowercase()}")
                ) {
                    Text(m.label)
                }
            }
        }

        when (mode) {
            VocabularyMode.WORDS -> {
                // Export Actions Row: Serial PDF, CSV, TXT
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        AssistChip(
                            onClick = { onExport("PDF") },
                            label = { Text("PDF") },
                            leadingIcon = { Icon(Icons.Default.PictureAsPdf, null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("export_vocab_pdf_button")
                        )
                    }
                    item {
                        AssistChip(
                            onClick = { onExport("CSV") },
                            label = { Text("CSV") },
                            leadingIcon = { Icon(Icons.Default.TableChart, null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("export_vocab_csv_button")
                        )
                    }
                    item {
                        AssistChip(
                            onClick = { onExport("TXT") },
                            label = { Text("TXT") },
                            leadingIcon = { Icon(Icons.Default.Description, null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("export_vocab_txt_button")
                        )
                    }
                }

                // Online Dictionary & Vocabulary Search
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = {
                            search = it
                            if (it.isBlank()) onClearOnlineLookup()
                        },
                        placeholder = { Text("Search or look up online…") },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        trailingIcon = {
                            if (search.isNotEmpty()) {
                                IconButton(onClick = {
                                    search = ""
                                    onClearOnlineLookup()
                                }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (search.trim().length >= 2) onLookupOnline(search.trim())
                            }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("vocab_search_input")
                    )
                    if (search.trim().length >= 2) {
                        Button(
                            onClick = { onLookupOnline(search.trim()) },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                            modifier = Modifier.testTag("vocab_online_lookup_button")
                        ) {
                            Icon(Icons.Default.Language, contentDescription = "Look up online", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Live Online Dictionary Lookup Result Dialog (unified FolioAlertDialog matching all app dialogs)
                if (onlineLookup != null) {
                    FolioAlertDialog(
                        onDismissRequest = onClearOnlineLookup,
                        modifier = Modifier.testTag("vocab_online_lookup_card"),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = onlineLookup.word,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = FolioDialogInputShape,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Text(
                                        text = onlineLookup.partOfSpeech,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                IconButton(
                                    onClick = { onSpeakWord(onlineLookup.word) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Default.VolumeUp,
                                        contentDescription = "Pronounce",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                if (onlineLookup.isLoading) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Text(
                                            text = "Looking up meaning…",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    if (onlineLookup.translatedMeaning.isNotBlank() && onlineLookup.translatedMeaning != "—") {
                                        Surface(
                                            shape = FolioDialogInputShape,
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = language.nativeLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = onlineLookup.translatedMeaning,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                    if (onlineLookup.englishMeaning.isNotBlank()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "English",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = onlineLookup.englishMeaning,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    if (onlineLookup.exampleSentence.isNotBlank()) {
                                        Text(
                                            text = "“${onlineLookup.exampleSentence}”",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            if (!onlineLookup.isLoading && !onlineLookup.isSavedInVocabulary) {
                                FolioDialogConfirmButton(
                                    text = "Save",
                                    onClick = {
                                        onSaveWord(
                                            onlineLookup.word,
                                            onlineLookup.partOfSpeech,
                                            onlineLookup.englishMeaning,
                                            onlineLookup.translatedMeaning.ifBlank { onlineLookup.englishMeaning },
                                            onlineLookup.topicTag,
                                            onlineLookup.exampleSentence
                                        )
                                        onClearOnlineLookup()
                                    },
                                    modifier = Modifier.testTag("vocab_save_online_lookup_button")
                                )
                            } else {
                                FolioDialogConfirmButton(
                                    text = if (onlineLookup.isSavedInVocabulary) "Saved" else "OK",
                                    enabled = !onlineLookup.isLoading,
                                    onClick = onClearOnlineLookup
                                )
                            }
                        },
                        dismissButton = {
                            FolioDialogCancelButton(
                                text = "Close",
                                onClick = onClearOnlineLookup
                            )
                        }
                    )
                }
                if (onlineLookup == null && offlineDictMatch != null) {
                    Surface(
                        shape = FolioDialogShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 0.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "${offlineDictMatch.word} (${offlineDictMatch.partOfSpeech})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "${language.displayName}: ${offlineDictMatch.meaningFor(language)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    "English: ${offlineDictMatch.englishMeaning}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            FolioDialogConfirmButton(
                                text = "Add",
                                onClick = {
                                    onSaveWord(
                                        offlineDictMatch.word,
                                        offlineDictMatch.partOfSpeech,
                                        offlineDictMatch.englishMeaning,
                                        offlineDictMatch.meaningFor(language),
                                        "",
                                        ""
                                    )
                                }
                            )
                        }
                    }
                }

                // Clean Word List: Serial #, Word, Word Type, Selected Language & English Meanings + 1-Tap Online Refresh
                if (filteredWords.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            "No saved words yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(filteredWords, key = { _, w -> w.id }) { idx, item ->
                            val langName = SupportedLanguage.fromCode(item.languageCode).displayName
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "${idx + 1}. ${item.word}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = item.partOfSpeech,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(Modifier.weight(1f))
                                        IconButton(onClick = { onRefreshWordOnline(item) }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Default.Refresh, contentDescription = "Refresh online meaning", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onSpeakWord(item.word) }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Default.VolumeUp, contentDescription = "Pronounce", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteWord(item.id) }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete word", modifier = Modifier.size(18.dp))
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                                    Text(
                                        text = "$langName: ${item.translatedMeaning}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "English: ${item.englishMeaning}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            VocabularyMode.FLASHCARDS -> {
                FlashcardsSpacedRepPane(
                    words = words,
                    onSpeak = onSpeakWord,
                    onRate = onReviewSpacedRep
                )
            }

            VocabularyMode.QUIZ -> {
                VocabQuizPane(words = words, onRate = onReviewSpacedRep)
            }
        }
    }

    if (showAddDialog) {
        AddCustomVocabDialog(
            language = language,
            onDismiss = { showAddDialog = false },
            onSave = { w, pos, en, tr ->
                showAddDialog = false
                onSaveWord(w, pos, en, tr, "", "")
            }
        )
    }
}

@Composable
private fun FlashcardsSpacedRepPane(
    words: List<VocabWordEntity>,
    onSpeak: (String) -> Unit,
    onRate: (VocabWordEntity, Int) -> Unit
) {
    if (words.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Tap words while reading any PDF to practice flashcards here.")
        }
        return
    }
    val ordered = remember(words) { words.sortedBy { it.nextReviewAt } }
    var cardIndex by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    val current = ordered[cardIndex % ordered.size]

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "Card ${(cardIndex % ordered.size) + 1} of ${ordered.size} • ${current.partOfSpeech}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clickable { revealed = !revealed }
                .testTag("flashcard_surface"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.Style, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(8.dp))
                Text(current.word, style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
                Text(current.partOfSpeech, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                IconButton(onClick = { onSpeak(current.word) }) {
                    Icon(Icons.Default.VolumeUp, contentDescription = "Speak word")
                }
                if (revealed) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        current.translatedMeaning,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.secondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(current.englishMeaning, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                } else {
                    Spacer(Modifier.height(10.dp))
                    Text("Tap card to reveal meanings", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { onRate(current, 0); revealed = false; cardIndex++ },
                modifier = Modifier.weight(1f)
            ) { Text("Again") }
            Button(
                onClick = { onRate(current, 1); revealed = false; cardIndex++ },
                modifier = Modifier.weight(1f)
            ) { Text("Good") }
            OutlinedButton(
                onClick = { onRate(current, 2); revealed = false; cardIndex++ },
                modifier = Modifier.weight(1f)
            ) { Text("Easy") }
        }
    }
}

@Composable
private fun VocabQuizPane(
    words: List<VocabWordEntity>,
    onRate: (VocabWordEntity, Int) -> Unit
) {
    if (words.size < 2) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Tap at least 2 words in any PDF to start a Quiz.")
        }
        return
    }
    var qIdx by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val target = words[qIdx % words.size]
    val options = remember(qIdx, words) {
        val distractors = (words.filter { it.id != target.id }.map { it.translatedMeaning } +
            OfflineDictionary.allStarterWords().map { it.meaningFor(SupportedLanguage.HINDI) })
            .distinct()
            .filter { it != target.translatedMeaning }
            .take(3)
        (distractors + target.translatedMeaning).shuffled()
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Quiz, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.width(8.dp))
            Text("Score: $score", style = MaterialTheme.typography.titleMedium)
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Select the matching meaning (${target.partOfSpeech}):", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Text(target.word, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(target.englishMeaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        options.forEach { opt ->
            OutlinedButton(
                onClick = {
                    val correct = opt == target.translatedMeaning
                    if (correct) {
                        score++
                        onRate(target, 2)
                        feedback = "Correct! ${target.word} = ${target.translatedMeaning}"
                    } else {
                        onRate(target, 0)
                        feedback = "Answer: ${target.translatedMeaning}"
                    }
                    qIdx++
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(opt, modifier = Modifier.padding(vertical = 6.dp))
            }
        }
        feedback?.let {
            Text(it, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
private fun AddCustomVocabDialog(
    language: SupportedLanguage,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var word by remember { mutableStateOf("") }
    var wordType by remember { mutableStateOf("Noun") }
    var translation by remember { mutableStateOf("") }
    var meaning by remember { mutableStateOf("") }
    val types = listOf("Noun", "Verb", "Adjective", "Adverb")

    FolioAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Word to Vocabulary") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = word,
                    onValueChange = { word = it },
                    label = { Text("Word") },
                    singleLine = true,
                    shape = FolioDialogInputShape,
                    colors = folioDialogTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Word Type", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(types) { t ->
                        FilterChip(selected = wordType == t, onClick = { wordType = t }, label = { Text(t) })
                    }
                }
                OutlinedTextField(
                    value = translation,
                    onValueChange = { translation = it },
                    label = { Text("${language.displayName} Meaning(s)") },
                    shape = FolioDialogInputShape,
                    colors = folioDialogTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = meaning,
                    onValueChange = { meaning = it },
                    label = { Text("English Meaning(s)") },
                    shape = FolioDialogInputShape,
                    colors = folioDialogTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            FolioDialogConfirmButton(
                text = "Add",
                enabled = word.isNotBlank() && (translation.isNotBlank() || meaning.isNotBlank()),
                onClick = {
                    onSave(
                        word.trim(),
                        wordType,
                        meaning.trim().ifBlank { translation.trim() },
                        translation.trim().ifBlank { meaning.trim() }
                    )
                }
            )
        },
        dismissButton = { FolioDialogCancelButton(onClick = onDismiss) }
    )
}
