package com.example.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.automirrored.filled.ChromeReaderMode
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BrandingWatermark
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DocFormat
import com.example.data.DocumentEntity
import com.example.engine.BlankPageTemplate
import com.example.engine.PageOrganizerItem
import com.example.engine.PdfCompareSummary
import kotlin.math.hypot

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
    pendingScanBitmap: Bitmap?,
    onDismissScanPreview: () -> Unit,
    onConfirmScanPerspective: (Bitmap, List<Pair<Float, Float>>, Boolean, String) -> Unit,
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

    if (pendingScanBitmap != null) {
        PerspectiveScannerEditorScreen(
            bitmap = pendingScanBitmap,
            onCancel = onDismissScanPreview,
            onSavePdf = { corners, enhance, title ->
                onConfirmScanPerspective(pendingScanBitmap, corners, enhance, title)
            }
        )
        return
    }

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
private fun PerspectiveScannerEditorScreen(
    bitmap: Bitmap,
    onCancel: () -> Unit,
    onSavePdf: (List<Pair<Float, Float>>, Boolean, String) -> Unit
) {
    var title by remember { mutableStateOf("Scanned_Document") }
    var enhanceContrast by remember { mutableStateOf(true) }
    val corners = remember {
        mutableStateListOf(
            0.08f to 0.08f,
            0.92f to 0.08f,
            0.92f to 0.92f,
            0.08f to 0.92f
        )
    }
    var draggingIdx by remember { mutableStateOf(-1) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Auto-Crop & Perspective Fix", style = MaterialTheme.typography.headlineSmall)
        Text("Drag the 4 corner handles to align document edges.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black)
        ) {
            val w = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val h = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Captured scan preview",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { start ->
                                val nx = start.x / w
                                val ny = start.y / h
                                draggingIdx = corners.indices.minByOrNull { i ->
                                    hypot((corners[i].first - nx).toDouble(), (corners[i].second - ny).toDouble())
                                } ?: -1
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                if (draggingIdx in 0..3) {
                                    corners[draggingIdx] =
                                        (change.position.x / w).coerceIn(0.02f, 0.98f) to
                                        (change.position.y / h).coerceIn(0.02f, 0.98f)
                                }
                            },
                            onDragEnd = { draggingIdx = -1 }
                        )
                    }
            ) {
                val path = Path().apply {
                    moveTo(corners[0].first * size.width, corners[0].second * size.height)
                    lineTo(corners[1].first * size.width, corners[1].second * size.height)
                    lineTo(corners[2].first * size.width, corners[2].second * size.height)
                    lineTo(corners[3].first * size.width, corners[3].second * size.height)
                    close()
                }
                drawPath(path, Color(0xFFDFB463), style = Stroke(width = 5f))
                corners.forEach { (cx, cy) ->
                    drawCircle(Color(0xFFB84A39), radius = 18f, center = Offset(cx * size.width, cy * size.height))
                    drawCircle(Color.White, radius = 8f, center = Offset(cx * size.width, cy * size.height))
                }
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("PDF File Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Scan Contrast Booster & OCR", modifier = Modifier.weight(1f))
            Switch(checked = enhanceContrast, onCheckedChange = { enhanceContrast = it })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("Cancel") }
            Button(
                onClick = { onSavePdf(corners.toList(), enhanceContrast, title) },
                modifier = Modifier.weight(1f)
            ) { Text("Fix & Save PDF") }
        }
    }
}

