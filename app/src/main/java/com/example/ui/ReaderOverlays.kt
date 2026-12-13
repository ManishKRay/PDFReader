package com.example.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Abc
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FormatLineSpacing
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DocFormat
import com.example.data.DocumentEntity
import com.example.data.PdfColorFilterMode
import com.example.data.SupportedLanguage
import com.example.ui.theme.LiterataFontFamily
import com.example.viewmodel.ReaderUiState
import com.example.viewmodel.ReflowParagraphBlock
import com.example.viewmodel.WordLookupState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Builds a true pitch-black AMOLED (#000000) Kindle-style night filter for PDF pages.
 * Pure white paper maps to #000000 (AMOLED pixels OFF), while black ink maps to soft
 * warm low-blue-light cream tunable by [warmth] (0f = crisp silver-white, 1f = warm amber).
 */
internal fun createKindleAmoledColorFilter(warmth: Float): ColorFilter {
    val w = warmth.coerceIn(0f, 1f)
    val rMax = 228f - 4f * w
    val gMax = 224f - 24f * w
    val bMax = 216f - 58f * w
    return ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                -rMax / 255f, 0f, 0f, 0f, rMax,
                0f, -gMax / 255f, 0f, 0f, gMax,
                0f, 0f, -bMax / 255f, 0f, bMax,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
}

/**
 * Builds a warm archival Sepia paper color filter for PDF pages (eye-comfort warm parchment
 * Kindle Warm Paper Filter: shifts pure white (#FFFFFF) -> warm cream (#F4ECD8)
 * and pure black (#000000) -> soft charcoal (#2C2C2C) at default warmth (0.5f),
 * with tunable warmth adjustment across 0f..1f.
 */
internal fun createWarmSepiaColorFilter(warmth: Float): ColorFilter {
    val delta = warmth.coerceIn(0f, 1f) - 0.5f
    // #2C2C2C = (44, 44, 44) soft charcoal ink
    val rMin = 44f
    val gMin = 44f
    val bMin = 44f
    // #F4ECD8 = (244, 236, 216) warm Kindle paper at warmth = 0.5f
    val rMax = (244f - 6f * delta).coerceIn(236f, 250f)
    val gMax = (236f - 14f * delta).coerceIn(220f, 244f)
    val bMax = (216f - 30f * delta).coerceIn(184f, 232f)
    return ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                (rMax - rMin) / 255f, 0f, 0f, 0f, rMin,
                0f, (gMax - gMin) / 255f, 0f, 0f, gMin,
                0f, 0f, (bMax - bMin) / 255f, 0f, bMin,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
}

internal fun resolvePdfColorFilter(mode: PdfColorFilterMode, warmth: Float): ColorFilter? = when (mode) {
    PdfColorFilterMode.NONE -> null
    PdfColorFilterMode.SEPIA -> createWarmSepiaColorFilter(warmth)
    PdfColorFilterMode.AMOLED_NIGHT -> createKindleAmoledColorFilter(warmth)
}

internal fun sepiaPaperColor(warmth: Float): Color {
    val delta = warmth.coerceIn(0f, 1f) - 0.5f
    return Color(
        red = ((244f - 6f * delta) / 255f).coerceIn(0f, 1f),
        green = ((236f - 14f * delta) / 255f).coerceIn(0f, 1f),
        blue = ((216f - 30f * delta) / 255f).coerceIn(0f, 1f),
        alpha = 1f
    )
}

internal fun sepiaInkColor(): Color = Color(0xFF2C2C2C)

internal fun kindleAmoledTextColor(warmth: Float): Color {
    val w = warmth.coerceIn(0f, 1f)
    val r = ((228f - 4f * w) / 255f).coerceIn(0f, 1f)
    val g = ((224f - 24f * w) / 255f).coerceIn(0f, 1f)
    val b = ((216f - 58f * w) / 255f).coerceIn(0f, 1f)
    return Color(r, g, b, 1f)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WholeViewTranslatedReader(
    activeDoc: DocumentEntity,
    readerState: ReaderUiState,
    fontSizeSp: Int,
    colorFilterMode: PdfColorFilterMode,
    nightWarmth: Float,
    isAutoScrolling: Boolean = false,
    autoScrollSpeed: Float = 1.0f,
    onStopAutoScroll: () -> Unit = {},
    onSelectLanguage: (SupportedLanguage) -> Unit,
    onEnsurePageTranslated: (Int) -> Unit,
    onCloseTranslatedView: () -> Unit,
    onVisiblePageChanged: (Int) -> Unit,
    onWordTap: (String) -> Unit
) {
    val activeLang = readerState.wholeViewTranslationLanguage ?: SupportedLanguage.HINDI
    var showLangMenu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = activeDoc.currentPage.coerceAtLeast(0))

    LaunchedEffect(activeDoc.id, activeDoc.currentPage) {
        if (listState.firstVisibleItemIndex != activeDoc.currentPage && activeDoc.currentPage in 0 until activeDoc.pageCount && !isAutoScrolling) {
            listState.animateScrollToItem(activeDoc.currentPage)
        }
    }

    LaunchedEffect(listState, activeDoc.id) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { idx ->
                onVisiblePageChanged(idx)
            }
    }

    val latestTranslatedSpeed by androidx.compose.runtime.rememberUpdatedState(autoScrollSpeed)
    val latestTranslatedStop by androidx.compose.runtime.rememberUpdatedState(onStopAutoScroll)
    LaunchedEffect(isAutoScrolling, activeDoc.id) {
        if (!isAutoScrolling) return@LaunchedEffect
        var lastFrameNanos = 0L
        var endReachedFrames = 0
        while (true) {
            val frameNanos = withFrameNanos { it }
            val dtSec = if (lastFrameNanos == 0L) 0.016f
            else ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
            lastFrameNanos = frameNanos
            if (listState.isScrollInProgress) {
                endReachedFrames = 0
                continue
            }
            val speed = latestTranslatedSpeed.coerceIn(0.4f, 3.0f)
            val deltaPx = (115f * speed * dtSec).coerceAtLeast(0.6f)
            val consumed = runCatching { listState.scrollBy(deltaPx) }.getOrDefault(0f)
            if (consumed < 0.1f && !listState.canScrollForward) {
                endReachedFrames++
                if (endReachedFrames >= 60) {
                    latestTranslatedStop()
                    break
                }
            } else {
                endReachedFrames = 0
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Whole-View Translation Control Banner
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box {
                    AssistChip(
                        onClick = { showLangMenu = true },
                        label = { Text("${activeLang.displayName} (${activeLang.nativeLabel})", maxLines = 1) },
                        leadingIcon = { Icon(Icons.Default.Translate, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("whole_view_translate_lang_chip")
                    )
                    DropdownMenu(expanded = showLangMenu, onDismissRequest = { showLangMenu = false }) {
                        SupportedLanguage.entries.forEach { lang ->
                            DropdownMenuItem(
                                text = { Text("${lang.displayName} (${lang.nativeLabel})") },
                                trailingIcon = {
                                    if (lang == activeLang) Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                                },
                                onClick = {
                                    showLangMenu = false
                                    onSelectLanguage(lang)
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                OutlinedButton(
                    onClick = onCloseTranslatedView,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("back_to_original_pdf_button")
                ) {
                    Text("Original", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (readerState.isTranslatingWholeView) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    readerState.translationProgressLabel.ifBlank { "Translating PDF to ${activeLang.displayName}…" },
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        val isAmoled = colorFilterMode == PdfColorFilterMode.AMOLED_NIGHT
        val isSepia = colorFilterMode == PdfColorFilterMode.SEPIA
        val listBg = when {
            isAmoled -> Color.Black
            isSepia -> sepiaPaperColor(nightWarmth)
            else -> MaterialTheme.colorScheme.background
        }
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(listBg),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(activeDoc.pageCount.coerceAtLeast(1), key = { it }) { pageIdx ->
                LaunchedEffect(activeDoc.id, pageIdx, activeLang) {
                    onEnsurePageTranslated(pageIdx)
                }
                val translatedText = readerState.translatedPages[pageIdx]
                val cardBg = when {
                    isAmoled -> Color.Black
                    isSepia -> sepiaPaperColor(nightWarmth)
                    else -> MaterialTheme.colorScheme.surface
                }
                val bodyColor = when {
                    isAmoled -> kindleAmoledTextColor(nightWarmth)
                    isSepia -> sepiaInkColor()
                    else -> MaterialTheme.colorScheme.onSurface
                }
                val borderTint = when {
                    isAmoled -> Color(0xFF1F1D1A)
                    isSepia -> Color(0xFFD5C3A1)
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, borderTint)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "PAGE ${pageIdx + 1} • ${activeLang.displayName.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isAmoled || isSepia) bodyColor.copy(alpha = 0.65f) else MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        HorizontalDivider(color = borderTint)
                        if (translatedText.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(vertical = 18.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text(
                                    "Translating page ${pageIdx + 1} into ${activeLang.displayName}…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = bodyColor.copy(alpha = 0.75f)
                                )
                            }
                        } else {
                            val paragraphs = remember(translatedText) { translatedText.split("\n\n") }
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                paragraphs.forEach { para ->
                                    if (activeLang == SupportedLanguage.ENGLISH) {
                                        val words = remember(para) { para.split(Regex("\\s+")).filter { it.isNotBlank() } }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            words.forEach { token ->
                                                Text(
                                                    text = token,
                                                    fontFamily = LiterataFontFamily,
                                                    fontSize = fontSizeSp.sp,
                                                    lineHeight = (fontSizeSp * 1.55f).sp,
                                                    color = bodyColor,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .clickable { onWordTap(token) }
                                                )
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = para,
                                            fontSize = fontSizeSp.sp,
                                            lineHeight = (fontSizeSp * 1.6f).sp,
                                            color = bodyColor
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
}

@Composable
internal fun SplitSecondaryPdfPane(
    secondaryDoc: DocumentEntity,
    splitBitmaps: Map<Int, Bitmap>,
    fallbackBitmap: Bitmap?,
    currentPage: Int,
    isSplitHorizontal: Boolean,
    pdfColorFilter: ColorFilter?,
    isAmoledNight: Boolean,
    onRequestSplitPageBitmap: (Int) -> Unit,
    onSplitPageVisible: (Int) -> Unit,
    onSplitNavigatePage: (Int) -> Unit,
    onSwitchSecondDoc: () -> Unit,
    onToggleOrientation: () -> Unit,
    onCloseSplit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val splitListState = rememberLazyListState(initialFirstVisibleItemIndex = currentPage.coerceAtLeast(0))
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(secondaryDoc.id) {
        splitListState.scrollToItem(currentPage.coerceIn(0, (secondaryDoc.pageCount - 1).coerceAtLeast(0)))
    }

    LaunchedEffect(splitListState, secondaryDoc.id) {
        snapshotFlow { splitListState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { idx ->
                onSplitPageVisible(idx)
            }
    }

    Surface(
        color = if (isAmoledNight) Color.Black else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Secondary PDF Toolbar
            Surface(
                color = if (isAmoledNight) Color(0xFF0E0E0E) else MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        Icons.Default.PictureAsPdf,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            secondaryDoc.title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Page ${currentPage + 1} / ${secondaryDoc.pageCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onSwitchSecondDoc,
                        modifier = Modifier.size(32.dp).testTag("split_switch_doc_button")
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = "Switch second PDF", modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = onToggleOrientation,
                        modifier = Modifier.size(32.dp).testTag("split_toggle_orientation_button")
                    ) {
                        Icon(
                            if (isSplitHorizontal) Icons.Default.ViewStream else Icons.Default.ViewColumn,
                            contentDescription = if (isSplitHorizontal) "Switch to Top/Bottom split" else "Switch to Side-by-Side split",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            val prev = (currentPage - 1).coerceAtLeast(0)
                            onSplitNavigatePage(-1)
                            coroutineScope.launch { splitListState.animateScrollToItem(prev) }
                        },
                        enabled = currentPage > 0,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Prev split page", modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                        onClick = {
                            val next = (currentPage + 1).coerceAtMost((secondaryDoc.pageCount - 1).coerceAtLeast(0))
                            onSplitNavigatePage(1)
                            coroutineScope.launch { splitListState.animateScrollToItem(next) }
                        },
                        enabled = currentPage + 1 < secondaryDoc.pageCount,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next split page", modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                        onClick = onCloseSplit,
                        modifier = Modifier.size(30.dp).testTag("split_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close split", modifier = Modifier.size(16.dp))
                    }
                }
            }

            if (secondaryDoc.format == DocFormat.PDF.name) {
                LazyColumn(
                    state = splitListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(secondaryDoc.pageCount.coerceAtLeast(1), key = { "${secondaryDoc.id}_$it" }) { idx ->
                        LaunchedEffect(secondaryDoc.id, idx) {
                            onRequestSplitPageBitmap(idx)
                        }
                        val bmp = splitBitmaps[idx] ?: if (idx == currentPage) fallbackBitmap else null
                        if (bmp != null) {
                            val aspect = (bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)).coerceIn(0.45f, 1.8f)
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Second PDF page ${idx + 1}",
                                contentScale = ContentScale.FillWidth,
                                colorFilter = pdfColorFilter,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(aspect)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isAmoledNight) Color(0xFF0A0A0A) else MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                }
                            }
                        }
                    }
                }
            } else {
                Text(
                    secondaryDoc.extractedTextCache.ifBlank { "No text cached for this document." },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isAmoledNight) Color(0xFFE2D6C0) else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp)
                )
            }
        }
    }
}

@Composable
internal fun DualPdfPickerDialog(
    documents: List<DocumentEntity>,
    activeDocId: Long,
    currentSecondDocId: Long?,
    isSplitHorizontal: Boolean,
    onToggleOrientation: () -> Unit,
    onSelectSecondDoc: (Long) -> Unit,
    onImportNewDoc: () -> Unit,
    onDismiss: () -> Unit
) {
    val unlockedDocs = remember(documents) { documents.filter { !it.isPasswordLocked } }
    FolioAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Open Two PDFs in One Window") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Choose the second document to view alongside your current PDF:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AssistChip(
                        onClick = { if (isSplitHorizontal) onToggleOrientation() },
                        label = { Text("Top / Bottom") },
                        leadingIcon = { Icon(Icons.Default.SwapVert, null, modifier = Modifier.size(16.dp)) },
                        border = if (!isSplitHorizontal) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                    )
                    AssistChip(
                        onClick = { if (!isSplitHorizontal) onToggleOrientation() },
                        label = { Text("Side-by-Side") },
                        leadingIcon = { Icon(Icons.Default.ViewColumn, null, modifier = Modifier.size(16.dp)) },
                        border = if (isSplitHorizontal) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                    )
                }
                LazyColumn(
                    modifier = Modifier.height(230.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(unlockedDocs, key = { it.id }) { doc ->
                        val isCurrentSecond = doc.id == currentSecondDocId
                        Surface(
                            onClick = {
                                onSelectSecondDoc(doc.id)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCurrentSecond) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isCurrentSecond) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.PictureAsPdf,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        doc.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        buildString {
                                            append("${doc.format} • ${doc.pageCount} pages")
                                            if (doc.id == activeDocId) append(" • (Open duplicate view)")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onImportNewDoc()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.FolderOpen, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import Another PDF from Device")
                }
            }
        },
        confirmButton = {
            FolioDialogCancelButton(text = "Close", onClick = onDismiss)
        }
    )
}

/**
 * Floating Adobe-inspired Word Selection Action Menu shown when text is selected
 * (long-pressed) on a PDF page. Supports fine-tuning the selection range (increase/decrease
 * from start or end, or expand to full sentence), copying, searching on web, marking up,
 * reading aloud, and defining.
 */
@Composable
internal fun PdfWordSelectionActionMenu(
    selectedWord: String,
    selectedWordCount: Int = 1,
    canExpandStart: Boolean = false,
    canShrinkStart: Boolean = false,
    canShrinkEnd: Boolean = false,
    canExpandEnd: Boolean = false,
    onExpandStart: () -> Unit = {},
    onShrinkStart: () -> Unit = {},
    onShrinkEnd: () -> Unit = {},
    onExpandEnd: () -> Unit = {},
    onExpandToSentence: () -> Unit = {},
    onComment: () -> Unit,
    onHighlight: () -> Unit,
    onUnderline: () -> Unit,
    onStrikethrough: () -> Unit,
    onEditText: () -> Unit,
    onCopyText: () -> Unit,
    onSearchOnWeb: () -> Unit,
    onReadAloudFromWord: () -> Unit,
    onDefine: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .width(268.dp)
            .testTag("pdf_word_action_menu"),
        shape = FolioDialogShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        shadowElevation = 18.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Selected text preview + sentence expand pill + close
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 4.dp)
            ) {
                Text(
                    text = "“$selectedWord”",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (canExpandStart || canExpandEnd) {
                    Surface(
                        onClick = onExpandToSentence,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("word_menu_sentence_button")
                    ) {
                        Text(
                            text = if (selectedWordCount > 1) "${selectedWordCount}w · Line+" else "Sentence",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(30.dp).testTag("word_menu_dismiss_button")
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Close menu",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Increase / Decrease selection controls (works alongside dragging the blue handles on the page)
            if (canExpandStart || canShrinkStart || canShrinkEnd || canExpandEnd) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    // Left/Start adjustment: + adds previous word, − removes first word
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Start",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SelectionStepPill(
                            icon = Icons.Default.Add,
                            contentDescription = "Expand selection left",
                            enabled = canExpandStart,
                            onClick = onExpandStart,
                            testTag = "word_sel_expand_start"
                        )
                        SelectionStepPill(
                            icon = Icons.Default.Remove,
                            contentDescription = "Shrink selection from left",
                            enabled = canShrinkStart,
                            onClick = onShrinkStart,
                            testTag = "word_sel_shrink_start"
                        )
                    }
                    // Right/End adjustment: − removes last word, + adds next word
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "End",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SelectionStepPill(
                            icon = Icons.Default.Remove,
                            contentDescription = "Shrink selection from right",
                            enabled = canShrinkEnd,
                            onClick = onShrinkEnd,
                            testTag = "word_sel_shrink_end"
                        )
                        SelectionStepPill(
                            icon = Icons.Default.Add,
                            contentDescription = "Expand selection right",
                            enabled = canExpandEnd,
                            onClick = onExpandEnd,
                            testTag = "word_sel_expand_end"
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            // Quick markup toolbar row: Comment, Highlight, Underline, Strikethrough
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onComment,
                    modifier = Modifier.size(44.dp).testTag("word_menu_comment_button")
                ) {
                    Icon(
                        Icons.Default.ChatBubbleOutline,
                        contentDescription = "Add comment",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onHighlight,
                    modifier = Modifier.size(44.dp).testTag("word_menu_highlight_button")
                ) {
                    Icon(
                        Icons.Default.BorderColor,
                        contentDescription = "Highlight text",
                        tint = Color(0xFFFACC15),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onUnderline,
                    modifier = Modifier.size(44.dp).testTag("word_menu_underline_button")
                ) {
                    Icon(
                        Icons.Default.FormatUnderlined,
                        contentDescription = "Underline text",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onStrikethrough,
                    modifier = Modifier.size(44.dp).testTag("word_menu_strike_button")
                ) {
                    Icon(
                        Icons.Default.FormatStrikethrough,
                        contentDescription = "Strikethrough text",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Action List: Edit text, Copy text, Search on web, Read aloud, Define
            WordActionMenuRow(
                icon = Icons.Default.Edit,
                label = "Edit text",
                onClick = onEditText,
                testTag = "word_menu_edit_text"
            )
            WordActionMenuRow(
                icon = Icons.Default.ContentCopy,
                label = "Copy text",
                onClick = onCopyText,
                testTag = "word_menu_copy_text"
            )
            WordActionMenuRow(
                icon = Icons.Default.Search,
                label = "Search on web",
                iconTint = MaterialTheme.colorScheme.primary,
                textColor = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium,
                onClick = onSearchOnWeb,
                testTag = "word_menu_search_web"
            )
            WordActionMenuRow(
                icon = Icons.Default.Headphones,
                label = "Read aloud",
                iconTint = MaterialTheme.colorScheme.primary,
                textColor = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                onClick = onReadAloudFromWord,
                testTag = "word_menu_read_aloud"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            WordActionMenuRow(
                icon = Icons.AutoMirrored.Filled.MenuBook,
                label = "Define",
                onClick = onDefine,
                testTag = "word_menu_define"
            )
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun SelectionStepPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        contentColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
        modifier = Modifier
            .size(30.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Transparent-backed Adobe-style bottom comment composer bar.
 * Leaves the PDF completely unobstructed above the bar (no dimmed modal dialog backdrop),
 * while showing the live comment pin directly on the page.
 */
@Composable
internal fun AdobeCommentComposerBar(
    value: String,
    onValueChange: (String) -> Unit,
    isEditingExisting: Boolean,
    onSubmit: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .testTag("adobe_comment_composer_bar"),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        shadowElevation = 16.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (value.isNotBlank()) onSubmit()
                    }
                ),
                minLines = 2,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .testTag("adobe_comment_input"),
                decorationBox = { inner ->
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (value.isEmpty()) {
                            Text(
                                text = "Add a comment…",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        inner()
                    }
                }
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(40.dp).testTag("adobe_comment_close_button")
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Cancel comment",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (isEditingExisting && onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(40.dp).testTag("adobe_comment_delete_button")
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete comment",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(
                    enabled = value.isNotBlank(),
                    onClick = onSubmit,
                    modifier = Modifier.size(44.dp).testTag("adobe_comment_send_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = if (isEditingExisting) "Save comment" else "Post comment",
                        tint = if (value.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WordActionMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    fontWeight: FontWeight = FontWeight.Normal
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = fontWeight,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun DictionaryPopupCard(
    lookup: WordLookupState,
    languageLabel: String,
    onSpeak: () -> Unit,
    onSaveWord: () -> Unit,
    onOpenVocabulary: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dictionary_popup_card"),
        shape = FolioDialogShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        shadowElevation = 24.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = lookup.word,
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
                        text = lookup.partOfSpeech,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = onSpeak,
                    modifier = Modifier.size(36.dp).testTag("dictionary_speak_word_button")
                ) {
                    Icon(
                        Icons.Default.VolumeUp,
                        contentDescription = "Pronounce word",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Dismiss dictionary",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (lookup.isLoading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(vertical = 6.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Looking up meaning…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                if (lookup.translatedMeaning.isNotBlank() && lookup.translatedMeaning != "—") {
                    Text(
                        text = "$languageLabel: ${lookup.translatedMeaning}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (lookup.englishMeaning.isNotBlank()) {
                    Text(
                        text = "English: ${lookup.englishMeaning}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(Modifier.height(2.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Spacer(Modifier.weight(1f))
                if (lookup.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else if (!lookup.isSavedInVocabulary) {
                    Button(
                        onClick = onSaveWord,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("save_word_to_vocabulary_button")
                    ) {
                        Icon(Icons.Default.BookmarkAdd, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Save", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            "Saved",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(
                    onClick = onOpenVocabulary,
                    modifier = Modifier.size(36.dp).testTag("open_vocabulary_from_popup_button")
                ) {
                    Icon(
                        Icons.Default.Abc,
                        contentDescription = "Open Vocabulary",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun LiquidReflowReader(
    activeDoc: DocumentEntity,
    readerState: ReaderUiState,
    fontSizeSp: Int,
    lineSpacing: Float,
    useSerif: Boolean,
    colorFilterMode: PdfColorFilterMode,
    nightWarmth: Float,
    isFullScreen: Boolean,
    isAutoScrolling: Boolean,
    autoScrollSpeed: Float,
    onStopAutoScroll: () -> Unit = {},
    searchQuery: String = "",
    activeReadingPageIndex: Int? = null,
    activeSpokenWord: String = "",
    tapVocabEnabled: Boolean = true,
    hasActiveWordLookup: Boolean = false,
    onDismissWordLookup: () -> Unit = {},
    onDoubleTapFullScreen: () -> Unit = {},
    onLongPressMenu: () -> Unit = {},
    onSetFontSize: (Int) -> Unit,
    onSetLineSpacing: (Float) -> Unit,
    onSetUseSerif: (Boolean) -> Unit,
    onSelectColorFilter: (PdfColorFilterMode) -> Unit,
    onEnsurePageReflow: (Int) -> Unit,
    onVisiblePageChanged: (Int) -> Unit,
    onWordTap: (String) -> Unit,
    onExitReflow: () -> Unit
) {
    val pageCount = activeDoc.pageCount.coerceAtLeast(1)
    val initialPage = activeDoc.currentPage.coerceIn(0, pageCount - 1)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialPage)

    LaunchedEffect(activeDoc.id, activeDoc.currentPage) {
        val target = activeDoc.currentPage.coerceIn(0, pageCount - 1)
        if (!isAutoScrolling && listState.firstVisibleItemIndex != target && !listState.isScrollInProgress) {
            listState.scrollToItem(target)
        }
    }

    LaunchedEffect(listState, activeDoc.id) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { idx ->
                onVisiblePageChanged(idx)
                onEnsurePageReflow(idx)
                if (idx + 1 < pageCount) onEnsurePageReflow(idx + 1)
            }
    }

    val latestAutoScrollSpeed by androidx.compose.runtime.rememberUpdatedState(autoScrollSpeed)
    val latestStopAutoScroll by androidx.compose.runtime.rememberUpdatedState(onStopAutoScroll)
    LaunchedEffect(isAutoScrolling, activeDoc.id, isFullScreen) {
        if (!isAutoScrolling) return@LaunchedEffect
        var lastFrameNanos = 0L
        var endReachedFrames = 0
        while (true) {
            val frameNanos = withFrameNanos { it }
            val dtSec = if (lastFrameNanos == 0L) 0.016f
            else ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
            lastFrameNanos = frameNanos
            if (listState.isScrollInProgress) {
                endReachedFrames = 0
                continue
            }
            val speed = latestAutoScrollSpeed.coerceIn(0.4f, 3.0f)
            val deltaPx = (115f * speed * dtSec).coerceAtLeast(0.6f)
            val consumed = runCatching { listState.scrollBy(deltaPx) }.getOrDefault(0f)
            if (consumed < 0.1f && !listState.canScrollForward) {
                endReachedFrames++
                if (endReachedFrames >= 60) {
                    latestStopAutoScroll()
                    break
                }
            } else {
                endReachedFrames = 0
            }
        }
    }

    val reflowBg = when (colorFilterMode) {
        PdfColorFilterMode.AMOLED_NIGHT -> Color.Black
        PdfColorFilterMode.SEPIA -> sepiaPaperColor(nightWarmth)
        PdfColorFilterMode.NONE -> MaterialTheme.colorScheme.surface
    }
    val reflowInk = when (colorFilterMode) {
        PdfColorFilterMode.AMOLED_NIGHT -> kindleAmoledTextColor(nightWarmth)
        PdfColorFilterMode.SEPIA -> sepiaInkColor()
        PdfColorFilterMode.NONE -> MaterialTheme.colorScheme.onSurface
    }
    val subtleInk = when (colorFilterMode) {
        PdfColorFilterMode.AMOLED_NIGHT -> reflowInk.copy(alpha = 0.6f)
        PdfColorFilterMode.SEPIA -> Color(0xFF6B5A42)
        PdfColorFilterMode.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val dividerCol = when (colorFilterMode) {
        PdfColorFilterMode.AMOLED_NIGHT -> Color(0xFF1F1D1A)
        PdfColorFilterMode.SEPIA -> Color(0xFFD5C3A1)
        PdfColorFilterMode.NONE -> MaterialTheme.colorScheme.outlineVariant
    }
    val bodyFontFamily = if (useSerif) LiterataFontFamily else FontFamily.SansSerif
    val spacingStops = listOf(1.35f, 1.55f, 1.85f)
    val nextSpacing = when {
        lineSpacing < 1.45f -> 1.55f
        lineSpacing < 1.70f -> 1.85f
        else -> 1.35f
    }
    val spacingLabel = when {
        lineSpacing < 1.45f -> "Tight"
        lineSpacing < 1.70f -> "Normal"
        else -> "Airy"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(reflowBg)
            .then(if (isFullScreen) Modifier.statusBarsPadding() else Modifier)
            .testTag("liquid_reflow_reader")
    ) {
        if (!isFullScreen) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LazyRow(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Font size stepper (A- / size / A+)
                        item {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .clickable(enabled = fontSizeSp > 13) {
                                                onSetFontSize((fontSizeSp - 2).coerceAtLeast(13))
                                            }
                                            .testTag("reflow_font_decrease")
                                    ) {
                                        Text(
                                            text = "A-",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (fontSizeSp > 13) MaterialTheme.colorScheme.onSurface
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                        )
                                    }
                                    Text(
                                        text = "${fontSizeSp}sp",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .clickable(enabled = fontSizeSp < 30) {
                                                onSetFontSize((fontSizeSp + 2).coerceAtMost(30))
                                            }
                                            .testTag("reflow_font_increase")
                                    ) {
                                        Text(
                                            text = "A+",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (fontSizeSp < 30) MaterialTheme.colorScheme.onSurface
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                        )
                                    }
                                }
                            }
                        }

                        // Serif / Sans toggle
                        item {
                            Surface(
                                onClick = { onSetUseSerif(!useSerif) },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.testTag("reflow_font_family_toggle")
                            ) {
                                Text(
                                    text = if (useSerif) "Serif" else "Sans",
                                    fontFamily = bodyFontFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }

                        // Line spacing cycle
                        item {
                            Surface(
                                onClick = { onSetLineSpacing(nextSpacing) },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.testTag("reflow_spacing_toggle")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        Icons.Default.FormatLineSpacing,
                                        contentDescription = "Line spacing",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = spacingLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        // Quick Paper Theme Dots (Original / Warm Sepia / AMOLED Night)
                        item {
                            val nextFilter = when (colorFilterMode) {
                                PdfColorFilterMode.NONE -> PdfColorFilterMode.SEPIA
                                PdfColorFilterMode.SEPIA -> PdfColorFilterMode.AMOLED_NIGHT
                                PdfColorFilterMode.AMOLED_NIGHT -> PdfColorFilterMode.NONE
                            }
                            val dotColor = when (colorFilterMode) {
                                PdfColorFilterMode.NONE -> Color(0xFFFFFFFF)
                                PdfColorFilterMode.SEPIA -> Color(0xFFF4ECD8)
                                PdfColorFilterMode.AMOLED_NIGHT -> Color(0xFF000000)
                            }
                            Surface(
                                onClick = { onSelectColorFilter(nextFilter) },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.testTag("reflow_paper_theme_toggle")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = dotColor,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier.size(13.dp)
                                    ) {}
                                    Text(
                                        text = when (colorFilterMode) {
                                            PdfColorFilterMode.NONE -> "Light"
                                            PdfColorFilterMode.SEPIA -> "Warm"
                                            PdfColorFilterMode.AMOLED_NIGHT -> "Night"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        // Exit Liquid Mode back to PDF view
                        item {
                            Surface(
                                onClick = onExitReflow,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                modifier = Modifier.testTag("reflow_exit_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        Icons.Default.PictureAsPdf,
                                        contentDescription = "Original PDF",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "PDF",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                horizontal = if (isFullScreen) 18.dp else 20.dp,
                vertical = if (isFullScreen) 16.dp else 18.dp
            ),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(hasActiveWordLookup, isFullScreen) {
                    detectTapGestures(
                        onTap = {
                            if (hasActiveWordLookup) {
                                onDismissWordLookup()
                            }
                        },
                        onDoubleTap = { onDoubleTapFullScreen() },
                        onLongPress = { onLongPressMenu() }
                    )
                }
        ) {
            items(count = pageCount, key = { "reflow_${activeDoc.id}_$it" }) { pageIdx ->
                LaunchedEffect(activeDoc.id, pageIdx) {
                    onEnsurePageReflow(pageIdx)
                }

                val blocks: List<ReflowParagraphBlock>? = readerState.reflowPages[pageIdx]
                val isExtracting = pageIdx in readerState.reflowExtractingPages

                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "PAGE ${pageIdx + 1} OF $pageCount",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = subtleInk,
                            letterSpacing = 0.8.sp
                        )
                        HorizontalDivider(
                            color = dividerCol,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    when {
                        blocks == null || (blocks.isEmpty() && isExtracting) -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(vertical = 22.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Reflowing page ${pageIdx + 1}…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = subtleInk
                                )
                            }
                        }

                        blocks.isEmpty() -> {
                            Surface(
                                shape = FolioDialogShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, dividerCol),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Text(
                                        text = "Page ${pageIdx + 1} appears to be an image or diagram with no reflowable text.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = subtleInk
                                    )
                                    TextButton(
                                        onClick = onExitReflow,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text("Switch to Original PDF Page")
                                    }
                                }
                            }
                        }

                        else -> {
                            blocks.forEach { block ->
                                val words = remember(block.text) {
                                    block.text.split(Regex("\\s+")).filter { it.isNotBlank() }
                                }
                                val effectiveSize = if (block.isHeading) {
                                    (fontSizeSp + 4).coerceAtMost(34)
                                } else {
                                    fontSizeSp
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = if (block.isHeading) 6.dp else 0.dp)
                                ) {
                                    val cleanQuery = searchQuery.trim().lowercase()
                                    val cleanSpoken = activeSpokenWord.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")
                                    words.forEach { token ->
                                        val cleanToken = token.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")
                                        val isSpokenMatch = activeReadingPageIndex == pageIdx &&
                                            cleanSpoken.isNotEmpty() &&
                                            cleanToken == cleanSpoken
                                        val isSearchMatch = cleanQuery.isNotEmpty() &&
                                            (token.lowercase().contains(cleanQuery) ||
                                                (cleanToken.isNotEmpty() && cleanToken.contains(cleanQuery.replace(Regex("[^\\p{L}\\p{N}]"), ""))))
                                        val wordBg = when {
                                            isSpokenMatch -> Color(0x8838BDF8)
                                            isSearchMatch -> Color(0x88FACC15)
                                            else -> Color.Transparent
                                        }
                                        Text(
                                            text = token,
                                            fontFamily = bodyFontFamily,
                                            fontWeight = if (block.isHeading || isSpokenMatch) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = effectiveSize.sp,
                                            lineHeight = (effectiveSize * lineSpacing).sp,
                                            color = reflowInk,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(wordBg)
                                                .combinedClickable(
                                                    onClick = {
                                                        if (hasActiveWordLookup) {
                                                            onDismissWordLookup()
                                                        } else if (tapVocabEnabled) {
                                                            onWordTap(token)
                                                        }
                                                    },
                                                    onDoubleClick = { onDoubleTapFullScreen() },
                                                    onLongClick = {
                                                        if (isFullScreen) {
                                                            onLongPressMenu()
                                                        } else {
                                                            onWordTap(token)
                                                        }
                                                    }
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "reflow_bottom_spacer") {
                Spacer(
                    Modifier
                        .height(72.dp)
                        .navigationBarsPadding()
                )
            }
        }
    }
}

