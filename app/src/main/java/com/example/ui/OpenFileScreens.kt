package com.example.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DocFormat
import com.example.data.DocumentEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
internal fun OpenFilePickerScreen(
    documents: List<DocumentEntity>,
    isDriveConnected: Boolean,
    voiceSearchQuery: String,
    onConsumeVoiceSearch: () -> Unit,
    onLaunchVoiceSearch: () -> Unit,
    onBack: () -> Unit,
    onOpenOnThisDevice: () -> Unit,
    onOpenRecent: () -> Unit,
    onOpenPhotos: () -> Unit,
    onOpenGoogleDrive: () -> Unit,
    onBrowseMoreFiles: () -> Unit,
    onOpenDocument: (DocumentEntity) -> Unit
) {
    BackHandler(onBack = onBack)

    var searchQuery by remember { mutableStateOf("") }
    LaunchedEffect(voiceSearchQuery) {
        if (voiceSearchQuery.isNotBlank()) {
            searchQuery = voiceSearchQuery
            onConsumeVoiceSearch()
        }
    }

    val searchResults = remember(documents, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else documents.filter {
            it.title.lowercase().contains(q) ||
                it.folderName.lowercase().contains(q) ||
                it.format.lowercase().contains(q)
        }.sortedByDescending { maxOf(it.lastOpenedAt, it.createdAt) }
    }

    val bgColor = MaterialTheme.colorScheme.background
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxSize()
            .testTag("open_file_picker_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top back arrow bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("open_file_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // Large bold screen title
            Text(
                text = "Select a file to open",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )

            Spacer(Modifier.height(14.dp))

            // Pill search bar with white circular mic button
            OpenFileSearchPill(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onMicClick = onLaunchVoiceSearch,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(Modifier.height(14.dp))

            if (searchQuery.isNotBlank()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        SectionHeaderLabel(text = "SEARCH RESULTS")
                    }
                    if (searchResults.isEmpty()) {
                        item {
                            Text(
                                text = "No matching files found",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)
                            )
                        }
                    } else {
                        itemsIndexed(searchResults, key = { _, doc -> "search_${doc.id}" }) { idx, doc ->
                            DeviceFileRow(
                                document = doc,
                                onClick = { onOpenDocument(doc) }
                            )
                            if (idx < searchResults.lastIndex) {
                                HorizontalDivider(
                                    color = dividerColor,
                                    thickness = 0.7.dp,
                                    modifier = Modifier.padding(horizontal = 18.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        OpenFileSourceRow(
                            icon = Icons.Outlined.PhoneAndroid,
                            title = "On this device",
                            trailing = OpenFileTrailing.CHEVRON,
                            testTag = "open_file_on_this_device_row",
                            onClick = onOpenOnThisDevice
                        )
                        HorizontalDivider(color = dividerColor, thickness = 0.7.dp, modifier = Modifier.padding(horizontal = 18.dp))
                    }
                    item {
                        OpenFileSourceRow(
                            icon = Icons.Outlined.Schedule,
                            title = "Recent",
                            trailing = OpenFileTrailing.CHEVRON,
                            testTag = "open_file_recent_row",
                            onClick = onOpenRecent
                        )
                        HorizontalDivider(color = dividerColor, thickness = 0.7.dp, modifier = Modifier.padding(horizontal = 18.dp))
                    }
                    item {
                        OpenFileSourceRow(
                            icon = Icons.Outlined.Collections,
                            title = "Photos",
                            trailing = OpenFileTrailing.CHEVRON,
                            testTag = "open_file_photos_row",
                            onClick = onOpenPhotos
                        )
                        HorizontalDivider(color = dividerColor, thickness = 0.7.dp, modifier = Modifier.padding(horizontal = 18.dp))
                    }
                    item {
                        OpenFileSourceRow(
                            icon = Icons.Outlined.Cloud,
                            iconTint = Color(0xFF34A853),
                            title = "Google Drive",
                            subtitle = if (isDriveConnected) "Connected" else null,
                            trailing = if (isDriveConnected) OpenFileTrailing.CONNECTED else OpenFileTrailing.ADD,
                            testTag = "open_file_google_drive_row",
                            onClick = onOpenGoogleDrive
                        )
                        HorizontalDivider(color = dividerColor, thickness = 0.7.dp, modifier = Modifier.padding(horizontal = 18.dp))
                    }
                    item {
                        OpenFileSourceRow(
                            icon = Icons.Outlined.FolderOpen,
                            title = "Browse more files",
                            trailing = OpenFileTrailing.NONE,
                            testTag = "open_file_browse_more_row",
                            onClick = onBrowseMoreFiles
                        )
                        HorizontalDivider(color = dividerColor, thickness = 0.7.dp, modifier = Modifier.padding(horizontal = 18.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun OnThisDeviceFilesScreen(
    title: String,
    sectionHeader: String,
    documents: List<DocumentEntity>,
    voiceSearchQuery: String,
    onConsumeVoiceSearch: () -> Unit,
    onLaunchVoiceSearch: () -> Unit,
    onBack: () -> Unit,
    onOpenDocument: (DocumentEntity) -> Unit
) {
    BackHandler(onBack = onBack)

    var searchQuery by remember { mutableStateOf("") }
    LaunchedEffect(voiceSearchQuery) {
        if (voiceSearchQuery.isNotBlank()) {
            searchQuery = voiceSearchQuery
            onConsumeVoiceSearch()
        }
    }

    val filteredDocs = remember(documents, searchQuery) {
        val q = searchQuery.trim().lowercase()
        val list = if (q.isEmpty()) {
            documents
        } else {
            documents.filter {
                it.title.lowercase().contains(q) ||
                    it.folderName.lowercase().contains(q) ||
                    it.format.lowercase().contains(q)
            }
        }
        list.sortedByDescending { maxOf(it.lastOpenedAt, it.createdAt) }
    }

    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .testTag("on_this_device_files_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("on_this_device_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )

            Spacer(Modifier.height(14.dp))

            OpenFileSearchPill(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onMicClick = onLaunchVoiceSearch,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(Modifier.height(14.dp))

            HorizontalDivider(color = dividerColor, thickness = 0.7.dp)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                item {
                    SectionHeaderLabel(text = sectionHeader.uppercase(Locale.getDefault()))
                }
                if (filteredDocs.isEmpty()) {
                    item {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 48.dp)
                        ) {
                            Text(
                                text = if (searchQuery.isBlank()) "No documents found here yet." else "No files match \"$searchQuery\".",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    itemsIndexed(filteredDocs, key = { _, doc -> "device_${doc.id}" }) { idx, doc ->
                        DeviceFileRow(
                            document = doc,
                            onClick = { onOpenDocument(doc) }
                        )
                        if (idx < filteredDocs.lastIndex) {
                            HorizontalDivider(
                                color = dividerColor,
                                thickness = 0.7.dp,
                                modifier = Modifier.padding(start = 74.dp, end = 18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class OpenFileTrailing {
    CHEVRON,
    ADD,
    CONNECTED,
    NONE
}

@Composable
private fun OpenFileSearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 5.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier.weight(1f)
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search files",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {}),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_file_search_input")
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Surface(
                onClick = onMicClick,
                shape = CircleShape,
                color = Color.White,
                modifier = Modifier
                    .size(42.dp)
                    .testTag("open_file_mic_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Voice search",
                        tint = Color(0xFF141418),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OpenFileSourceRow(
    icon: ImageVector,
    title: String,
    trailing: OpenFileTrailing,
    testTag: String,
    subtitle: String? = null,
    iconTint: Color = MaterialTheme.colorScheme.onBackground,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 18.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(26.dp)
        )
        Spacer(Modifier.width(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
        when (trailing) {
            OpenFileTrailing.CHEVRON -> Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            OpenFileTrailing.ADD -> Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(24.dp)
            )
            OpenFileTrailing.CONNECTED -> Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Connected",
                tint = Color(0xFF10B981),
                modifier = Modifier.size(22.dp)
            )
            OpenFileTrailing.NONE -> Unit
        }
    }
}

@Composable
private fun SectionHeaderLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
    )
}

@Composable
private fun DeviceFileRow(
    document: DocumentEntity,
    onClick: () -> Unit
) {
    val format = DocFormat.entries.firstOrNull { it.name == document.format } ?: DocFormat.PDF
    val badgeColor = when (format) {
        DocFormat.PDF -> Color(0xFFD9261C)
        DocFormat.DOCX -> Color(0xFF2563EB)
        DocFormat.XLSX -> Color(0xFF16A34A)
        DocFormat.PPTX -> Color(0xFFEA580C)
        DocFormat.EPUB -> Color(0xFF7C3AED)
        DocFormat.TXT -> Color(0xFF475569)
    }
    val dateStr = remember(document.lastOpenedAt, document.createdAt) {
        formatFileTimestamp(maxOf(document.lastOpenedAt, document.createdAt))
    }
    val sizeStr = remember(document.fileSizeBytes) {
        formatFileSizeShort(document.fileSizeBytes)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 13.dp)
            .testTag("device_file_row_${document.id}")
    ) {
        // Rounded red PDF icon badge matching reference screenshot
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(badgeColor)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Description,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = format.name.take(3),
                    color = Color.White,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 9.sp
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = document.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${format.name} • $dateStr • $sizeStr",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatFileTimestamp(timestampMs: Long): String {
    if (timestampMs <= 0L) return "Saved"
    val nowCal = Calendar.getInstance()
    val targetCal = Calendar.getInstance().apply { timeInMillis = timestampMs }
    val sameYear = nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR)
    val dayDiff = nowCal.get(Calendar.DAY_OF_YEAR) - targetCal.get(Calendar.DAY_OF_YEAR)
    return when {
        sameYear && dayDiff == 0 -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestampMs))
        sameYear && dayDiff == 1 -> "Yesterday"
        else -> SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(timestampMs))
    }
}

private fun formatFileSizeShort(bytes: Long): String {
    if (bytes <= 0L) return "PDF"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.1f MB", mb)
}
