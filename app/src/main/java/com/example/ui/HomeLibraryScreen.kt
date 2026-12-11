package com.example.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DocFormat
import com.example.data.DocumentEntity
import com.example.data.UserSettings
import com.example.engine.BlankPageTemplate
import com.example.viewmodel.LibraryFilter

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeLibraryScreen(
    documents: List<DocumentEntity>,
    docThumbnails: Map<Long, Bitmap>,
    searchQuery: String,
    activeFilter: LibraryFilter,
    selectedFolder: String?,
    multiSelectIds: Set<Long>,
    settings: UserSettings,
    onRequestThumbnail: (DocumentEntity) -> Unit,
    onSearchChange: (String) -> Unit,
    onFilterChange: (LibraryFilter) -> Unit,
    onSelectFolder: (String?) -> Unit,
    onToggleGridView: (Boolean) -> Unit,
    onOpenDocument: (DocumentEntity) -> Unit,
    onOpenDocumentInNewWindow: (DocumentEntity) -> Unit,
    onToggleMultiSelect: (Long) -> Unit,
    onClearMultiSelect: () -> Unit,
    onOpenSelectedInWindows: () -> Unit,
    onImportPicker: () -> Unit,
    onOpenScanner: () -> Unit,
    onCreateBlankPdf: (String, Int, BlankPageTemplate, String) -> Unit,
    onToggleFavorite: (DocumentEntity) -> Unit,
    onToggleBiometric: (DocumentEntity) -> Unit,
    onLockPassword: (DocumentEntity, String) -> Unit,
    onUnlockPassword: (DocumentEntity, String) -> Unit,
    onPinToHome: (DocumentEntity) -> Unit,
    onPrint: (DocumentEntity) -> Unit,
    onDelete: (DocumentEntity) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showQuickAddSheet by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(searchQuery.isNotEmpty()) }
    var passwordTargetDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var passwordInput by remember { mutableStateOf("") }

    val folders = remember(documents) {
        documents.map { it.folderName }.distinct().sorted()
    }

    val displayedDocs = remember(documents, activeFilter, selectedFolder) {
        when (activeFilter) {
            LibraryFilter.RECENT -> documents.sortedByDescending { it.lastOpenedAt }
            LibraryFilter.FAVORITES -> documents.filter { it.isFavorite }
            LibraryFilter.ALL -> documents
            LibraryFilter.FOLDERS -> if (selectedFolder == null) documents else documents.filter { it.folderName == selectedFolder }
        }
    }

    val topTabs = listOf(
        LibraryFilter.RECENT to "Recent",
        LibraryFilter.FAVORITES to "Starred",
        LibraryFilter.ALL to "On device",
        LibraryFilter.FOLDERS to "Folders"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Multi-Select contextual action bar (Split Window + Tabs)
            AnimatedVisibility(visible = multiSelectIds.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onClearMultiSelect) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel selection")
                        }
                        Text(
                            "${multiSelectIds.size} selected",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = onOpenSelectedInWindows,
                            modifier = Modifier.testTag("open_in_windows_button")
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open in Windows")
                        }
                    }
                }
            }

            // Clean Adobe-Style Underlined Top Tabs + Search & View Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(topTabs) { (filter, label) ->
                        val selected = activeFilter == filter
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { onFilterChange(filter) }
                                .padding(vertical = 6.dp)
                                .testTag("filter_chip_${filter.name.lowercase()}")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(28.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = {
                        showSearchBar = !showSearchBar
                        if (!showSearchBar && searchQuery.isNotEmpty()) onSearchChange("")
                    },
                    modifier = Modifier.testTag("toggle_library_search_button")
                ) {
                    Icon(if (showSearchBar) Icons.Default.Close else Icons.Default.Search, contentDescription = "Search library")
                }
                IconButton(
                    onClick = { onToggleGridView(!settings.gridViewEnabled) },
                    modifier = Modifier.testTag("toggle_grid_list_button")
                ) {
                    Icon(
                        imageVector = if (settings.gridViewEnabled) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                        contentDescription = "Toggle grid or list"
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            AnimatedVisibility(visible = showSearchBar) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("library_search_input"),
                    placeholder = { Text("Search PDFs, folders & document text…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }

            // Folder pills when Folders tab is selected
            if (activeFilter == LibraryFilter.FOLDERS && folders.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        AssistChip(
                            onClick = { onSelectFolder(null) },
                            label = { Text("All Folders") },
                            leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                    items(folders) { folder ->
                        FilterChip(
                            selected = selectedFolder == folder,
                            onClick = { onSelectFolder(if (selectedFolder == folder) null else folder) },
                            label = { Text(folder) }
                        )
                    }
                }
            }

            if (displayedDocs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            Icons.AutoMirrored.Filled.LibraryBooks,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text("No documents yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Tap + to import PDFs, scan pages with your camera, or create a blank PDF.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (settings.gridViewEnabled) {
                val rows = displayedDocs.chunked(2)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(rows) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { doc ->
                                LaunchedEffect(doc.id) { onRequestThumbnail(doc) }
                                DocumentGridCard(
                                    doc = doc,
                                    thumbnail = docThumbnails[doc.id],
                                    isSelected = doc.id in multiSelectIds,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        if (multiSelectIds.isNotEmpty()) onToggleMultiSelect(doc.id)
                                        else if (doc.isPasswordLocked) {
                                            passwordTargetDoc = doc
                                            passwordInput = ""
                                        } else onOpenDocument(doc)
                                    },
                                    onLongClick = { onToggleMultiSelect(doc.id) },
                                    onToggleFavorite = { onToggleFavorite(doc) }
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                // Clean Adobe-Style Thumbnail Document List Rows
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp)
                ) {
                    items(displayedDocs, key = { it.id }) { doc ->
                        LaunchedEffect(doc.id) { onRequestThumbnail(doc) }
                        CleanDocumentListRow(
                            doc = doc,
                            thumbnail = docThumbnails[doc.id],
                            isSelected = doc.id in multiSelectIds,
                            onClick = {
                                if (multiSelectIds.isNotEmpty()) onToggleMultiSelect(doc.id)
                                else if (doc.isPasswordLocked) {
                                    passwordTargetDoc = doc
                                    passwordInput = ""
                                } else onOpenDocument(doc)
                            },
                            onLongClick = { onToggleMultiSelect(doc.id) },
                            onOpenInNewWindow = { onOpenDocumentInNewWindow(doc) },
                            onToggleFavorite = { onToggleFavorite(doc) },
                            onToggleBiometric = { onToggleBiometric(doc) },
                            onRequestPasswordToggle = {
                                passwordTargetDoc = doc
                                passwordInput = ""
                            },
                            onPinToHome = { onPinToHome(doc) },
                            onPrint = { onPrint(doc) },
                            onDelete = { onDelete(doc) }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(start = 76.dp, end = 16.dp)
                        )
                    }
                }
            }
        }

        // Adobe-Style Floating Circular '+' FAB (Import / Scan / Create Blank PDF)
        FloatingActionButton(
            onClick = { showQuickAddSheet = true },
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("library_add_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Import, scan, or create PDF", modifier = Modifier.size(28.dp))
        }
    }

    if (showQuickAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQuickAddSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Add or create document", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                QuickAddOptionRow(
                    icon = Icons.Default.FolderOpen,
                    tint = Color(0xFF3B82F6),
                    title = "Import PDF, Word, Excel, EPUB",
                    subtitle = "Open files stored on your device",
                    testTag = "import_documents_button"
                ) {
                    showQuickAddSheet = false
                    onImportPicker()
                }
                QuickAddOptionRow(
                    icon = Icons.Default.DocumentScanner,
                    tint = Color(0xFFF59E0B),
                    title = "Scan document with camera",
                    subtitle = "Auto-crop & perspective correction",
                    testTag = "scan_document_button"
                ) {
                    showQuickAddSheet = false
                    onOpenScanner()
                }
                QuickAddOptionRow(
                    icon = Icons.AutoMirrored.Filled.NoteAdd,
                    tint = Color(0xFF22C55E),
                    title = "Create blank PDF",
                    subtitle = "Lined, grid, blank, or Cornell study sheets",
                    testTag = "create_blank_pdf_button"
                ) {
                    showQuickAddSheet = false
                    showCreateDialog = true
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateBlankPdfDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { title, pages, template, notes ->
                showCreateDialog = false
                onCreateBlankPdf(title, pages, template, notes)
            }
        )
    }

    passwordTargetDoc?.let { doc ->
        AlertDialog(
            onDismissRequest = { passwordTargetDoc = null },
            title = { Text(if (doc.isPasswordLocked) "Unlock AES-256 PDF" else "Lock PDF with AES-256") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (doc.isPasswordLocked) "Enter your password to decrypt \"${doc.title}\"."
                        else "Set a password (min 4 chars) to encrypt \"${doc.title}\" offline with AES-256-GCM."
                    )
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val pw = passwordInput
                    passwordTargetDoc = null
                    if (doc.isPasswordLocked) onUnlockPassword(doc, pw) else onLockPassword(doc, pw)
                }) {
                    Text(if (doc.isPasswordLocked) "Unlock" else "Encrypt")
                }
            },
            dismissButton = {
                TextButton(onClick = { passwordTargetDoc = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun QuickAddOptionRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth().testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(tint.copy(alpha = 0.16f))
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CleanDocumentListRow(
    doc: DocumentEntity,
    thumbnail: Bitmap?,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpenInNewWindow: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleBiometric: () -> Unit,
    onRequestPasswordToggle: () -> Unit,
    onPinToHome: () -> Unit,
    onPrint: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val format = DocFormat.entries.firstOrNull { it.name == doc.format } ?: DocFormat.PDF
    val badgeColor = when (format) {
        DocFormat.PDF -> Color(0xFFEF4444)
        DocFormat.DOCX -> Color(0xFF3B82F6)
        DocFormat.XLSX -> Color(0xFF22C55E)
        DocFormat.PPTX -> Color(0xFFF59E0B)
        DocFormat.EPUB -> Color(0xFF8B5CF6)
        DocFormat.TXT -> Color(0xFF94A3B8)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("doc_item_${doc.id}")
    ) {
        // Real PDF Thumbnail Preview Box
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = if (thumbnail != null && !isSelected) Color.White else badgeColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.size(width = 44.dp, height = 56.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                if (isSelected) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                } else if (doc.isPasswordLocked) {
                    Icon(Icons.Default.Lock, contentDescription = "Encrypted", tint = badgeColor, modifier = Modifier.size(20.dp))
                } else if (thumbnail != null) {
                    Image(
                        bitmap = thumbnail.asImageBitmap(),
                        contentDescription = "Preview of ${doc.title}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        if (format == DocFormat.PDF) Icons.Default.PictureAsPdf else Icons.Default.Description,
                        contentDescription = format.displayLabel,
                        tint = badgeColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        Spacer(Modifier.width(16.dp))

        val progress = ((doc.currentPage + 1).toFloat() / doc.pageCount.coerceAtLeast(1)).coerceIn(0f, 1f)
        val percentDone = (progress * 100).toInt()

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = doc.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (doc.isBiometricLocked) {
                    Spacer(Modifier.width(5.dp))
                    Icon(
                        Icons.Default.Fingerprint,
                        contentDescription = "Biometric locked",
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            Text(
                text = "${format.displayLabel} • ${doc.pageCount} pg • ${formatFileSize(doc.fileSizeBytes)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = badgeColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Text(
                    text = "p.${doc.currentPage + 1}/${doc.pageCount} • $percentDone%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (doc.isFavorite) {
            Icon(
                Icons.Default.Star,
                contentDescription = "Starred",
                tint = Color(0xFFF5B700),
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(2.dp))
        }

        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = "Document actions", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                DropdownMenuItem(
                    text = { Text("Open in new window") },
                    leadingIcon = { Icon(Icons.Default.OpenInNew, null) },
                    onClick = { menuExpanded = false; onOpenInNewWindow() }
                )
                DropdownMenuItem(
                    text = { Text(if (doc.isFavorite) "Remove from Starred" else "Add to Starred") },
                    leadingIcon = { Icon(if (doc.isFavorite) Icons.Default.Star else Icons.Default.StarBorder, null) },
                    onClick = { menuExpanded = false; onToggleFavorite() }
                )
                DropdownMenuItem(
                    text = { Text(if (doc.isPasswordLocked) "Unlock AES-256" else "Set Password (AES-256)") },
                    leadingIcon = { Icon(if (doc.isPasswordLocked) Icons.Default.LockOpen else Icons.Default.Lock, null) },
                    onClick = { menuExpanded = false; onRequestPasswordToggle() }
                )
                DropdownMenuItem(
                    text = { Text(if (doc.isBiometricLocked) "Disable Biometric Lock" else "Biometric Lock") },
                    leadingIcon = { Icon(Icons.Default.Fingerprint, null) },
                    onClick = { menuExpanded = false; onToggleBiometric() }
                )
                DropdownMenuItem(
                    text = { Text("Pin to Home Screen") },
                    leadingIcon = { Icon(Icons.Default.AddToHomeScreen, null) },
                    onClick = { menuExpanded = false; onPinToHome() }
                )
                DropdownMenuItem(
                    text = { Text("Print") },
                    leadingIcon = { Icon(Icons.Default.Print, null) },
                    onClick = { menuExpanded = false; onPrint() }
                )
                DropdownMenuItem(
                    text = { Text("Delete") },
                    leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) },
                    onClick = { menuExpanded = false; onDelete() }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DocumentGridCard(
    doc: DocumentEntity,
    thumbnail: Bitmap?,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val format = DocFormat.entries.firstOrNull { it.name == doc.format } ?: DocFormat.PDF
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (thumbnail != null) Color.White else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (thumbnail != null && !doc.isPasswordLocked) {
                    Image(
                        bitmap = thumbnail.asImageBitmap(),
                        contentDescription = doc.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        if (doc.isPasswordLocked) Icons.Default.Lock else Icons.Default.PictureAsPdf,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(30.dp)
                ) {
                    Icon(
                        if (doc.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = "Starred",
                        tint = if (doc.isFavorite) Color(0xFFF5B700) else Color.Gray,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                doc.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )
            Spacer(Modifier.height(4.dp))
            val progress = ((doc.currentPage + 1).toFloat() / doc.pageCount.coerceAtLeast(1)).coerceIn(0f, 1f)
            val percentDone = (progress * 100).toInt()
            Text(
                "${format.displayLabel} • p.${doc.currentPage + 1}/${doc.pageCount} • $percentDone%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(Modifier.height(5.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = Color(0xFF3B82F6),
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

@Composable
fun CreateBlankPdfDialog(
    onDismiss: () -> Unit,
    onCreate: (String, Int, BlankPageTemplate, String) -> Unit
) {
    var title by remember { mutableStateOf("Study Notes") }
    var pageCountStr by remember { mutableStateOf("3") }
    var template by remember { mutableStateOf(BlankPageTemplate.LINED) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Blank PDF") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Document Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pageCountStr,
                    onValueChange = { pageCountStr = it.filter { c -> c.isDigit() } },
                    label = { Text("Number of Pages (1–50)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Page Template", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(BlankPageTemplate.entries) { t ->
                        FilterChip(
                            selected = template == t,
                            onClick = { template = t },
                            label = { Text(t.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Opening Text / Devanagari Unicode (optional)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onCreate(title.ifBlank { "Untitled PDF" }, (pageCountStr.toIntOrNull() ?: 3).coerceIn(1, 50), template, notes)
            }) {
                Text("Create PDF")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

fun formatFileSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return "${kb.toInt()} KB"
    return String.format("%.1f MB", kb / 1024.0)
}
