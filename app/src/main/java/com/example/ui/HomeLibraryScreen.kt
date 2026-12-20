package com.example.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.scrollBy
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import kotlin.math.abs
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.delay
import com.example.data.DocFormat
import com.example.data.DocumentEntity
import com.example.data.LinkedGoogleAccount
import com.example.data.UserSettings
import com.example.engine.BlankPageTemplate
import com.example.engine.DriveItem
import com.example.viewmodel.GoogleDriveUiState
import com.example.viewmodel.LibraryFilter

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeLibraryScreen(
    documents: List<DocumentEntity>,
    docThumbnails: Map<Long, Bitmap>,
    searchQuery: String,
    activeFilter: LibraryFilter,
    selectedFolder: String?,
    activeFolderTab: String? = null,
    multiSelectIds: Set<Long>,
    settings: UserSettings,
    driveState: GoogleDriveUiState,
    onRequestThumbnail: (DocumentEntity) -> Unit,
    onSearchChange: (String) -> Unit,
    onFilterChange: (LibraryFilter) -> Unit,
    onSelectFolder: (String?) -> Unit,
    onSelectFolderTab: (String) -> Unit = {},
    onAddFolderTabFromStorage: () -> Unit = {},
    onToggleFolderTab: (String) -> Unit = {},
    onRemoveFolderTab: (String) -> Unit = {},
    onToggleGridView: (Boolean) -> Unit,
    onOpenDocument: (DocumentEntity) -> Unit,
    onOpenDocumentInNewWindow: (DocumentEntity) -> Unit,
    onToggleMultiSelect: (Long) -> Unit,
    onClearMultiSelect: () -> Unit,
    onOpenSelectedInWindows: () -> Unit,
    onImportPicker: () -> Unit,
    onPickDeviceFolder: () -> Unit,
    onConnectGoogleDrive: () -> Unit,
    onAddGoogleAccount: () -> Unit = onConnectGoogleDrive,
    onSwitchGoogleAccount: (String) -> Unit = {},
    onRemoveGoogleAccount: (String) -> Unit = {},
    onDisconnectGoogleDrive: () -> Unit,
    onOpenDriveFolder: (String, String) -> Unit,
    onDriveBreadcrumbClick: (Int) -> Unit,
    onRefreshDriveFolder: () -> Unit,
    onOpenDriveFile: (DriveItem) -> Unit,
    onSyncDriveFolder: (String, String) -> Unit,
    onUploadDocumentToDrive: (DocumentEntity) -> Unit = {},
    onUploadDevicePdfToDrive: () -> Unit = {},
    onTogglePinFolder: (String) -> Unit,
    onToggleStarFolder: (String) -> Unit = {},
    onReorderFolders: (List<String>) -> Unit = {},
    onTogglePinDocument: (DocumentEntity) -> Unit = {},
    onAddFolderHomeShortcut: (String) -> Unit,
    onRemoveFolder: (String) -> Unit,
    onResyncDriveFolder: (String) -> Unit,
    isSyncedDriveFolder: (String) -> Boolean,
    onToggleFavorite: (DocumentEntity) -> Unit,
    onRemoveFromRecent: (DocumentEntity) -> Unit,
    onLockPassword: (DocumentEntity, String) -> Unit,
    onUnlockPassword: (DocumentEntity, String) -> Unit,
    onPinToHome: (DocumentEntity) -> Unit,
    onPrint: (DocumentEntity) -> Unit,
    onDelete: (DocumentEntity) -> Unit,
    allDocuments: List<DocumentEntity> = documents,
    onPickImagesToPdf: () -> Unit = onImportPicker,
    voiceSearchQuery: String = "",
    onConsumeVoiceSearch: () -> Unit = {},
    onLaunchVoiceSearch: () -> Unit = {}
) {
    var showQuickAddSheet by remember { mutableStateOf(false) }
    var showOpenFileScreen by remember { mutableStateOf(false) }
    var openFileSubScreen by remember { mutableStateOf<String?>(null) } // "device" | "recent"
    var showSearchBar by remember { mutableStateOf(searchQuery.isNotEmpty()) }
    var passwordTargetDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var passwordInput by remember { mutableStateOf("") }
    var folderToRemove by remember { mutableStateOf<String?>(null) }
    var folderTabToRemove by remember { mutableStateOf<String?>(null) }

    val folderCounts = remember(documents) {
        documents.groupingBy { it.folderName }.eachCount()
    }
    val folderOrderIndex = remember(settings.folderOrder) {
        settings.folderOrder.withIndex().associate { it.value to it.index }
    }
    val folders = remember(
        folderCounts,
        settings.pinnedFolders,
        settings.starredFolders,
        settings.folderTabs,
        folderOrderIndex,
        searchQuery
    ) {
        val q = searchQuery.trim().lowercase()
        (folderCounts.keys + settings.pinnedFolders + settings.starredFolders + settings.folderTabs)
            .distinct()
            .filter { q.isEmpty() || it.lowercase().contains(q) }
            .sortedWith(
                compareBy<String> { folderOrderIndex[it] ?: Int.MAX_VALUE }
                    .thenByDescending { it in settings.pinnedFolders }
                    .thenByDescending { it in settings.starredFolders }
                    .thenBy { it.lowercase() }
            )
    }

    val pinnedFoldersList = remember(settings.pinnedFolders, searchQuery, folderOrderIndex) {
        val q = searchQuery.trim().lowercase()
        settings.pinnedFolders
            .filter { q.isEmpty() || it.lowercase().contains(q) }
            .sortedWith(
                compareBy<String> { folderOrderIndex[it] ?: Int.MAX_VALUE }
                    .thenBy { it.lowercase() }
            )
    }
    val starredFoldersList = remember(settings.starredFolders, searchQuery, folderOrderIndex) {
        val q = searchQuery.trim().lowercase()
        settings.starredFolders
            .filter { q.isEmpty() || it.lowercase().contains(q) }
            .sortedWith(
                compareBy<String> { folderOrderIndex[it] ?: Int.MAX_VALUE }
                    .thenBy { it.lowercase() }
            )
    }

    val displayedDocs = remember(documents, activeFilter, selectedFolder, activeFolderTab, settings.pinnedDocumentIds) {
        when (activeFilter) {
            LibraryFilter.RECENT -> documents.filter { it.lastOpenedAt > 0L }.sortedByDescending { it.lastOpenedAt }
            LibraryFilter.FAVORITES -> documents.filter { it.isFavorite }
            LibraryFilter.PINNED -> documents.filter { it.id.toString() in settings.pinnedDocumentIds }
            LibraryFilter.ALL -> documents.filter { it.lastOpenedAt > 0L }.sortedByDescending { it.lastOpenedAt }
            LibraryFilter.FOLDERS -> if (selectedFolder == null) emptyList() else documents.filter { it.folderName == selectedFolder }
            LibraryFilter.CUSTOM_FOLDER_TAB -> if (activeFolderTab.isNullOrBlank()) emptyList() else documents.filter { it.folderName == activeFolderTab }
            LibraryFilter.DRIVE -> emptyList()
        }
    }

    val coreTabs = listOf(
        LibraryFilter.RECENT to "Recent",
        LibraryFilter.FOLDERS to "Folders",
        LibraryFilter.FAVORITES to "Starred",
        LibraryFilter.PINNED to "Pin"
    )

    val effectiveTab = if (activeFilter == LibraryFilter.ALL) LibraryFilter.RECENT else activeFilter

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

            // Clean Underlined Top Tabs (Recent | Folders | Starred | Pin | Custom Folder Tabs... | Drive | +)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 4.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    items(coreTabs) { (filter, label) ->
                        val selected = effectiveTab == filter
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { onFilterChange(filter) }
                                .padding(vertical = 6.dp)
                                .testTag("filter_chip_${filter.name.lowercase()}")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                            )
                        }
                    }

                    // User-added Custom Folder Tabs from storage (supports unlimited tabs)
                    items(settings.folderTabs, key = { "folder_tab_$it" }) { tabFolder ->
                        val selected = effectiveTab == LibraryFilter.CUSTOM_FOLDER_TAB && activeFolderTab == tabFolder
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .combinedClickable(
                                    onClick = { onSelectFolderTab(tabFolder) },
                                    onLongClick = { folderTabToRemove = tabFolder }
                                )
                                .padding(vertical = 6.dp)
                                .testTag("custom_folder_tab_$tabFolder")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = tabFolder,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                            )
                        }
                    }

                    // Drive Tab
                    item(key = "drive_tab") {
                        val selected = effectiveTab == LibraryFilter.DRIVE
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { onFilterChange(LibraryFilter.DRIVE) }
                                .padding(vertical = 6.dp)
                                .testTag("filter_chip_drive")
                        ) {
                            Text(
                                text = "Drive",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                            )
                        }
                    }

                    // Quick "+ Tab" button right in the top bar to add a folder tab from storage
                    item(key = "add_folder_tab_btn") {
                        Surface(
                            onClick = onAddFolderTabFromStorage,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .padding(bottom = 6.dp)
                                .testTag("add_folder_tab_from_storage_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "Add Folder Tab From Storage",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Tab",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                if (effectiveTab != LibraryFilter.DRIVE) {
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
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            AnimatedVisibility(visible = showSearchBar && effectiveTab != LibraryFilter.DRIVE) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("library_search_input"),
                    placeholder = { Text("Search PDFs & folders…") },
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

            // Pinned Folders quick-access strip right on Recent
            if (effectiveTab == LibraryFilter.RECENT && pinnedFoldersList.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(pinnedFoldersList) { folder ->
                        val isDrive = isSyncedDriveFolder(folder)
                        val count = folderCounts[folder] ?: 0
                        AssistChip(
                            onClick = {
                                onFilterChange(LibraryFilter.FOLDERS)
                                onSelectFolder(folder)
                            },
                            label = {
                                Text(
                                    text = if (count > 0) "$folder ($count)" else folder,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isDrive) Icons.Default.CloudDone else Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("pinned_folder_chip_$folder")
                        )
                    }
                }
            }

            when (effectiveTab) {
                LibraryFilter.DRIVE -> {
                    GoogleDriveBrowserPane(
                        driveState = driveState,
                        linkedAccounts = settings.linkedGoogleAccounts,
                        localDocuments = documents,
                        onConnect = onConnectGoogleDrive,
                        onAddAccount = onAddGoogleAccount,
                        onSwitchAccount = onSwitchGoogleAccount,
                        onRemoveAccount = onRemoveGoogleAccount,
                        onDisconnect = onDisconnectGoogleDrive,
                        onOpenFolder = onOpenDriveFolder,
                        onBreadcrumbClick = onDriveBreadcrumbClick,
                        onRefresh = onRefreshDriveFolder,
                        onOpenFile = onOpenDriveFile,
                        onSyncFolder = onSyncDriveFolder,
                        onUploadDocument = onUploadDocumentToDrive,
                        onUploadDevicePdf = onUploadDevicePdfToDrive,
                        modifier = Modifier.weight(1f)
                    )
                }

                LibraryFilter.FOLDERS -> {
                    if (selectedFolder == null) {
                        FoldersDirectoryPane(
                            folders = folders,
                            folderCounts = folderCounts,
                            pinnedFolders = settings.pinnedFolders,
                            starredFolders = settings.starredFolders,
                            folderTabs = settings.folderTabs,
                            isSyncedDriveFolder = isSyncedDriveFolder,
                            onOpenFolder = { onSelectFolder(it) },
                            onAddDeviceFolder = onPickDeviceFolder,
                            onAddFolderTabFromStorage = onAddFolderTabFromStorage,
                            onSyncGoogleFolderClick = {
                                onFilterChange(LibraryFilter.DRIVE)
                                if (!driveState.isConnected) onConnectGoogleDrive()
                            },
                            onTogglePinFolder = onTogglePinFolder,
                            onToggleStarFolder = onToggleStarFolder,
                            onToggleFolderTab = onToggleFolderTab,
                            onAddFolderShortcut = onAddFolderHomeShortcut,
                            onRemoveFolder = { folderToRemove = it },
                            onResyncDriveFolder = onResyncDriveFolder,
                            dragEnabled = searchQuery.isBlank(),
                            onReorderFolders = onReorderFolders,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        val isPinned = selectedFolder in settings.pinnedFolders
                        val isStarred = selectedFolder in settings.starredFolders
                        val isTab = selectedFolder in settings.folderTabs
                        val isDrive = isSyncedDriveFolder(selectedFolder)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                IconButton(
                                    onClick = { onSelectFolder(null) },
                                    modifier = Modifier.testTag("folder_back_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "All folders")
                                }
                                Icon(
                                    if (isDrive) Icons.Default.CloudDone else Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = selectedFolder,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onToggleStarFolder(selectedFolder) },
                                    modifier = Modifier.testTag("folder_star_button")
                                ) {
                                    Icon(
                                        if (isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = if (isStarred) "Unstar folder" else "Star folder",
                                        tint = if (isStarred) Color(0xFFF5B700) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onTogglePinFolder(selectedFolder) },
                                    modifier = Modifier.testTag("folder_pin_button")
                                ) {
                                    Icon(
                                        Icons.Default.PushPin,
                                        contentDescription = if (isPinned) "Unpin folder" else "Pin folder",
                                        tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                var headerMenuExpanded by remember { mutableStateOf(false) }
                                Box {
                                    IconButton(
                                        onClick = { headerMenuExpanded = true },
                                        modifier = Modifier.testTag("folder_header_more_button")
                                    ) {
                                        Icon(Icons.Default.MoreVert, contentDescription = "Folder actions")
                                    }
                                    DropdownMenu(
                                        expanded = headerMenuExpanded,
                                        onDismissRequest = { headerMenuExpanded = false },
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(if (isTab) "Remove From Tabs" else "Add As Tab") },
                                            leadingIcon = { Icon(if (isTab) Icons.Default.Close else Icons.Default.Add, null) },
                                            onClick = {
                                                headerMenuExpanded = false
                                                onToggleFolderTab(selectedFolder)
                                            }
                                        )
                                        if (isDrive) {
                                            DropdownMenuItem(
                                                text = { Text("Sync Folder") },
                                                leadingIcon = { Icon(Icons.Default.Sync, null) },
                                                onClick = {
                                                    headerMenuExpanded = false
                                                    onResyncDriveFolder(selectedFolder)
                                                }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text("Add Desktop Shortcut") },
                                            leadingIcon = { Icon(Icons.Default.AddToHomeScreen, null) },
                                            onClick = {
                                                headerMenuExpanded = false
                                                onAddFolderHomeShortcut(selectedFolder)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Remove Folder") },
                                            leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) },
                                            onClick = {
                                                headerMenuExpanded = false
                                                folderToRemove = selectedFolder
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        DocumentCollectionContent(
                            displayedDocs = displayedDocs,
                            docThumbnails = docThumbnails,
                            multiSelectIds = multiSelectIds,
                            pinnedDocumentIds = settings.pinnedDocumentIds,
                            gridViewEnabled = settings.gridViewEnabled,
                            onRequestThumbnail = onRequestThumbnail,
                            onOpenDocument = { doc ->
                                if (multiSelectIds.isNotEmpty()) onToggleMultiSelect(doc.id)
                                else if (doc.isPasswordLocked) {
                                    passwordTargetDoc = doc
                                    passwordInput = ""
                                } else onOpenDocument(doc)
                            },
                            onLongClickDocument = { onToggleMultiSelect(it.id) },
                            onOpenDocumentInNewWindow = onOpenDocumentInNewWindow,
                            onToggleFavorite = onToggleFavorite,
                            onTogglePinDocument = onTogglePinDocument,
                            onRemoveFromRecent = onRemoveFromRecent,
                            onRequestPasswordToggle = { doc ->
                                passwordTargetDoc = doc
                                passwordInput = ""
                            },
                            onPinToHome = onPinToHome,
                            onUploadToDrive = onUploadDocumentToDrive,
                            onPrint = onPrint,
                            onDelete = onDelete,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                LibraryFilter.CUSTOM_FOLDER_TAB -> {
                    val tabFolder = activeFolderTab.orEmpty()
                    val isPinned = tabFolder in settings.pinnedFolders
                    val isStarred = tabFolder in settings.starredFolders
                    val isDrive = isSyncedDriveFolder(tabFolder)
                    val count = displayedDocs.size
                    if (tabFolder.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    if (isDrive) Icons.Default.CloudDone else Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tabFolder,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$count ${if (count == 1) "file" else "files"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onToggleStarFolder(tabFolder) }) {
                                    Icon(
                                        if (isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = if (isStarred) "Unstar folder" else "Star folder",
                                        tint = if (isStarred) Color(0xFFF5B700) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onTogglePinFolder(tabFolder) }) {
                                    Icon(
                                        Icons.Default.PushPin,
                                        contentDescription = if (isPinned) "Unpin folder" else "Pin folder",
                                        tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { folderTabToRemove = tabFolder },
                                    modifier = Modifier.testTag("close_folder_tab_button")
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Remove Tab",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                    DocumentCollectionContent(
                        displayedDocs = displayedDocs,
                        docThumbnails = docThumbnails,
                        multiSelectIds = multiSelectIds,
                        pinnedDocumentIds = settings.pinnedDocumentIds,
                        gridViewEnabled = settings.gridViewEnabled,
                        emptyMessage = "No files in \"$tabFolder\"",
                        onRequestThumbnail = onRequestThumbnail,
                        onOpenDocument = { doc ->
                            if (multiSelectIds.isNotEmpty()) onToggleMultiSelect(doc.id)
                            else if (doc.isPasswordLocked) {
                                passwordTargetDoc = doc
                                passwordInput = ""
                            } else onOpenDocument(doc)
                        },
                        onLongClickDocument = { onToggleMultiSelect(it.id) },
                        onOpenDocumentInNewWindow = onOpenDocumentInNewWindow,
                        onToggleFavorite = onToggleFavorite,
                        onTogglePinDocument = onTogglePinDocument,
                        onRemoveFromRecent = onRemoveFromRecent,
                        onRequestPasswordToggle = { doc ->
                            passwordTargetDoc = doc
                            passwordInput = ""
                        },
                        onPinToHome = onPinToHome,
                        onUploadToDrive = onUploadDocumentToDrive,
                        onPrint = onPrint,
                        onDelete = onDelete,
                        modifier = Modifier.weight(1f)
                    )
                }

                LibraryFilter.FAVORITES -> {
                    DocumentCollectionContent(
                        displayedDocs = displayedDocs,
                        docThumbnails = docThumbnails,
                        multiSelectIds = multiSelectIds,
                        pinnedDocumentIds = settings.pinnedDocumentIds,
                        gridViewEnabled = settings.gridViewEnabled,
                        headerFolders = starredFoldersList,
                        headerFoldersTitle = "Starred Folders",
                        filesSectionTitle = if (starredFoldersList.isNotEmpty()) "Starred Files" else null,
                        emptyMessage = "No starred files or folders yet",
                        folderCounts = folderCounts,
                        pinnedFolders = settings.pinnedFolders,
                        starredFolders = settings.starredFolders,
                        isSyncedDriveFolder = isSyncedDriveFolder,
                        onOpenHeaderFolder = { folder ->
                            onFilterChange(LibraryFilter.FOLDERS)
                            onSelectFolder(folder)
                        },
                        onToggleHeaderFolderStar = onToggleStarFolder,
                        onToggleHeaderFolderPin = onTogglePinFolder,
                        onRequestThumbnail = onRequestThumbnail,
                        onOpenDocument = { doc ->
                            if (multiSelectIds.isNotEmpty()) onToggleMultiSelect(doc.id)
                            else if (doc.isPasswordLocked) {
                                passwordTargetDoc = doc
                                passwordInput = ""
                            } else onOpenDocument(doc)
                        },
                        onLongClickDocument = { onToggleMultiSelect(it.id) },
                        onOpenDocumentInNewWindow = onOpenDocumentInNewWindow,
                        onToggleFavorite = onToggleFavorite,
                        onTogglePinDocument = onTogglePinDocument,
                        onRemoveFromRecent = onRemoveFromRecent,
                        onRequestPasswordToggle = { doc ->
                            passwordTargetDoc = doc
                            passwordInput = ""
                        },
                        onPinToHome = onPinToHome,
                        onUploadToDrive = onUploadDocumentToDrive,
                        onPrint = onPrint,
                        onDelete = onDelete,
                        modifier = Modifier.weight(1f)
                    )
                }

                LibraryFilter.PINNED -> {
                    DocumentCollectionContent(
                        displayedDocs = displayedDocs,
                        docThumbnails = docThumbnails,
                        multiSelectIds = multiSelectIds,
                        pinnedDocumentIds = settings.pinnedDocumentIds,
                        gridViewEnabled = settings.gridViewEnabled,
                        headerFolders = pinnedFoldersList,
                        headerFoldersTitle = "Pinned Folders",
                        filesSectionTitle = if (pinnedFoldersList.isNotEmpty()) "Pinned Files" else null,
                        emptyMessage = "No pinned files or folders yet",
                        folderCounts = folderCounts,
                        pinnedFolders = settings.pinnedFolders,
                        starredFolders = settings.starredFolders,
                        isSyncedDriveFolder = isSyncedDriveFolder,
                        onOpenHeaderFolder = { folder ->
                            onFilterChange(LibraryFilter.FOLDERS)
                            onSelectFolder(folder)
                        },
                        onToggleHeaderFolderStar = onToggleStarFolder,
                        onToggleHeaderFolderPin = onTogglePinFolder,
                        onRequestThumbnail = onRequestThumbnail,
                        onOpenDocument = { doc ->
                            if (multiSelectIds.isNotEmpty()) onToggleMultiSelect(doc.id)
                            else if (doc.isPasswordLocked) {
                                passwordTargetDoc = doc
                                passwordInput = ""
                            } else onOpenDocument(doc)
                        },
                        onLongClickDocument = { onToggleMultiSelect(it.id) },
                        onOpenDocumentInNewWindow = onOpenDocumentInNewWindow,
                        onToggleFavorite = onToggleFavorite,
                        onTogglePinDocument = onTogglePinDocument,
                        onRemoveFromRecent = onRemoveFromRecent,
                        onRequestPasswordToggle = { doc ->
                            passwordTargetDoc = doc
                            passwordInput = ""
                        },
                        onPinToHome = onPinToHome,
                        onUploadToDrive = onUploadDocumentToDrive,
                        onPrint = onPrint,
                        onDelete = onDelete,
                        modifier = Modifier.weight(1f)
                    )
                }

                else -> {
                    DocumentCollectionContent(
                        displayedDocs = displayedDocs,
                        docThumbnails = docThumbnails,
                        multiSelectIds = multiSelectIds,
                        pinnedDocumentIds = settings.pinnedDocumentIds,
                        gridViewEnabled = settings.gridViewEnabled,
                        onRequestThumbnail = onRequestThumbnail,
                        onOpenDocument = { doc ->
                            if (multiSelectIds.isNotEmpty()) onToggleMultiSelect(doc.id)
                            else if (doc.isPasswordLocked) {
                                passwordTargetDoc = doc
                                passwordInput = ""
                            } else onOpenDocument(doc)
                        },
                        onLongClickDocument = { onToggleMultiSelect(it.id) },
                        onOpenDocumentInNewWindow = onOpenDocumentInNewWindow,
                        onToggleFavorite = onToggleFavorite,
                        onTogglePinDocument = onTogglePinDocument,
                        onRemoveFromRecent = onRemoveFromRecent,
                        onRequestPasswordToggle = { doc ->
                            passwordTargetDoc = doc
                            passwordInput = ""
                        },
                        onPinToHome = onPinToHome,
                        onUploadToDrive = onUploadDocumentToDrive,
                        onPrint = onPrint,
                        onDelete = onDelete,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Clean Circular '+' FAB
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
            Icon(Icons.Default.Add, contentDescription = "Add document or folder", modifier = Modifier.size(28.dp))
        }
    }

    if (showQuickAddSheet) {
        FolioBottomSheet(
            onDismissRequest = { showQuickAddSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickAddOptionRow(
                    icon = Icons.Default.Description,
                    tint = MaterialTheme.colorScheme.onSurface,
                    title = "Open file",
                    testTag = "quick_add_open_file_button"
                ) {
                    showQuickAddSheet = false
                    openFileSubScreen = null
                    showOpenFileScreen = true
                }
                QuickAddOptionRow(
                    icon = Icons.Default.FolderOpen,
                    tint = Color(0xFF3B82F6),
                    title = "Add folder tab from storage",
                    testTag = "add_folder_tab_storage_sheet_button"
                ) {
                    showQuickAddSheet = false
                    onAddFolderTabFromStorage()
                }
                QuickAddOptionRow(
                    icon = Icons.Default.CreateNewFolder,
                    tint = Color(0xFFF59E0B),
                    title = "Add folder from device",
                    testTag = "add_device_folder_button"
                ) {
                    showQuickAddSheet = false
                    onPickDeviceFolder()
                }
                QuickAddOptionRow(
                    icon = Icons.Default.Cloud,
                    tint = Color(0xFF10B981),
                    title = "Sync Google Drive folder",
                    testTag = "sync_google_drive_folder_button"
                ) {
                    showQuickAddSheet = false
                    onFilterChange(LibraryFilter.DRIVE)
                    if (!driveState.isConnected) onConnectGoogleDrive()
                }
            }
        }
    }

    if (showOpenFileScreen) {
        when (openFileSubScreen) {
            "device" -> OnThisDeviceFilesScreen(
                title = "On this device",
                sectionHeader = "ON THIS DEVICE",
                documents = allDocuments,
                voiceSearchQuery = voiceSearchQuery,
                onConsumeVoiceSearch = onConsumeVoiceSearch,
                onLaunchVoiceSearch = onLaunchVoiceSearch,
                onBack = { openFileSubScreen = null },
                onOpenDocument = { doc ->
                    showOpenFileScreen = false
                    openFileSubScreen = null
                    onOpenDocument(doc)
                }
            )
            "recent" -> OnThisDeviceFilesScreen(
                title = "Recent",
                sectionHeader = "RECENT FILES",
                documents = allDocuments.filter { it.lastOpenedAt > 0L },
                voiceSearchQuery = voiceSearchQuery,
                onConsumeVoiceSearch = onConsumeVoiceSearch,
                onLaunchVoiceSearch = onLaunchVoiceSearch,
                onBack = { openFileSubScreen = null },
                onOpenDocument = { doc ->
                    showOpenFileScreen = false
                    openFileSubScreen = null
                    onOpenDocument(doc)
                }
            )
            else -> OpenFilePickerScreen(
                documents = allDocuments,
                isDriveConnected = driveState.isConnected,
                voiceSearchQuery = voiceSearchQuery,
                onConsumeVoiceSearch = onConsumeVoiceSearch,
                onLaunchVoiceSearch = onLaunchVoiceSearch,
                onBack = { showOpenFileScreen = false },
                onOpenOnThisDevice = { openFileSubScreen = "device" },
                onOpenRecent = { openFileSubScreen = "recent" },
                onOpenPhotos = {
                    showOpenFileScreen = false
                    onPickImagesToPdf()
                },
                onOpenGoogleDrive = {
                    showOpenFileScreen = false
                    onFilterChange(LibraryFilter.DRIVE)
                    if (!driveState.isConnected) onConnectGoogleDrive()
                },
                onBrowseMoreFiles = {
                    showOpenFileScreen = false
                    onImportPicker()
                },
                onOpenDocument = { doc ->
                    showOpenFileScreen = false
                    onOpenDocument(doc)
                }
            )
        }
    }

    passwordTargetDoc?.let { doc ->
        FolioAlertDialog(
            onDismissRequest = { passwordTargetDoc = null },
            title = { Text(if (doc.isPasswordLocked) "Unlock PDF" else "Lock PDF") },
            text = {
                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = { passwordInput = it },
                    label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = FolioDialogInputShape,
                    colors = folioDialogTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                FolioDialogConfirmButton(
                    text = if (doc.isPasswordLocked) "Unlock" else "Encrypt",
                    enabled = passwordInput.isNotBlank(),
                    onClick = {
                        val pw = passwordInput
                        passwordTargetDoc = null
                        if (doc.isPasswordLocked) onUnlockPassword(doc, pw) else onLockPassword(doc, pw)
                    }
                )
            },
            dismissButton = {
                FolioDialogCancelButton(onClick = { passwordTargetDoc = null })
            }
        )
    }

    folderToRemove?.let { targetFolder ->
        FolioAlertDialog(
            onDismissRequest = { folderToRemove = null },
            title = { Text("Remove Folder?") },
            text = {
                Text(
                    "Remove \"$targetFolder\" from FolioPDF?",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                FolioDialogConfirmButton(
                    text = "Remove",
                    isDestructive = true,
                    onClick = {
                        folderToRemove = null
                        onRemoveFolder(targetFolder)
                    },
                    modifier = Modifier.testTag("confirm_remove_folder_button")
                )
            },
            dismissButton = {
                FolioDialogCancelButton(onClick = { folderToRemove = null })
            }
        )
    }

    folderTabToRemove?.let { tabName ->
        FolioAlertDialog(
            onDismissRequest = { folderTabToRemove = null },
            title = { Text("Remove Tab?") },
            text = {
                Text(
                    "Remove \"$tabName\" from top tabs? Your files remain in Folders.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                FolioDialogConfirmButton(
                    text = "Remove Tab",
                    isDestructive = true,
                    onClick = {
                        folderTabToRemove = null
                        onRemoveFolderTab(tabName)
                    },
                    modifier = Modifier.testTag("confirm_remove_folder_tab_button")
                )
            },
            dismissButton = {
                FolioDialogCancelButton(onClick = { folderTabToRemove = null })
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FoldersDirectoryPane(
    folders: List<String>,
    folderCounts: Map<String, Int>,
    pinnedFolders: Set<String>,
    starredFolders: Set<String> = emptySet(),
    folderTabs: List<String> = emptyList(),
    isSyncedDriveFolder: (String) -> Boolean,
    onOpenFolder: (String) -> Unit,
    onAddDeviceFolder: () -> Unit,
    onAddFolderTabFromStorage: () -> Unit = {},
    onSyncGoogleFolderClick: () -> Unit,
    onTogglePinFolder: (String) -> Unit,
    onToggleStarFolder: (String) -> Unit = {},
    onToggleFolderTab: (String) -> Unit = {},
    onAddFolderShortcut: (String) -> Unit,
    onRemoveFolder: (String) -> Unit,
    onResyncDriveFolder: (String) -> Unit,
    dragEnabled: Boolean = true,
    onReorderFolders: (List<String>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val handleZonePx = with(density) { 58.dp.toPx() }
    val autoScrollEdgePx = with(density) { 68.dp.toPx() }

    var localFolders by remember { mutableStateOf(folders) }
    var draggingFolder by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var autoScrollSpeed by remember { mutableFloatStateOf(0f) }

    val latestOnReorder by rememberUpdatedState(onReorderFolders)
    val latestDragEnabled by rememberUpdatedState(dragEnabled && localFolders.size > 1)

    LaunchedEffect(folders) {
        if (draggingFolder == null) {
            localFolders = folders
        }
    }

    LaunchedEffect(draggingFolder, autoScrollSpeed) {
        if (draggingFolder == null || autoScrollSpeed == 0f) return@LaunchedEffect
        while (draggingFolder != null && autoScrollSpeed != 0f) {
            listState.scrollBy(autoScrollSpeed)
            delay(16L)
        }
    }

    LazyColumn(
        state = listState,
        userScrollEnabled = draggingFolder == null,
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!latestDragEnabled) return@awaitEachGesture

                    val hitItem = listState.layoutInfo.visibleItemsInfo.firstOrNull { item ->
                        val key = item.key as? String
                        key != null &&
                            key.startsWith("folder_item:") &&
                            down.position.y >= item.offset &&
                            down.position.y <= item.offset + item.size
                    } ?: return@awaitEachGesture

                    val itemKey = hitItem.key as String
                    val folderName = itemKey.removePrefix("folder_item:")
                    val touchedHandleZone = down.position.x <= handleZonePx

                    val startChange = if (touchedHandleZone) {
                        awaitVerticalTouchSlopOrCancellation(down.id) { change, _ ->
                            change.consume()
                        } ?: return@awaitEachGesture
                    } else {
                        awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
                    }

                    val startInfo = listState.layoutInfo.visibleItemsInfo
                        .firstOrNull { it.key == itemKey } ?: return@awaitEachGesture
                    val grabOffsetInItem = startChange.position.y - startInfo.offset

                    draggingFolder = folderName
                    dragOffsetY = 0f
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)

                    var orderChanged = false
                    try {
                        drag(startChange.id) { change ->
                            change.consume()
                            val fingerY = change.position.y
                            val visibleItems = listState.layoutInfo.visibleItemsInfo
                            val curInfo = visibleItems.firstOrNull { it.key == itemKey }
                            if (curInfo != null) {
                                dragOffsetY = (fingerY - grabOffsetInItem) - curInfo.offset
                                val draggedCenterY = fingerY - grabOffsetInItem + curInfo.size / 2f

                                val viewportH = listState.layoutInfo.viewportSize.height.toFloat()
                                autoScrollSpeed = when {
                                    fingerY < autoScrollEdgePx -> -16f
                                    fingerY > viewportH - autoScrollEdgePx -> 16f
                                    else -> 0f
                                }

                                val curIdx = localFolders.indexOf(folderName)
                                if (curIdx >= 0) {
                                    val swapTarget = visibleItems.firstOrNull { item ->
                                        val k = item.key as? String
                                        if (k == null || !k.startsWith("folder_item:") || k == itemKey) {
                                            false
                                        } else {
                                            val targetFolder = k.removePrefix("folder_item:")
                                            val targetIdx = localFolders.indexOf(targetFolder)
                                            when {
                                                targetIdx > curIdx -> draggedCenterY > item.offset + item.size * 0.48f
                                                targetIdx in 0 until curIdx -> draggedCenterY < item.offset + item.size * 0.52f
                                                else -> false
                                            }
                                        }
                                    }
                                    if (swapTarget != null) {
                                        val targetFolder = (swapTarget.key as String).removePrefix("folder_item:")
                                        val targetIdx = localFolders.indexOf(targetFolder)
                                        if (targetIdx >= 0 && targetIdx != curIdx) {
                                            val updated = localFolders.toMutableList()
                                            val moved = updated.removeAt(curIdx)
                                            updated.add(targetIdx, moved)
                                            localFolders = updated
                                            orderChanged = true
                                            dragOffsetY = (fingerY - grabOffsetInItem) - swapTarget.offset
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                }
                            }
                        }
                    } finally {
                        val finalOrder = localFolders
                        draggingFolder = null
                        dragOffsetY = 0f
                        autoScrollSpeed = 0f
                        if (orderChanged) {
                            latestOnReorder(finalOrder)
                        }
                    }
                }
            },
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "folders_header_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onAddDeviceFolder,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("folders_tab_add_device_folder")
                    ) {
                        Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Folder", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = onAddFolderTabFromStorage,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("folders_tab_add_folder_tab")
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Folder Tab", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                OutlinedButton(
                    onClick = onSyncGoogleFolderClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folders_tab_sync_drive_folder")
                ) {
                    Icon(Icons.Default.Cloud, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Google Drive Sync", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (dragEnabled && localFolders.size > 1) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 2.dp, start = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DragHandle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Drag handle or hold any folder to rearrange",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        if (localFolders.isEmpty()) {
            item(key = "folders_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No folders yet", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(localFolders, key = { "folder_item:$it" }) { folder ->
                val isPinned = folder in pinnedFolders
                val isStarred = folder in starredFolders
                val isTab = folder in folderTabs
                val isDrive = isSyncedDriveFolder(folder)
                val count = folderCounts[folder] ?: 0
                val isDragging = draggingFolder == folder
                val dragScale by animateFloatAsState(
                    targetValue = if (isDragging) 1.025f else 1f,
                    label = "folderDragScale"
                )
                val dragElevation by animateDpAsState(
                    targetValue = if (isDragging) 10.dp else 0.dp,
                    label = "folderDragElevation"
                )
                var menuExpanded by remember { mutableStateOf(false) }

                Surface(
                    onClick = { if (draggingFolder == null) onOpenFolder(folder) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
                    shadowElevation = dragElevation,
                    border = BorderStroke(
                        width = if (isDragging) 1.5.dp else 1.dp,
                        color = when {
                            isDragging -> MaterialTheme.colorScheme.primary
                            isPinned -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (!isDragging) Modifier.animateItem() else Modifier)
                        .zIndex(if (isDragging) 10f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetY else 0f
                            scaleX = dragScale
                            scaleY = dragScale
                        }
                        .testTag("folder_row_$folder")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 8.dp, end = 10.dp, top = 10.dp, bottom = 10.dp)
                    ) {
                        if (dragEnabled && localFolders.size > 1) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(width = 32.dp, height = 40.dp)
                                    .testTag("folder_drag_handle_$folder")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DragHandle,
                                    contentDescription = "Drag to reorder $folder",
                                    tint = if (isDragging) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                        } else {
                            Spacer(Modifier.width(6.dp))
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    (if (isDrive) Color(0xFF10B981) else MaterialTheme.colorScheme.primary).copy(alpha = 0.14f)
                                )
                        ) {
                            Icon(
                                imageVector = if (isDrive) Icons.Default.CloudDone else Icons.Default.Folder,
                                contentDescription = null,
                                tint = if (isDrive) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = folder,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append("$count ${if (count == 1) "file" else "files"}")
                                    if (isTab) append(" • Tab")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onToggleStarFolder(folder) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                if (isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = if (isStarred) "Unstar folder" else "Star folder",
                                tint = if (isStarred) Color(0xFFF5B700) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { onTogglePinFolder(folder) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Default.PushPin,
                                contentDescription = if (isPinned) "Unpin folder" else "Pin folder",
                                tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("folder_menu_icon_$folder")
                            ) {
                                Icon(
                                    Icons.Default.MoreVert,
                                    contentDescription = "Folder actions",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (isTab) "Remove From Tabs" else "Add As Tab") },
                                    leadingIcon = { Icon(if (isTab) Icons.Default.Close else Icons.Default.Add, null) },
                                    onClick = {
                                        menuExpanded = false
                                        onToggleFolderTab(folder)
                                    }
                                )
                                if (isDrive) {
                                    DropdownMenuItem(
                                        text = { Text("Sync Folder") },
                                        leadingIcon = { Icon(Icons.Default.Sync, null) },
                                        onClick = {
                                            menuExpanded = false
                                            onResyncDriveFolder(folder)
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Add Desktop Shortcut") },
                                    leadingIcon = { Icon(Icons.Default.AddToHomeScreen, null) },
                                    onClick = {
                                        menuExpanded = false
                                        onAddFolderShortcut(folder)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Remove Folder") },
                                    leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) },
                                    onClick = {
                                        menuExpanded = false
                                        onRemoveFolder(folder)
                                    }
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
private fun GoogleDriveBrowserPane(
    driveState: GoogleDriveUiState,
    linkedAccounts: List<LinkedGoogleAccount>,
    localDocuments: List<DocumentEntity>,
    onConnect: () -> Unit,
    onAddAccount: () -> Unit,
    onSwitchAccount: (String) -> Unit,
    onRemoveAccount: (String) -> Unit,
    onDisconnect: () -> Unit,
    onOpenFolder: (String, String) -> Unit,
    onBreadcrumbClick: (Int) -> Unit,
    onRefresh: () -> Unit,
    onOpenFile: (DriveItem) -> Unit,
    onSyncFolder: (String, String) -> Unit,
    onUploadDocument: (DocumentEntity) -> Unit,
    onUploadDevicePdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAccountSwitcher by remember { mutableStateOf(false) }
    var showUploadPickerDialog by remember { mutableStateOf(false) }

    if (!driveState.isConnected) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(
                        Icons.Default.Cloud,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Text("Google Drive Backup", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "Sync & upload PDFs strictly inside Backup/FolioPDF only.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!driveState.errorMessage.isNullOrBlank()) {
                    val clipboardManager = LocalClipboardManager.current
                    val detectedSha1 = remember(driveState.errorMessage) {
                        Regex("([0-9A-Fa-f]{2}:){19}[0-9A-Fa-f]{2}")
                            .find(driveState.errorMessage)
                            ?.value
                            ?.uppercase()
                    }
                    var sha1Copied by remember(driveState.errorMessage) { mutableStateOf(false) }
                    Text(
                        text = driveState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    if (detectedSha1 != null) {
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(detectedSha1))
                                sha1Copied = true
                            },
                            modifier = Modifier.testTag("drive_copy_sha1_button")
                        ) {
                            Icon(
                                Icons.Default.ContentCopy,
                                contentDescription = "Copy SHA-1 fingerprint",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(if (sha1Copied) "Copied SHA-1" else "Copy SHA-1")
                        }
                    }
                }

                if (linkedAccounts.isNotEmpty()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Saved Google accounts (${linkedAccounts.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        linkedAccounts.forEach { acc ->
                            Surface(
                                onClick = { onSwitchAccount(acc.email) },
                                shape = FolioDialogInputShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    GoogleAccountAvatarBadge(email = acc.email, name = acc.displayName)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = acc.displayName.ifBlank { acc.email.substringBefore("@") },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = acc.email,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { onRemoveAccount(acc.email) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Remove account",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = if (linkedAccounts.isEmpty()) onConnect else onAddAccount,
                    shape = CircleShape,
                    modifier = Modifier.testTag("google_drive_signin_button")
                ) {
                    Icon(
                        if (linkedAccounts.isEmpty()) Icons.Default.Cloud else Icons.Default.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (linkedAccounts.isEmpty()) "Sign in with Google" else "Add another Google account")
                }
            }
        }
        return
    }

    val currentFolder = driveState.breadcrumbs.lastOrNull()
    val activeEmail = driveState.activeAccountEmail
    val activeDisplay = driveState.activeAccountName.ifBlank {
        linkedAccounts.firstOrNull { it.email.equals(activeEmail, ignoreCase = true) }?.displayName
            ?: activeEmail.substringBefore("@").ifBlank { "Google Account" }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Active Account Switcher Bar (supports unlimited multiple Google accounts!)
        Surface(
            onClick = { showAccountSwitcher = true },
            shape = FolioDialogInputShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("drive_account_switcher_bar")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                GoogleAccountAvatarBadge(email = activeEmail, name = activeDisplay)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = activeDisplay,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (linkedAccounts.size > 1) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "${linkedAccounts.size} accounts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    if (activeEmail.isNotBlank()) {
                        Text(
                            text = activeEmail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onAddAccount,
                    modifier = Modifier.size(36.dp).testTag("drive_add_another_account_btn")
                ) {
                    Icon(
                        Icons.Default.PersonAdd,
                        contentDescription = "Add Google account",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Icon(
                    Icons.Default.KeyboardArrowDown,
                    contentDescription = "Switch Google account",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Breadcrumbs + Refresh + Disconnect
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 4.dp)
        ) {
            LazyRow(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                itemsIndexed(driveState.breadcrumbs) { idx, crumb ->
                    if (idx > 0) {
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    TextButton(
                        onClick = { onBreadcrumbClick(idx) },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = crumb.name,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (idx == driveState.breadcrumbs.lastIndex) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
            IconButton(onClick = onRefresh, modifier = Modifier.testTag("drive_refresh_button")) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh Drive")
            }
            IconButton(onClick = onDisconnect, modifier = Modifier.testTag("drive_disconnect_button")) {
                Icon(Icons.Default.CloudOff, contentDescription = "Sign out Drive")
            }
        }

        if (showAccountSwitcher) {
            GoogleAccountSwitcherDialog(
                accounts = linkedAccounts,
                activeEmail = activeEmail,
                onSwitch = { email ->
                    showAccountSwitcher = false
                    onSwitchAccount(email)
                },
                onAddAccount = {
                    showAccountSwitcher = false
                    onAddAccount()
                },
                onRemoveAccount = onRemoveAccount,
                onDismiss = { showAccountSwitcher = false }
            )
        }

        // 1-Tap Sync Backup/FolioPDF & Upload PDF Action Row
        if (currentFolder != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Button(
                    enabled = !driveState.isSyncingFolder,
                    onClick = { onSyncFolder(currentFolder.id, currentFolder.name) },
                    shape = FolioDialogInputShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("drive_sync_current_folder_button")
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (driveState.isSyncingFolder) {
                            driveState.syncStatusText.ifBlank { "Syncing…" }
                        } else {
                            "Sync Folder"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    enabled = !driveState.isSyncingFolder,
                    onClick = { showUploadPickerDialog = true },
                    shape = FolioDialogInputShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("drive_upload_pdf_button")
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Upload PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (showUploadPickerDialog) {
            val pdfDocs = remember(localDocuments) {
                localDocuments.filter { it.format == DocFormat.PDF.name && !it.isPasswordLocked }
            }
            FolioAlertDialog(
                onDismissRequest = { showUploadPickerDialog = false },
                title = { Text("Upload to Backup/FolioPDF") },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                showUploadPickerDialog = false
                                onUploadDevicePdf()
                            },
                            shape = FolioDialogInputShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("drive_upload_from_device_btn")
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Choose PDF from device")
                        }
                        if (pdfDocs.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = "Or upload from your library",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                pdfDocs.forEach { doc ->
                                    Surface(
                                        onClick = {
                                            showUploadPickerDialog = false
                                            onUploadDocument(doc)
                                        },
                                        shape = FolioDialogInputShape,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.PictureAsPdf,
                                                contentDescription = null,
                                                tint = Color(0xFFEF4444),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = doc.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (doc.driveFileId.isNotBlank()) {
                                                Icon(
                                                    Icons.Default.CloudDone,
                                                    contentDescription = "Synced",
                                                    tint = Color(0xFF10B981),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    FolioDialogCancelButton(text = "Close", onClick = { showUploadPickerDialog = false })
                }
            )
        }

        if (driveState.isSyncingFolder) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            )
        }

        if (!driveState.errorMessage.isNullOrBlank()) {
            Text(
                text = driveState.errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        if (driveState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (driveState.items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No PDFs or folders here", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(driveState.items, key = { it.id }) { item ->
                    Surface(
                        onClick = {
                            if (item.isFolder) onOpenFolder(item.id, item.name)
                            else onOpenFile(item)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("drive_item_${item.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = if (item.isFolder) Icons.Default.Folder
                                else if (item.mimeType == "application/pdf") Icons.Default.PictureAsPdf
                                else Icons.Default.Description,
                                contentDescription = null,
                                tint = if (item.isFolder) Color(0xFFF59E0B) else Color(0xFFEF4444),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!item.isFolder && item.sizeBytes > 0L) {
                                    Text(
                                        text = formatFileSize(item.sizeBytes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (item.isFolder) {
                                IconButton(
                                    enabled = !driveState.isSyncingFolder,
                                    onClick = { onSyncFolder(item.id, item.name) },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Sync,
                                        contentDescription = "Sync ${item.name}",
                                        tint = MaterialTheme.colorScheme.primary,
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
}

@Composable
private fun DocumentCollectionContent(
    displayedDocs: List<DocumentEntity>,
    docThumbnails: Map<Long, Bitmap>,
    multiSelectIds: Set<Long>,
    pinnedDocumentIds: Set<String> = emptySet(),
    gridViewEnabled: Boolean,
    headerFolders: List<String> = emptyList(),
    headerFoldersTitle: String? = null,
    filesSectionTitle: String? = null,
    emptyMessage: String = "No documents",
    folderCounts: Map<String, Int> = emptyMap(),
    pinnedFolders: Set<String> = emptySet(),
    starredFolders: Set<String> = emptySet(),
    isSyncedDriveFolder: (String) -> Boolean = { false },
    onOpenHeaderFolder: (String) -> Unit = {},
    onToggleHeaderFolderStar: (String) -> Unit = {},
    onToggleHeaderFolderPin: (String) -> Unit = {},
    onRequestThumbnail: (DocumentEntity) -> Unit,
    onOpenDocument: (DocumentEntity) -> Unit,
    onLongClickDocument: (DocumentEntity) -> Unit,
    onOpenDocumentInNewWindow: (DocumentEntity) -> Unit,
    onToggleFavorite: (DocumentEntity) -> Unit,
    onTogglePinDocument: (DocumentEntity) -> Unit = {},
    onRemoveFromRecent: (DocumentEntity) -> Unit,
    onRequestPasswordToggle: (DocumentEntity) -> Unit,
    onPinToHome: (DocumentEntity) -> Unit,
    onUploadToDrive: (DocumentEntity) -> Unit = {},
    onPrint: (DocumentEntity) -> Unit,
    onDelete: (DocumentEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    if (displayedDocs.isEmpty() && headerFolders.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    Icons.AutoMirrored.Filled.LibraryBooks,
                    contentDescription = null,
                    modifier = Modifier.size(44.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(emptyMessage, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    } else if (gridViewEnabled) {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val columns = ((maxWidth.value - 32f) / 180f).toInt().coerceIn(2, 5)
            val rows = displayedDocs.chunked(columns)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (headerFolders.isNotEmpty()) {
                    if (!headerFoldersTitle.isNullOrBlank()) {
                        item(key = "header_folders_title_grid") {
                            Text(
                                text = headerFoldersTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    items(headerFolders, key = { "header_folder_grid_$it" }) { folder ->
                        QuickFolderCardRow(
                            folder = folder,
                            count = folderCounts[folder] ?: 0,
                            isDrive = isSyncedDriveFolder(folder),
                            isStarred = folder in starredFolders,
                            isPinned = folder in pinnedFolders,
                            onClick = { onOpenHeaderFolder(folder) },
                            onToggleStar = { onToggleHeaderFolderStar(folder) },
                            onTogglePin = { onToggleHeaderFolderPin(folder) }
                        )
                    }
                    if (displayedDocs.isNotEmpty() && !filesSectionTitle.isNullOrBlank()) {
                        item(key = "files_section_title_grid") {
                            Text(
                                text = filesSectionTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
                items(rows) { rowDocs ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowDocs.forEach { doc ->
                            LaunchedEffect(doc.id) { onRequestThumbnail(doc) }
                            DocumentGridCard(
                                doc = doc,
                                thumbnail = docThumbnails[doc.id],
                                isSelected = doc.id in multiSelectIds,
                                isPinned = doc.id.toString() in pinnedDocumentIds,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenDocument(doc) },
                                onLongClick = { onLongClickDocument(doc) },
                                onToggleFavorite = { onToggleFavorite(doc) }
                            )
                        }
                        repeat(columns - rowDocs.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp)
        ) {
            if (headerFolders.isNotEmpty()) {
                if (!headerFoldersTitle.isNullOrBlank()) {
                    item(key = "header_folders_title_list") {
                        Text(
                            text = headerFoldersTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
                items(headerFolders, key = { "header_folder_list_$it" }) { folder ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                        QuickFolderCardRow(
                            folder = folder,
                            count = folderCounts[folder] ?: 0,
                            isDrive = isSyncedDriveFolder(folder),
                            isStarred = folder in starredFolders,
                            isPinned = folder in pinnedFolders,
                            onClick = { onOpenHeaderFolder(folder) },
                            onToggleStar = { onToggleHeaderFolderStar(folder) },
                            onTogglePin = { onToggleHeaderFolderPin(folder) }
                        )
                    }
                }
                if (displayedDocs.isNotEmpty() && !filesSectionTitle.isNullOrBlank()) {
                    item(key = "files_section_title_list") {
                        Text(
                            text = filesSectionTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
                        )
                    }
                }
            }
            items(displayedDocs, key = { it.id }) { doc ->
                LaunchedEffect(doc.id) { onRequestThumbnail(doc) }
                CleanDocumentListRow(
                    doc = doc,
                    thumbnail = docThumbnails[doc.id],
                    isSelected = doc.id in multiSelectIds,
                    isPinned = doc.id.toString() in pinnedDocumentIds,
                    onClick = { onOpenDocument(doc) },
                    onLongClick = { onLongClickDocument(doc) },
                    onOpenInNewWindow = { onOpenDocumentInNewWindow(doc) },
                    onToggleFavorite = { onToggleFavorite(doc) },
                    onTogglePin = { onTogglePinDocument(doc) },
                    onRemoveFromRecent = { onRemoveFromRecent(doc) },
                    onRequestPasswordToggle = { onRequestPasswordToggle(doc) },
                    onPinToHome = { onPinToHome(doc) },
                    onUploadToDrive = { onUploadToDrive(doc) },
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

@Composable
private fun QuickFolderCardRow(
    folder: String,
    count: Int,
    isDrive: Boolean,
    isStarred: Boolean,
    isPinned: Boolean,
    onClick: () -> Unit,
    onToggleStar: () -> Unit,
    onTogglePin: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isPinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quick_folder_row_$folder")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        (if (isDrive) Color(0xFF10B981) else MaterialTheme.colorScheme.primary).copy(alpha = 0.14f)
                    )
            ) {
                Icon(
                    imageVector = if (isDrive) Icons.Default.CloudDone else Icons.Default.Folder,
                    contentDescription = null,
                    tint = if (isDrive) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = folder,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$count ${if (count == 1) "file" else "files"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onToggleStar, modifier = Modifier.size(36.dp)) {
                Icon(
                    if (isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = if (isStarred) "Unstar folder" else "Star folder",
                    tint = if (isStarred) Color(0xFFF5B700) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = onTogglePin, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Default.PushPin,
                    contentDescription = if (isPinned) "Unpin folder" else "Pin folder",
                    tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickAddOptionRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.16f))
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CleanDocumentListRow(
    doc: DocumentEntity,
    thumbnail: Bitmap?,
    isSelected: Boolean,
    isPinned: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpenInNewWindow: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePin: () -> Unit = {},
    onRemoveFromRecent: () -> Unit,
    onRequestPasswordToggle: () -> Unit,
    onPinToHome: () -> Unit,
    onUploadToDrive: () -> Unit = {},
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

        if (isPinned) {
            Icon(
                Icons.Default.PushPin,
                contentDescription = "Pinned",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(4.dp))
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
                    text = { Text("Open In New Window") },
                    leadingIcon = { Icon(Icons.Default.OpenInNew, null) },
                    onClick = { menuExpanded = false; onOpenInNewWindow() }
                )
                DropdownMenuItem(
                    text = { Text(if (doc.isFavorite) "Remove From Starred" else "Add To Starred") },
                    leadingIcon = { Icon(if (doc.isFavorite) Icons.Default.Star else Icons.Default.StarBorder, null) },
                    onClick = { menuExpanded = false; onToggleFavorite() }
                )
                DropdownMenuItem(
                    text = { Text(if (isPinned) "Unpin" else "Pin") },
                    leadingIcon = { Icon(Icons.Default.PushPin, null) },
                    onClick = { menuExpanded = false; onTogglePin() }
                )
                DropdownMenuItem(
                    text = { Text(if (doc.isPasswordLocked) "Unlock PDF" else "Set Password") },
                    leadingIcon = { Icon(if (doc.isPasswordLocked) Icons.Default.LockOpen else Icons.Default.Lock, null) },
                    onClick = { menuExpanded = false; onRequestPasswordToggle() }
                )
                DropdownMenuItem(
                    text = { Text("Add Desktop Shortcut") },
                    leadingIcon = { Icon(Icons.Default.AddToHomeScreen, null) },
                    onClick = { menuExpanded = false; onPinToHome() }
                )
                if (format == DocFormat.PDF) {
                    DropdownMenuItem(
                        text = { Text(if (doc.driveFileId.isNotBlank()) "Sync To Backup/FolioPDF" else "Upload To Backup/FolioPDF") },
                        leadingIcon = { Icon(if (doc.driveFileId.isNotBlank()) Icons.Default.CloudDone else Icons.Default.CloudUpload, null) },
                        onClick = { menuExpanded = false; onUploadToDrive() }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Print") },
                    leadingIcon = { Icon(Icons.Default.Print, null) },
                    onClick = { menuExpanded = false; onPrint() }
                )
                if (doc.lastOpenedAt > 0L) {
                    DropdownMenuItem(
                        text = { Text("Remove From Recent") },
                        leadingIcon = { Icon(Icons.Default.Close, null) },
                        onClick = { menuExpanded = false; onRemoveFromRecent() }
                    )
                }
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
    isPinned: Boolean = false,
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
                if (isPinned) {
                    Icon(
                        Icons.Default.PushPin,
                        contentDescription = "Pinned",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .size(16.dp)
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

    FolioAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Blank PDF") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Document Title") },
                    singleLine = true,
                    shape = FolioDialogInputShape,
                    colors = folioDialogTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pageCountStr,
                    onValueChange = { pageCountStr = it.filter { c -> c.isDigit() } },
                    label = { Text("Pages (1–50)") },
                    singleLine = true,
                    shape = FolioDialogInputShape,
                    colors = folioDialogTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Template", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    label = { Text("Opening Text (optional)") },
                    minLines = 2,
                    maxLines = 4,
                    shape = FolioDialogInputShape,
                    colors = folioDialogTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            FolioDialogConfirmButton(
                text = "Create",
                onClick = {
                    onCreate(title.ifBlank { "Untitled PDF" }, (pageCountStr.toIntOrNull() ?: 3).coerceIn(1, 50), template, notes)
                }
            )
        },
        dismissButton = {
            FolioDialogCancelButton(onClick = onDismiss)
        }
    )
}

fun formatFileSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return "${kb.toInt()} KB"
    return String.format("%.1f MB", kb / 1024.0)
}

private val GoogleAvatarPalette = listOf(
    Color(0xFF2563EB),
    Color(0xFF059669),
    Color(0xFFD97706),
    Color(0xFFDC2626),
    Color(0xFF7C3AED),
    Color(0xFF0891B2),
    Color(0xFFDB2777),
    Color(0xFF4F46E5)
)

@Composable
internal fun GoogleAccountAvatarBadge(
    email: String,
    name: String,
    modifier: Modifier = Modifier
) {
    val labelSource = name.trim().ifBlank { email.trim() }
    val initial = labelSource.firstOrNull()?.uppercaseChar()?.toString() ?: "G"
    val colorIndex = if (email.isNotBlank()) abs(email.lowercase().hashCode()) % GoogleAvatarPalette.size else 0
    val bgColor = GoogleAvatarPalette[colorIndex]
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(bgColor)
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

@Composable
internal fun GoogleAccountSwitcherDialog(
    accounts: List<LinkedGoogleAccount>,
    activeEmail: String,
    onSwitch: (String) -> Unit,
    onAddAccount: () -> Unit,
    onRemoveAccount: (String) -> Unit,
    onDismiss: () -> Unit
) {
    FolioAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Google Accounts (${accounts.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (accounts.isEmpty()) {
                    Text(
                        text = "No Google accounts linked yet. Tap Add Account to sign in.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    accounts.forEach { acc ->
                        val isActive = acc.email.equals(activeEmail, ignoreCase = true)
                        Surface(
                            onClick = { onSwitch(acc.email) },
                            shape = FolioDialogInputShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("switcher_account_${acc.email}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                GoogleAccountAvatarBadge(email = acc.email, name = acc.displayName)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = acc.displayName.ifBlank { acc.email.substringBefore("@") },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = acc.email,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isActive) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = "Active account",
                                        tint = Color(0xFF22C55E),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                }
                                IconButton(
                                    onClick = { onRemoveAccount(acc.email) },
                                    modifier = Modifier
                                        .size(34.dp)
                                        .testTag("switcher_remove_${acc.email}")
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Remove ${acc.email}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            FolioDialogConfirmButton(
                text = "Add Account",
                onClick = onAddAccount,
                modifier = Modifier.testTag("switcher_add_account_button")
            )
        },
        dismissButton = {
            FolioDialogCancelButton(
                text = "Close",
                onClick = onDismiss
            )
        }
    )
}
