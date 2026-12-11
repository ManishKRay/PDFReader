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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ChromeReaderMode
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DocFormat
import com.example.data.DocumentEntity
import com.example.engine.PageOrganizerItem

private enum class ToolCategory(val label: String) {
    ALL("All"),
    READ("Read"),
    EDIT("Edit"),
    CONVERT("Convert")
}

private data class HubToolItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val categories: Set<ToolCategory>,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun ToolsHubScreen(
    documents: List<DocumentEntity>,
    isBusy: Boolean,
    onPickImagesToPdf: () -> Unit,
    onOrganizeOrSplit: (DocumentEntity, List<PageOrganizerItem>, String) -> Unit,
    onCompressPdf: (DocumentEntity, Int) -> Unit,
    onConvertPdf: (DocumentEntity, String) -> Unit,
    onLockPassword: (DocumentEntity, String) -> Unit,
    onUnlockPassword: (DocumentEntity, String) -> Unit,
    onOpenReaderEdit: () -> Unit,
    onOpenReflowReader: () -> Unit,
    onOpenReadAloud: () -> Unit,
    onOpenVocabFlashcards: () -> Unit
) {
    val pdfDocs = remember(documents) { documents.filter { it.format == DocFormat.PDF.name } }
    val unlockedPdfs = remember(pdfDocs) { pdfDocs.filter { !it.isPasswordLocked } }

    var selectedCategory by remember { mutableStateOf(ToolCategory.ALL) }
    var showOrganizerDialog by remember { mutableStateOf(false) }
    var showCompressDialog by remember { mutableStateOf(false) }
    var showConvertDialog by remember { mutableStateOf(false) }
    var showLockDialog by remember { mutableStateOf(false) }

    val allTools = remember(
        onOpenReaderEdit, onOpenReflowReader, onOpenReadAloud, onOpenVocabFlashcards, onPickImagesToPdf
    ) {
        listOf(
            HubToolItem(
                id = "edit_pdf",
                title = "Edit PDF",
                subtitle = "Text edit, form fill, signatures & photos",
                icon = Icons.Default.Edit,
                accent = Color(0xFFEC4899),
                categories = setOf(ToolCategory.ALL, ToolCategory.EDIT),
                testTag = "tool_edit_pdf",
                onClick = onOpenReaderEdit
            ),
            HubToolItem(
                id = "organize_pages",
                title = "Organize pages",
                subtitle = "Reorder, duplicate, rotate, split & delete",
                icon = Icons.Default.ContentCut,
                accent = Color(0xFF38BDF8),
                categories = setOf(ToolCategory.ALL, ToolCategory.EDIT),
                testTag = "tool_page_organizer",
                onClick = { showOrganizerDialog = true }
            ),
            HubToolItem(
                id = "compress_pdf",
                title = "Compress",
                subtitle = "Reduce PDF file size for sharing",
                icon = Icons.Default.Compress,
                accent = Color(0xFF2DD4BF),
                categories = setOf(ToolCategory.ALL, ToolCategory.EDIT, ToolCategory.CONVERT),
                testTag = "tool_compress_pdf",
                onClick = { showCompressDialog = true }
            ),
            HubToolItem(
                id = "export_pdf",
                title = "Export PDF",
                subtitle = "Convert PDFs to Word, Excel, PPTX & JPG",
                icon = Icons.Default.SwapHoriz,
                accent = Color(0xFF14B8A6),
                categories = setOf(ToolCategory.ALL, ToolCategory.CONVERT),
                testTag = "tool_pdf_converter",
                onClick = { showConvertDialog = true }
            ),
            HubToolItem(
                id = "set_password",
                title = "Set password",
                subtitle = "Lock or unlock with AES-256",
                icon = Icons.Default.Lock,
                accent = Color(0xFF818CF8),
                categories = setOf(ToolCategory.ALL, ToolCategory.EDIT),
                testTag = "tool_aes_lock",
                onClick = { showLockDialog = true }
            ),
            HubToolItem(
                id = "images_to_pdf",
                title = "Images to PDF",
                subtitle = "Convert photos into a PDF",
                icon = Icons.Default.Image,
                accent = Color(0xFFFB923C),
                categories = setOf(ToolCategory.ALL, ToolCategory.CONVERT),
                testTag = "tool_images_to_pdf",
                onClick = onPickImagesToPdf
            ),
            HubToolItem(
                id = "read_aloud",
                title = "Read aloud",
                subtitle = "Listen to PDFs with audiobook playback",
                icon = Icons.Default.Headphones,
                accent = Color(0xFF38BDF8),
                categories = setOf(ToolCategory.ALL, ToolCategory.READ),
                testTag = "tool_read_aloud",
                onClick = onOpenReadAloud
            ),
            HubToolItem(
                id = "reading_mode",
                title = "Reading Mode",
                subtitle = "Reflow text for comfortable reading",
                icon = Icons.AutoMirrored.Filled.ChromeReaderMode,
                accent = Color(0xFFE6C78E),
                categories = setOf(ToolCategory.ALL, ToolCategory.READ),
                testTag = "tool_reading_mode",
                onClick = onOpenReflowReader
            ),
            HubToolItem(
                id = "vocab_flashcards",
                title = "Vocabulary",
                subtitle = "Review saved words & flashcards",
                icon = Icons.Default.Translate,
                accent = Color(0xFF22C55E),
                categories = setOf(ToolCategory.ALL, ToolCategory.READ),
                testTag = "tool_vocab_cards",
                onClick = onOpenVocabFlashcards
            )
        )
    }

    val visibleTools = remember(allTools, selectedCategory) {
        if (selectedCategory == ToolCategory.ALL) allTools else allTools.filter { selectedCategory in it.categories }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Bold Adobe-style "Tools" Title
        Text(
            text = "Tools",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 8.dp)
        )

        // Horizontal Underlined Category Tabs (All | Read | Create | Edit | Convert | AI tools | AI Study tools)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(ToolCategory.entries) { cat ->
                val selected = cat == selectedCategory
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { selectedCategory = cat }
                        .padding(vertical = 6.dp)
                        .testTag("tools_tab_${cat.name.lowercase()}")
                ) {
                    Text(
                        text = cat.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent)
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        if (isBusy) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text("Processing PDF locally on device…", style = MaterialTheme.typography.labelMedium)
            }
        }

        // Clean 2-Column Rounded Card Grid
        val rows = remember(visibleTools) { visibleTools.chunked(2) }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(rows) { pair ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    pair.forEach { tool ->
                        ModernToolCard(
                            tool = tool,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showOrganizerDialog) {
        PageOrganizerDialog(
            pdfs = unlockedPdfs,
            onDismiss = { showOrganizerDialog = false },
            onConfirm = { doc, items, title -> showOrganizerDialog = false; onOrganizeOrSplit(doc, items, title) }
        )
    }

    if (showCompressDialog) {
        CompressPdfDialog(
            pdfs = unlockedPdfs,
            onDismiss = { showCompressDialog = false },
            onCompress = { doc, quality -> showCompressDialog = false; onCompressPdf(doc, quality) }
        )
    }

    if (showConvertDialog) {
        ConvertPdfDialog(
            pdfs = unlockedPdfs,
            onDismiss = { showConvertDialog = false },
            onConvert = { doc, format -> showConvertDialog = false; onConvertPdf(doc, format) }
        )
    }

    if (showLockDialog) {
        AesLockDialog(
            pdfs = pdfDocs,
            onDismiss = { showLockDialog = false },
            onLock = { doc, pw -> showLockDialog = false; onLockPassword(doc, pw) },
            onUnlock = { doc, pw -> showLockDialog = false; onUnlockPassword(doc, pw) }
        )
    }
}

@Composable
private fun ModernToolCard(
    tool: HubToolItem,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = tool.onClick,
        modifier = modifier
            .height(106.dp)
            .testTag(tool.testTag),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tool.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tool.icon,
                    contentDescription = tool.title,
                    tint = tool.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = tool.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PageOrganizerDialog(
    pdfs: List<DocumentEntity>,
    onDismiss: () -> Unit,
    onConfirm: (DocumentEntity, List<PageOrganizerItem>, String) -> Unit
) {
    var chosenDoc by remember { mutableStateOf(pdfs.firstOrNull()) }
    val itemsList = remember(chosenDoc) {
        mutableStateListOf<PageOrganizerItem>().apply {
            val count = chosenDoc?.pageCount ?: 0
            for (i in 0 until count) add(PageOrganizerItem(i, 0))
        }
    }
    var outName by remember(chosenDoc) { mutableStateOf("${chosenDoc?.title ?: "Doc"}_Organized") }

    FolioAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Organize & Split Pages") },
        text = {
            if (chosenDoc == null) {
                Text("No unlocked PDF documents available.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pdfs.take(3).forEach { d ->
                            OutlinedButton(onClick = { chosenDoc = d }) { Text(d.title.take(10)) }
                        }
                    }
                    OutlinedTextField(
                        value = outName,
                        onValueChange = { outName = it },
                        label = { Text("New PDF Name") },
                        singleLine = true,
                        shape = FolioDialogInputShape,
                        colors = folioDialogTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Reorder, Duplicate, Rotate, Delete:", style = MaterialTheme.typography.labelSmall)
                        TextButton(onClick = { itemsList.add(PageOrganizerItem(-1, 0)) }) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("Blank", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    LazyColumn(modifier = Modifier.height(200.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(itemsList) { idx, item ->
                            Surface(shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                                    val label = if (item.originalPageIndex < 0) "Blank Page" else "Page ${item.originalPageIndex + 1} (${item.rotationDegrees}°)"
                                    Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                    IconButton(
                                        onClick = {
                                            if (idx > 0) {
                                                val tmp = itemsList[idx]
                                                itemsList[idx] = itemsList[idx - 1]
                                                itemsList[idx - 1] = tmp
                                            }
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) { Icon(Icons.Default.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(15.dp)) }
                                    IconButton(
                                        onClick = {
                                            if (idx < itemsList.lastIndex) {
                                                val tmp = itemsList[idx]
                                                itemsList[idx] = itemsList[idx + 1]
                                                itemsList[idx + 1] = tmp
                                            }
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) { Icon(Icons.Default.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(15.dp)) }
                                    IconButton(
                                        onClick = { itemsList.add(idx + 1, item.copy()) },
                                        modifier = Modifier.size(28.dp)
                                    ) { Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate page", modifier = Modifier.size(15.dp)) }
                                    IconButton(
                                        onClick = { itemsList[idx] = item.copy(rotationDegrees = (item.rotationDegrees + 90) % 360) },
                                        modifier = Modifier.size(28.dp)
                                    ) { Icon(Icons.Default.RotateRight, contentDescription = "Rotate 90", modifier = Modifier.size(15.dp)) }
                                    IconButton(
                                        onClick = { if (itemsList.size > 1) itemsList.removeAt(idx) },
                                        modifier = Modifier.size(28.dp)
                                    ) { Icon(Icons.Default.Delete, contentDescription = "Remove page", modifier = Modifier.size(15.dp)) }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            FolioDialogConfirmButton(
                text = "Save (${itemsList.size}p)",
                enabled = chosenDoc != null && itemsList.isNotEmpty(),
                onClick = { onConfirm(chosenDoc!!, itemsList.toList(), outName) }
            )
        },
        dismissButton = { FolioDialogCancelButton(onClick = onDismiss) }
    )
}

@Composable
private fun CompressPdfDialog(
    pdfs: List<DocumentEntity>,
    onDismiss: () -> Unit,
    onCompress: (DocumentEntity, Int) -> Unit
) {
    var chosen by remember { mutableStateOf(pdfs.firstOrNull()) }
    var quality by remember { mutableFloatStateOf(55f) }
    FolioAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Compress PDF") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                pdfs.take(5).forEach { d ->
                    OutlinedButton(onClick = { chosen = d }, modifier = Modifier.fillMaxWidth()) {
                        Text("${if (chosen?.id == d.id) "● " else ""}${d.title} (${formatFileSize(d.fileSizeBytes)})")
                    }
                }
                Text("Image Quality: ${quality.toInt()}%", style = MaterialTheme.typography.labelMedium)
                Slider(value = quality, onValueChange = { quality = it }, valueRange = 30f..85f)
            }
        },
        confirmButton = {
            FolioDialogConfirmButton(
                text = "Compress",
                enabled = chosen != null,
                onClick = { onCompress(chosen!!, quality.toInt()) }
            )
        },
        dismissButton = { FolioDialogCancelButton(onClick = onDismiss) }
    )
}

@Composable
private fun ConvertPdfDialog(
    pdfs: List<DocumentEntity>,
    onDismiss: () -> Unit,
    onConvert: (DocumentEntity, String) -> Unit
) {
    var chosen by remember { mutableStateOf(pdfs.firstOrNull()) }
    FolioAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export PDF") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select source PDF:", style = MaterialTheme.typography.labelMedium)
                pdfs.take(4).forEach { d ->
                    OutlinedButton(onClick = { chosen = d }, modifier = Modifier.fillMaxWidth()) {
                        Text("${if (chosen?.id == d.id) "● " else ""}${d.title}")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Export Format:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(enabled = chosen != null, onClick = { onConvert(chosen!!, "DOCX") }, modifier = Modifier.weight(1f)) { Text("Word") }
                    Button(enabled = chosen != null, onClick = { onConvert(chosen!!, "XLSX") }, modifier = Modifier.weight(1f)) { Text("Excel") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(enabled = chosen != null, onClick = { onConvert(chosen!!, "PPTX") }, modifier = Modifier.weight(1f)) { Text("PPTX") }
                    Button(enabled = chosen != null, onClick = { onConvert(chosen!!, "JPG") }, modifier = Modifier.weight(1f)) { Text("JPG") }
                }
            }
        },
        confirmButton = {},
        dismissButton = { FolioDialogCancelButton(text = "Close", onClick = onDismiss) }
    )
}

@Composable
private fun AesLockDialog(
    pdfs: List<DocumentEntity>,
    onDismiss: () -> Unit,
    onLock: (DocumentEntity, String) -> Unit,
    onUnlock: (DocumentEntity, String) -> Unit
) {
    var chosen by remember { mutableStateOf(pdfs.firstOrNull()) }
    var pw by remember { mutableStateOf("") }
    FolioAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Password (AES-256)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pdfs.take(5).forEach { d ->
                    OutlinedButton(onClick = { chosen = d }, modifier = Modifier.fillMaxWidth()) {
                        val badge = if (d.isPasswordLocked) "🔒 " else "🔓 "
                        Text("${if (chosen?.id == d.id) "● " else ""}$badge${d.title}")
                    }
                }
                OutlinedTextField(
                    value = pw,
                    onValueChange = { pw = it },
                    label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = FolioDialogInputShape,
                    colors = folioDialogTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            FolioDialogConfirmButton(
                text = if (chosen?.isPasswordLocked == true) "Unlock" else "Encrypt",
                enabled = chosen != null && pw.length >= 4,
                onClick = {
                    val c = chosen!!
                    if (c.isPasswordLocked) onUnlock(c, pw) else onLock(c, pw)
                }
            )
        },
        dismissButton = { FolioDialogCancelButton(onClick = onDismiss) }
    )
}
