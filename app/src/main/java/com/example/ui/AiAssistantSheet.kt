package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ai.ExtractedKeyWord
import com.example.data.ChatMessageEntity
import com.example.data.SupportedLanguage
import com.example.viewmodel.AiPanelState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantBottomSheet(
    documentTitle: String,
    language: SupportedLanguage,
    chatMessages: List<ChatMessageEntity>,
    aiState: AiPanelState,
    onDismiss: () -> Unit,
    onSendQuestion: (String) -> Unit,
    onSummarize: () -> Unit,
    onSimplify: () -> Unit,
    onTranslate: () -> Unit,
    onExtractKeyWords: () -> Unit,
    onStudyGuide: () -> Unit,
    onMindMap: () -> Unit,
    onQuiz: () -> Unit,
    onPodcast: () -> Unit,
    onSaveExtractedWord: (ExtractedKeyWord) -> Unit,
    onClearChat: () -> Unit,
    onClearResult: () -> Unit
) {
    var question by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI Document Studio", style = MaterialTheme.typography.titleLarge)
                    Text(documentTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (chatMessages.isNotEmpty()) {
                    IconButton(onClick = onClearChat) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear chat")
                    }
                }
            }

            // 1-Tap AI Quick Tools
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    AssistChip(
                        onClick = onSummarize,
                        label = { Text("AI Summary") },
                        leadingIcon = { Icon(Icons.Default.Summarize, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("ai_summary_chip")
                    )
                }
                item {
                    AssistChip(
                        onClick = onSimplify,
                        label = { Text("Simplify / Explain") },
                        leadingIcon = { Icon(Icons.Default.Lightbulb, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("ai_simplify_chip")
                    )
                }
                item {
                    AssistChip(
                        onClick = onTranslate,
                        label = { Text("Translate → ${language.nativeLabel}") },
                        leadingIcon = { Icon(Icons.Default.Translate, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("ai_translate_chip")
                    )
                }
                item {
                    AssistChip(
                        onClick = onStudyGuide,
                        label = { Text("Study Guide") },
                        leadingIcon = { Icon(Icons.Default.MenuBook, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("ai_study_guide_chip")
                    )
                }
                item {
                    AssistChip(
                        onClick = onMindMap,
                        label = { Text("Mind Map") },
                        leadingIcon = { Icon(Icons.Default.AccountTree, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("ai_mind_map_chip")
                    )
                }
                item {
                    AssistChip(
                        onClick = onQuiz,
                        label = { Text("Quiz") },
                        leadingIcon = { Icon(Icons.Default.Quiz, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("ai_quiz_chip")
                    )
                }
                item {
                    AssistChip(
                        onClick = onPodcast,
                        label = { Text("Podcast") },
                        leadingIcon = { Icon(Icons.Default.Podcasts, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("ai_podcast_chip")
                    )
                }
                item {
                    AssistChip(
                        onClick = onExtractKeyWords,
                        label = { Text("Extract Key Words") },
                        leadingIcon = { Icon(Icons.Default.BookmarkAdd, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("ai_keywords_chip")
                    )
                }
            }

            // AI Result / Streaming / Error / Extracted Keywords Area
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (aiState) {
                    AiPanelState.Loading -> {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(10.dp))
                                Text("Analyzing document with AI…", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    is AiPanelState.Streaming -> {
                        item {
                            AiResultCard(title = "${aiState.title} (Streaming…)", body = aiState.text, onDismiss = null)
                        }
                    }
                    is AiPanelState.Success -> {
                        item {
                            AiResultCard(title = aiState.title, body = aiState.text, onDismiss = onClearResult)
                        }
                    }
                    is AiPanelState.Error -> {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    aiState.message,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                    is AiPanelState.Keywords -> {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("Extracted Key Vocabulary", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                TextButton(onClick = onClearResult) { Text("Done") }
                            }
                        }
                        items(aiState.items) { kw ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${kw.word} (${kw.partOfSpeech})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                        Text("${language.displayName}: ${kw.translatedMeaning}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                        Text("English: ${kw.englishMeaning}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = { onSaveExtractedWord(kw) }) {
                                        Icon(Icons.Default.BookmarkAdd, contentDescription = "Save word to vocabulary")
                                    }
                                }
                            }
                        }
                    }
                    AiPanelState.Idle -> Unit
                }

                // Multi-turn Chat History
                if (chatMessages.isEmpty() && aiState is AiPanelState.Idle) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Ask anything about this document — cite key clauses, compare figures, quiz yourself, or use the quick action chips above.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    items(chatMessages, key = { it.id }) { msg ->
                        val isUser = msg.role == "user"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth(0.88f)
                            ) {
                                Text(
                                    text = msg.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Chat Input Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp)
            ) {
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    placeholder = { Text("Ask a question about this PDF…") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_input"),
                    shape = RoundedCornerShape(16.dp),
                    maxLines = 3
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        val q = question.trim()
                        if (q.isNotEmpty()) {
                            question = ""
                            onSendQuestion(q)
                        }
                    },
                    modifier = Modifier.testTag("ai_chat_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send question", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun AiResultCard(title: String, body: String, onDismiss: (() -> Unit)?) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                if (onDismiss != null) {
                    TextButton(onClick = onDismiss) { Text("Hide") }
                }
            }
            Text(body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
