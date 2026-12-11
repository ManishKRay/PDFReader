package com.example.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ChromeReaderMode
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Abc
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DocumentEntity
import com.example.data.PdfColorFilterMode
import com.example.data.PdfScrollMode
import com.example.data.UserSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderViewSettingsSheet(
    settings: UserSettings,
    isReflowMode: Boolean,
    isFullScreen: Boolean,
    onSelectScrollMode: (PdfScrollMode) -> Unit,
    onToggleReflow: () -> Unit,
    onSelectColorFilter: (PdfColorFilterMode) -> Unit,
    onSetWarmth: (Float) -> Unit,
    onToggleKindleMode: (Boolean) -> Unit,
    onToggleTapToTurn: (Boolean) -> Unit,
    onToggleFullScreen: () -> Unit,
    onToggleAutoCrop: (Boolean) -> Unit,
    onToggleContrast: (Boolean) -> Unit,
    onBack: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onBack ?: onDismiss, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Spacer(Modifier.width(4.dp))
                Text("View settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(4.dp))

            ViewSettingModeRow(
                icon = Icons.Default.ViewAgenda,
                label = "Continuous",
                selected = !isReflowMode && settings.pdfScrollMode == PdfScrollMode.VERTICAL_CONTINUOUS,
                tag = "view_mode_continuous",
                onClick = {
                    if (isReflowMode) onToggleReflow()
                    onSelectScrollMode(PdfScrollMode.VERTICAL_CONTINUOUS)
                }
            )
            ViewSettingModeRow(
                icon = Icons.Default.Description,
                label = "Single page",
                selected = !isReflowMode && settings.pdfScrollMode == PdfScrollMode.SINGLE_PAGE,
                tag = "view_mode_single",
                onClick = {
                    if (isReflowMode) onToggleReflow()
                    onSelectScrollMode(PdfScrollMode.SINGLE_PAGE)
                }
            )
            ViewSettingModeRow(
                icon = Icons.AutoMirrored.Filled.ChromeReaderMode,
                label = "Reading Mode",
                selected = isReflowMode,
                tag = "view_mode_reflow",
                onClick = { if (!isReflowMode) onToggleReflow() }
            )
            ViewSettingModeRow(
                icon = Icons.Default.SwapHoriz,
                label = "Horizontal swipe",
                selected = !isReflowMode && settings.pdfScrollMode == PdfScrollMode.HORIZONTAL_SWIPE,
                tag = "view_mode_horizontal",
                onClick = {
                    if (isReflowMode) onToggleReflow()
                    onSelectScrollMode(PdfScrollMode.HORIZONTAL_SWIPE)
                }
            )
            ViewSettingModeRow(
                icon = Icons.AutoMirrored.Filled.MenuBook,
                label = "Double-page book",
                selected = !isReflowMode && settings.pdfScrollMode == PdfScrollMode.BOOK_SPREAD,
                tag = "view_mode_book",
                onClick = {
                    if (isReflowMode) onToggleReflow()
                    onSelectScrollMode(PdfScrollMode.BOOK_SPREAD)
                }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            // Night Mode Toggle Row matching Screenshot 10
            val isNightOn = settings.pdfColorFilter == PdfColorFilterMode.AMOLED_NIGHT
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Default.NightsStay, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(16.dp))
                Text("Night Mode", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(
                    checked = isNightOn,
                    onCheckedChange = { checked ->
                        onSelectColorFilter(if (checked) PdfColorFilterMode.AMOLED_NIGHT else PdfColorFilterMode.NONE)
                    },
                    modifier = Modifier.testTag("view_settings_night_mode_switch")
                )
            }

            // Eye-Comfort Color Filter Cards: Original, Warm Sepia, AMOLED Night
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ColorFilterCardButton(
                    label = "Original",
                    previewBg = Color(0xFFFFFFFF),
                    previewInk = Color(0xFF1A1A1A),
                    selected = settings.pdfColorFilter == PdfColorFilterMode.NONE,
                    modifier = Modifier.weight(1f).testTag("color_filter_none"),
                    onClick = { onSelectColorFilter(PdfColorFilterMode.NONE) }
                )
                ColorFilterCardButton(
                    label = "Warm Paper",
                    previewBg = Color(0xFFF4ECD8),
                    previewInk = Color(0xFF2C2C2C),
                    selected = settings.pdfColorFilter == PdfColorFilterMode.SEPIA,
                    modifier = Modifier.weight(1f).testTag("color_filter_sepia"),
                    onClick = { onSelectColorFilter(PdfColorFilterMode.SEPIA) }
                )
                ColorFilterCardButton(
                    label = "AMOLED Night",
                    previewBg = Color(0xFF000000),
                    previewInk = Color(0xFFE2D6C0),
                    selected = settings.pdfColorFilter == PdfColorFilterMode.AMOLED_NIGHT,
                    modifier = Modifier.weight(1f).testTag("color_filter_amoled"),
                    onClick = { onSelectColorFilter(PdfColorFilterMode.AMOLED_NIGHT) }
                )
            }

            if (settings.pdfColorFilter != PdfColorFilterMode.NONE) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Warmth",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(10.dp))
                    Slider(
                        value = settings.nightWarmth,
                        onValueChange = onSetWarmth,
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "${(settings.nightWarmth * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.width(36.dp),
                        textAlign = TextAlign.End
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

            // Dedicated Kindle Mode Toggle (Warm Paper #F4ECD8 + Margin Auto-Crop + Tap-to-Turn 25%/75%)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (settings.kindleModeEnabled) Color(0xFFF4ECD8).copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(
                    1.dp,
                    if (settings.kindleModeEnabled) Color(0xFFD99B52) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = if (settings.kindleModeEnabled) Color(0xFFD99B52) else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Kindle Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Warm paper (#F4ECD8), edge-to-edge crop & tap-to-turn (long-press word for vocabulary)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = settings.kindleModeEnabled,
                        onCheckedChange = onToggleKindleMode,
                        modifier = Modifier.testTag("view_settings_kindle_mode_switch")
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.TouchApp, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Tap-to-Turn Pages", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Left 25% previous • Right 75% next",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = settings.tapToTurnEnabled,
                    onCheckedChange = onToggleTapToTurn,
                    modifier = Modifier.testTag("view_settings_tap_to_turn_switch")
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Fullscreen, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Text("Full-Screen Mode", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(checked = isFullScreen, onCheckedChange = { onToggleFullScreen() })
            }
        }
    }
}