@Composable
private fun MergePdfsDialog(
    pdfs: List<DocumentEntity>,
    onDismiss: () -> Unit,
    onMerge: (List<Long>, String) -> Unit
) {
    val selectedIds = remember { mutableStateListOf<Long>() }
    var outputTitle by remember { mutableStateOf("Merged_Folio") }
    FolioAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Combine PDFs") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = outputTitle,
                    onValueChange = { outputTitle = it },
                    label = { Text("Output Title") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = folioDialogTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.height(200.dp)) {
                    items(pdfs, key = { it.id }) { doc ->
                        val checked = doc.id in selectedIds
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Checkbox(checked = checked, onCheckedChange = { if (it) selectedIds.add(doc.id) else selectedIds.remove(doc.id) })
                            Text("${doc.title} (${doc.pageCount}p)", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(enabled = selectedIds.size >= 2, onClick = { onMerge(selectedIds.toList(), outputTitle) }) {
                Text("Combine (${selectedIds.size})")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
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
                        shape = RoundedCornerShape(12.dp),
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
            Button(
                enabled = chosenDoc != null && itemsList.isNotEmpty(),
                onClick = { onConfirm(chosenDoc!!, itemsList.toList(), outName) }
            ) { Text("Save (${itemsList.size}p)") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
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
            Button(enabled = chosen != null, onClick = { onCompress(chosen!!, quality.toInt()) }) { Text("Compress") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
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
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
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
                    shape = RoundedCornerShape(12.dp),
                    colors = folioDialogTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = chosen != null && pw.length >= 4,
                onClick = {
                    val c = chosen!!
                    if (c.isPasswordLocked) onUnlock(c, pw) else onLock(c, pw)
                }
            ) {
                Text(if (chosen?.isPasswordLocked == true) "Unlock PDF" else "Encrypt AES-256")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun WatermarkPdfDialog(
    pdfs: List<DocumentEntity>,
    onDismiss: () -> Unit,
    onApply: (DocumentEntity, String, Int, Float, Int) -> Unit
) {
    var chosen by remember { mutableStateOf(pdfs.firstOrNull()) }
    var text by remember { mutableStateOf("CONFIDENTIAL") }
    var opacity by remember { mutableFloatStateOf(28f) }
    var diagonal by remember { mutableStateOf(true) }
    var colorArgb by remember { mutableStateOf(0xFFB84A39.toInt()) }

    FolioAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Watermark PDF") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pdfs.take(4).forEach { d ->
                    OutlinedButton(onClick = { chosen = d }, modifier = Modifier.fillMaxWidth()) {
                        Text("${if (chosen?.id == d.id) "● " else ""}${d.title}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Watermark Text") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = folioDialogTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("CONFIDENTIAL", "DRAFT", "COPY").forEach { preset ->
                        FilterChip(selected = text == preset, onClick = { text = preset }, label = { Text(preset, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Text("Opacity: ${opacity.toInt()}%", style = MaterialTheme.typography.labelMedium)
                Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 10f..75f)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Diagonal Angle (-35°)", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    Switch(checked = diagonal, onCheckedChange = { diagonal = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Red" to 0xFFB84A39.toInt(), "Slate" to 0xFF475569.toInt(), "Blue" to 0xFF1D4ED8.toInt()).forEach { (lbl, col) ->
                        FilterChip(selected = colorArgb == col, onClick = { colorArgb = col }, label = { Text(lbl) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = chosen != null && text.isNotBlank(),
                onClick = { onApply(chosen!!, text, opacity.toInt(), if (diagonal) -35f else 0f, colorArgb) }
            ) { Text("Apply Watermark") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun HeaderFooterPdfDialog(
    pdfs: List<DocumentEntity>,
    onDismiss: () -> Unit,
    onApply: (DocumentEntity, String, String, Boolean) -> Unit
) {
    var chosen by remember { mutableStateOf(pdfs.firstOrNull()) }
    var header by remember { mutableStateOf("") }
    var footer by remember { mutableStateOf("Confidential Document") }
    var pageNums by remember { mutableStateOf(true) }

    FolioAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Header, Footer & Page Numbers") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pdfs.take(4).forEach { d ->
                    OutlinedButton(onClick = { chosen = d }, modifier = Modifier.fillMaxWidth()) {
                        Text("${if (chosen?.id == d.id) "● " else ""}${d.title}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                OutlinedTextField(
                    value = header,
                    onValueChange = { header = it },
                    label = { Text("Header Text (Top Center)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = folioDialogTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = footer,
                    onValueChange = { footer = it },
                    label = { Text("Footer Text (Bottom Left)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = folioDialogTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Include Page X of Y", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    Switch(checked = pageNums, onCheckedChange = { pageNums = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = chosen != null && (header.isNotBlank() || footer.isNotBlank() || pageNums),
                onClick = { onApply(chosen!!, header, footer, pageNums) }
            ) { Text("Apply to PDF") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun BatesNumberingDialog(
    pdfs: List<DocumentEntity>,
    onDismiss: () -> Unit,
    onApply: (DocumentEntity, String, Int, Int, String, String) -> Unit
) {
    var chosen by remember { mutableStateOf(pdfs.firstOrNull()) }
    var prefix by remember { mutableStateOf("CASE-") }
    var startNumText by remember { mutableStateOf("1") }
    var suffix by remember { mutableStateOf("") }
    var position by remember { mutableStateOf("BOTTOM_RIGHT") }

    FolioAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bates Numbering") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pdfs.take(4).forEach { d ->
                    OutlinedButton(onClick = { chosen = d }, modifier = Modifier.fillMaxWidth()) {
                        Text("${if (chosen?.id == d.id) "● " else ""}${d.title}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = prefix,
                        onValueChange = { prefix = it },
                        label = { Text("Prefix") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = folioDialogTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = startNumText,
                        onValueChange = { startNumText = it.filter(Char::isDigit) },
                        label = { Text("Start #") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = folioDialogTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = suffix,
                    onValueChange = { suffix = it },
                    label = { Text("Optional Suffix") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = folioDialogTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("TOP_RIGHT" to "Top Right", "BOTTOM_RIGHT" to "Btm Right", "BOTTOM_LEFT" to "Btm Left").forEach { (code, lbl) ->
                        FilterChip(selected = position == code, onClick = { position = code }, label = { Text(lbl, style = MaterialTheme.typography.labelSmall) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = chosen != null,
                onClick = { onApply(chosen!!, prefix, startNumText.toIntOrNull() ?: 1, 6, suffix, position) }
            ) { Text("Apply Bates") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ComparePdfsPickerDialog(
    pdfs: List<DocumentEntity>,
    onDismiss: () -> Unit,
    onCompare: (DocumentEntity, DocumentEntity) -> Unit
) {
    var docA by remember { mutableStateOf(pdfs.getOrNull(0)) }
    var docB by remember { mutableStateOf(pdfs.getOrNull(1) ?: pdfs.getOrNull(0)) }

    FolioAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Compare Two PDFs") },
        text = {
            if (pdfs.size < 2) {
                Text("Import or create at least 2 unlocked PDFs to compare them.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Original PDF (A):", style = MaterialTheme.typography.labelMedium)
                    pdfs.take(4).forEach { d ->
                        OutlinedButton(onClick = { docA = d }, modifier = Modifier.fillMaxWidth()) {
                            Text("${if (docA?.id == d.id) "● " else ""}${d.title}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Text("Revised PDF (B):", style = MaterialTheme.typography.labelMedium)
                    pdfs.take(4).forEach { d ->
                        OutlinedButton(onClick = { docB = d }, modifier = Modifier.fillMaxWidth()) {
                            Text("${if (docB?.id == d.id) "● " else ""}${d.title}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = docA != null && docB != null && docA?.id != docB?.id,
                shape = RoundedCornerShape(12.dp),
                onClick = { onCompare(docA!!, docB!!) }
            ) { Text("Compare") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CompareResultDialog(
    summary: PdfCompareSummary,
    onDismiss: () -> Unit
) {
    FolioAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Document Compare Report") },
        text = {
            LazyColumn(modifier = Modifier.height(340.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    Text(
                        "A: ${summary.docATitle} (${summary.docAPageCount}p)\nB: ${summary.docBTitle} (${summary.docBPageCount}p)",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Unchanged: ${summary.unchangedCount}  •  Added: ${summary.addedLines.size}  •  Removed: ${summary.removedLines.size}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                }
                if (summary.addedLines.isNotEmpty()) {
                    item { Text("Added in B (+):", style = MaterialTheme.typography.labelMedium, color = Color(0xFF22C55E)) }
                    items(summary.addedLines) { line ->
                        Surface(color = Color(0x2622C55E), shape = RoundedCornerShape(6.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("+ $line", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(6.dp))
                        }
                    }
                }
                if (summary.removedLines.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(4.dp))
                        Text("Removed from A (−):", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                    }
                    items(summary.removedLines) { line ->
                        Surface(color = Color(0x26EF4444), shape = RoundedCornerShape(6.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("− $line", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(6.dp))
                        }
                    }
                }
                if (summary.addedLines.isEmpty() && summary.removedLines.isEmpty()) {
                    item { Text("No text differences found between these two PDFs.", style = MaterialTheme.typography.bodyMedium) }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Close") } }
    )
}
