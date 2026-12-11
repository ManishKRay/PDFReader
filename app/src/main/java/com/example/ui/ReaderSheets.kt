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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.OpenInNew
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
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Crop, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Text("Margin Auto-Crop", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(checked = settings.autoCropMargins, onCheckedChange = onToggleAutoCrop)
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Contrast, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Text("Scanned Contrast Booster", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(checked = settings.contrastBooster, onCheckedChange = onToggleContrast)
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
    onToggleFavorite: () -> Unit,
    onPrint: () -> Unit,
    onOpenViewSettings: () -> Unit,
    onToggleFullScreen: () -> Unit,
    onOpenVocabulary: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenComments: () -> Unit,
    onAddBookmark: () -> Unit,
    onOpenEditPdf: () -> Unit,
    onOpenNewWindow: () -> Unit,
    onTranslateWholePdf: () -> Unit,
    onToggleAutoScroll: () -> Unit,
    onRunOcr: () -> Unit,
    onFlattenPdf: () -> Unit,
    onReadAloud: () -> Unit,
    onAskAi: () -> Unit,
    onCreateStudyGuide: () -> Unit,
    onGeneratePodcast: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp)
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
                        Text(
                            "${doc.format} • ${doc.pageCount} pages • $sizeStr",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                SheetActionRow(Icons.Default.AutoStories, "View & Kindle settings", hasChevron = true) { onDismiss(); onOpenViewSettings() }
                SheetActionRow(Icons.Default.Fullscreen, "Full-Screen View") { onDismiss(); onToggleFullScreen() }
                SheetActionRow(Icons.Default.Abc, "Vocabulary Vault", hasChevron = true) { onDismiss(); onOpenVocabulary() }
                SheetActionRow(Icons.Default.Bookmarks, "Bookmarks & TOC", hasChevron = true) { onDismiss(); onOpenBookmarks() }
                SheetActionRow(Icons.Default.ChatBubbleOutline, "Comment List ($annotationsCount)", hasChevron = true) { onDismiss(); onOpenComments() }
                SheetActionRow(Icons.Default.BookmarkAdd, "Add bookmark") { onDismiss(); onAddBookmark() }
                SheetActionRow(Icons.Default.Edit, "Edit PDF") { onDismiss(); onOpenEditPdf() }
                SheetActionRow(Icons.Default.OpenInNew, "Open another PDF window") { onDismiss(); onOpenNewWindow() }
                SheetActionRow(Icons.Default.Translate, "Translate whole PDF") { onDismiss(); onTranslateWholePdf() }
                SheetActionRow(Icons.Default.DocumentScanner, "Recognize text (OCR)") { onDismiss(); onRunOcr() }
                SheetActionRow(Icons.Default.SwapVert, if (isAutoScrolling) "Stop Auto-Scroll" else "Hands-Free Auto-Scroll") { onDismiss(); onToggleAutoScroll() }
                SheetActionRow(Icons.Default.Layers, "Flatten PDF (Lock Annotations)") { onDismiss(); onFlattenPdf() }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                SheetActionRow(Icons.Default.MenuBook, "Create a Study guide") { onDismiss(); onCreateStudyGuide() }
                SheetActionRow(Icons.Default.Headphones, "Read aloud") { onDismiss(); onReadAloud() }
                SheetActionRow(Icons.Default.AutoAwesome, "Ask AI Assistant") { onDismiss(); onAskAi() }
                SheetActionRow(Icons.Default.Podcasts, "Generate podcast") { onDismiss(); onGeneratePodcast() }
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    hasChevron: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(21.dp), tint = MaterialTheme.colorScheme.onSurface)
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