@Composable
private fun ViewSettingModeRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val tint = if (selected) Color(0xFF4C8BF5) else MaterialTheme.colorScheme.onSurface
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp, horizontal = 6.dp)
            .testTag(tag)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(Icons.Default.Check, contentDescription = "Selected", tint = tint, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun ColorFilterCardButton(
    label: String,
    previewBg: Color,
    previewInk: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = previewBg,
        border = BorderStroke(
            width = if (selected) 2.5.dp else 1.dp,
            color = if (selected) Color(0xFF4C8BF5) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
        ) {
            Text(
                "Aa",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = previewInk
            )
            Spacer(Modifier.height(2.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = previewInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderOptionsBottomSheet(
    doc: DocumentEntity,
    annotationsCount: Int,
    isAutoScrolling: Boolean,
    driveSyncBadgeText: String = "",
    onToggleFavorite: () -> Unit,
    onPrint: () -> Unit,
    onOpenViewSettings: () -> Unit,
    onOpenPages: () -> Unit,
    onToggleFullScreen: () -> Unit,
    onOpenVocabulary: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenComments: () -> Unit,
    onAddBookmark: () -> Unit,
    onOpenEditPdf: () -> Unit,
    onOpenExportAs: () -> Unit,
    onCompressPdf: () -> Unit,
    onCombineFiles: () -> Unit,
    onSetPassword: () -> Unit,
    onSetAsDefaultViewer: () -> Unit,
    onOpenNewWindow: () -> Unit,
    onTranslateWholePdf: () -> Unit,
    onToggleAutoScroll: () -> Unit,
    onRunOcr: () -> Unit,
    onFlattenPdf: () -> Unit,
    onReadAloud: () -> Unit,
    onAskAi: () -> Unit,
    onCreateStudyGuide: () -> Unit,
    onGeneratePodcast: () -> Unit,
    onSaveCopy: () -> Unit,
    onSaveToGoogleDrive: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDriveBacked = doc.driveFileId.isNotBlank()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            doc.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val kb = (doc.fileSizeBytes / 1024).coerceAtLeast(1)
                        val sizeStr = if (kb >= 1024) String.format("%.1f MB", kb / 1024f) else "$kb KB"
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "${doc.format} • ${doc.pageCount} pages • $sizeStr",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isDriveBacked) {
                                Icon(
                                    Icons.Default.CloudDone,
                                    contentDescription = "Google Drive synced",
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    driveSyncBadgeText.ifBlank { "Drive Sync" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF10B981),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                    IconButton(onClick = { onDismiss(); onPrint() }) {
                        Icon(Icons.Default.Print, contentDescription = "Print")
                    }
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            if (doc.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "Starred",
                            tint = if (doc.isFavorite) Color(0xFFF5B700) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            }

            item {
                // Navigation & View (matches screenshot)
                SheetActionRow(Icons.Default.AutoStories, "View settings", hasChevron = true, tag = "menu_view_settings") { onDismiss(); onOpenViewSettings() }
                SheetActionRow(Icons.Default.GridView, "Pages", hasChevron = true, tag = "menu_pages") { onDismiss(); onOpenPages() }
                SheetActionRow(Icons.Default.Bookmarks, "Bookmarks", hasChevron = true, tag = "menu_bookmarks") { onDismiss(); onOpenBookmarks() }
                SheetActionRow(Icons.Default.ChatBubbleOutline, "Comment List ($annotationsCount)", hasChevron = true, tag = "menu_comments") { onDismiss(); onOpenComments() }
                SheetActionRow(Icons.Default.BookmarkAdd, "Add bookmark", tag = "menu_add_bookmark") { onDismiss(); onAddBookmark() }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                // PDF Edit & Tools (matches screenshot)
                SheetActionRow(Icons.Default.Edit, "Edit PDF", tag = "menu_edit_pdf") { onDismiss(); onOpenEditPdf() }
                SheetActionRow(Icons.Default.FileDownload, "Export as...", tag = "menu_export_as") { onDismiss(); onOpenExportAs() }
                SheetActionRow(Icons.Default.Compress, "Compress PDF", tag = "menu_compress_pdf") { onDismiss(); onCompressPdf() }
                SheetActionRow(Icons.Default.MergeType, "Combine files", tag = "menu_combine_files") { onDismiss(); onCombineFiles() }
                SheetActionRow(Icons.Default.Lock, "Set password", tag = "menu_set_password") { onDismiss(); onSetPassword() }
                SheetActionRow(Icons.Default.Translate, "Translate whole PDF", tag = "menu_translate_pdf") { onDismiss(); onTranslateWholePdf() }
                SheetActionRow(Icons.Default.DocumentScanner, "Recognize text (OCR)", tag = "menu_ocr") { onDismiss(); onRunOcr() }
                SheetActionRow(Icons.Default.Fullscreen, "Full-Screen View", tag = "menu_fullscreen") { onDismiss(); onToggleFullScreen() }
                SheetActionRow(Icons.Default.Abc, "Vocabulary Vault", hasChevron = true, tag = "menu_vocab") { onDismiss(); onOpenVocabulary() }
                SheetActionRow(Icons.Default.OpenInNew, "Open another PDF window", tag = "menu_new_window") { onDismiss(); onOpenNewWindow() }
                SheetActionRow(Icons.Default.SwapVert, if (isAutoScrolling) "Stop Auto-Scroll" else "Hands-Free Auto-Scroll", tag = "menu_autoscroll") { onDismiss(); onToggleAutoScroll() }
                SheetActionRow(Icons.Default.Layers, "Flatten PDF", tag = "menu_flatten") { onDismiss(); onFlattenPdf() }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                // Default Viewer, AI & Cloud Save (matches screenshot)
                SheetActionRow(Icons.Default.PictureAsPdf, "Set as default viewer", tag = "menu_default_viewer") { onDismiss(); onSetAsDefaultViewer() }
                SheetActionRow(Icons.Default.MenuBook, "Create a Study guide", tag = "menu_study_guide") { onDismiss(); onCreateStudyGuide() }
                SheetActionRow(Icons.Default.Headphones, "Read aloud", tag = "menu_read_aloud") { onDismiss(); onReadAloud() }
                SheetActionRow(Icons.Default.AutoAwesome, "Ask AI Assistant", tag = "menu_ask_ai") { onDismiss(); onAskAi() }
                SheetActionRow(Icons.Default.Podcasts, "Generate podcast", tag = "menu_podcast") { onDismiss(); onGeneratePodcast() }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                SheetActionRow(Icons.Default.ContentCopy, "Save a copy", tag = "menu_save_copy") { onDismiss(); onSaveCopy() }
                SheetActionRow(
                    icon = if (isDriveBacked) Icons.Default.CloudDone else Icons.Default.CloudUpload,
                    label = if (isDriveBacked) "Sync with Google Drive now" else "Save to Google Drive",
                    iconTint = if (isDriveBacked) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurface,
                    tag = "menu_save_drive"
                ) { onDismiss(); onSaveToGoogleDrive() }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderPagesGridSheet(
    totalPages: Int,
    currentPage: Int,
    pageBitmaps: Map<Int, Bitmap>,
    onRequestPageBitmap: (Int) -> Unit,
    onSelectPage: (Int) -> Unit,
    onOpenGoToPageDialog: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Pages ($totalPages)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { onDismiss(); onOpenGoToPageDialog() },
                    modifier = Modifier.testTag("pages_sheet_goto_btn")
                ) {
                    Text("Go to page")
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
            ) {
                items((0 until totalPages.coerceAtLeast(1)).toList(), key = { it }) { pageIdx ->
                    val bmp = pageBitmaps[pageIdx]
                    LaunchedEffect(pageIdx) {
                        if (bmp == null) onRequestPageBitmap(pageIdx)
                    }
                    val isCurrent = pageIdx == currentPage
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectPage(pageIdx); onDismiss() }
                            .padding(2.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.72f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White)
                                .border(
                                    width = if (isCurrent) 2.5.dp else 1.dp,
                                    color = if (isCurrent) Color(0xFF4C8BF5) else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(6.dp)
                                )
                        ) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Page ${pageIdx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    "${pageIdx + 1}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFF6B7280)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${pageIdx + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                            color = if (isCurrent) Color(0xFF4C8BF5) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderExportAsSheet(
    docTitle: String,
    onExportWord: () -> Unit,
    onExportText: () -> Unit,
    onExportHighlights: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text("Export \"$docTitle\" as…", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(10.dp))
            SheetActionRow(Icons.Default.Description, "Word document (.docx)", tag = "export_as_docx") { onDismiss(); onExportWord() }
            SheetActionRow(Icons.Default.Summarize, "Plain text (.txt)", tag = "export_as_txt") { onDismiss(); onExportText() }
            SheetActionRow(Icons.Default.ChatBubbleOutline, "Highlights & Notes (.txt)", tag = "export_as_highlights") { onDismiss(); onExportHighlights() }
        }
    }
}

@Composable
internal fun ReaderCombineFilesDialog(
    activeDoc: DocumentEntity,
    allDocuments: List<DocumentEntity>,
    onConfirmCombine: (List<Long>, String) -> Unit,
    onDismiss: () -> Unit
) {
    val candidates = remember(allDocuments, activeDoc.id) {
        allDocuments.filter { it.id != activeDoc.id && it.format == "PDF" && !it.isPasswordLocked }
    }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var outputTitle by remember { mutableStateOf("${activeDoc.title}_Combined") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Combine with \"${activeDoc.title}\"", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = outputTitle,
                    onValueChange = { outputTitle = it },
                    label = { Text("Combined PDF name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (candidates.isEmpty()) {
                    Text(
                        "Add another PDF to your library to combine files.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                        items(candidates, key = { it.id }) { doc ->
                            val checked = doc.id in selectedIds
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedIds = if (checked) selectedIds - doc.id else selectedIds + doc.id
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        selectedIds = if (checked) selectedIds - doc.id else selectedIds + doc.id
                                    }
                                )
                                Text(
                                    doc.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedIds.isNotEmpty() && outputTitle.isNotBlank(),
                onClick = {
                    onConfirmCombine(listOf(activeDoc.id) + selectedIds.toList(), outputTitle.trim())
                    onDismiss()
                }
            ) {
                Text("Combine")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
internal fun ReaderSetPasswordDialog(
    docTitle: String,
    onConfirmPassword: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Set PDF password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Encrypt \"$docTitle\" with AES-256 password protection.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = password.length >= 4,
                onClick = {
                    onConfirmPassword(password)
                    onDismiss()
                }
            ) {
                Text("Lock PDF")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    hasChevron: Boolean = false,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    tag: String = "",
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .let { if (tag.isNotBlank()) it.testTag(tag) else it }
            .padding(vertical = 12.dp, horizontal = 4.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(21.dp), tint = iconTint)
        Spacer(Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (hasChevron) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private data class ColoredToolTile(
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderMoreToolsSheet(
    onOpenAiAssistant: () -> Unit,
    onOpenSummary: () -> Unit,
    onTranslateWholePdf: () -> Unit,
    onOpenStudyGuide: () -> Unit,
    onOpenMindMap: () -> Unit,
    onOpenQuiz: () -> Unit,
    onGeneratePodcast: () -> Unit,
    onReadAloud: () -> Unit,
    onEditPdf: () -> Unit,
    onRunOcr: () -> Unit,
    onOpenNewWindow: () -> Unit,
    onOpenViewSettings: () -> Unit,
    onOpenVocabulary: () -> Unit,
    onToggleFullScreen: () -> Unit,
    onDismiss: () -> Unit
) {
    val tiles = listOf(
        ColoredToolTile("Vocabulary", Icons.Default.Abc, Color(0xFF10B981)) { onDismiss(); onOpenVocabulary() },
        ColoredToolTile("Full Screen", Icons.Default.Fullscreen, Color(0xFF6366F1)) { onDismiss(); onToggleFullScreen() },
        ColoredToolTile("Read Aloud", Icons.Default.Headphones, Color(0xFF3B82F6)) { onDismiss(); onReadAloud() },
        ColoredToolTile("Translate", Icons.Default.Translate, Color(0xFF38BDF8)) { onDismiss(); onTranslateWholePdf() },
        ColoredToolTile("AI Assistant", Icons.Default.AutoAwesome, Color(0xFF7B8CFF)) { onDismiss(); onOpenAiAssistant() },
        ColoredToolTile("Summary", Icons.Default.Summarize, Color(0xFF5D9BFF)) { onDismiss(); onOpenSummary() },
        ColoredToolTile("Study Guide", Icons.Default.MenuBook, Color(0xFFE5738F)) { onDismiss(); onOpenStudyGuide() },
        ColoredToolTile("Mind Map", Icons.Default.AccountTree, Color(0xFFA3E635)) { onDismiss(); onOpenMindMap() },
        ColoredToolTile("Create Quiz", Icons.Default.Quiz, Color(0xFF34D399)) { onDismiss(); onOpenQuiz() },
        ColoredToolTile("Podcast", Icons.Default.Podcasts, Color(0xFFA78BFA)) { onDismiss(); onGeneratePodcast() },
        ColoredToolTile("Edit PDF", Icons.Default.Edit, Color(0xFFEC4899)) { onDismiss(); onEditPdf() },
        ColoredToolTile("OCR Text", Icons.Default.DocumentScanner, Color(0xFF22C55E)) { onDismiss(); onRunOcr() },
        ColoredToolTile("Split Window", Icons.Default.OpenInNew, Color(0xFFF59E0B)) { onDismiss(); onOpenNewWindow() },
        ColoredToolTile("View Mode", Icons.Default.AutoStories, Color(0xFF94A3B8)) { onDismiss(); onOpenViewSettings() }
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("More tools", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            tiles.chunked(4).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { tile ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = tile.onClick)
                                .padding(vertical = 4.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tile.tint.copy(alpha = 0.16f))
                            ) {
                                Icon(
                                    tile.icon,
                                    contentDescription = tile.label,
                                    tint = tile.tint,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                tile.label,
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    repeat(4 - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
