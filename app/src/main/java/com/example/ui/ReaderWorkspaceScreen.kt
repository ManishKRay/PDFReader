package com.example.ui

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Abc
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.example.R
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.example.audio.AudiobookState
import com.example.audio.ReadingHighlightBox
import com.example.data.AnnotationEntity
import com.example.data.AnnotationType
import com.example.data.BookmarkEntity
import com.example.data.DocFormat
import com.example.data.DocumentEntity
import com.example.data.PdfColorFilterMode
import com.example.data.PdfScrollMode
import com.example.data.SupportedLanguage
import com.example.data.UserSettings
import com.example.data.VoiceNoteEntity
import com.example.engine.CommentBubbleStyle
import com.example.engine.PdfTextStyleMeta
import com.example.engine.SampledPdfEditTarget
import com.example.engine.TranslatedTextBlock
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LiterataFontFamily
import com.example.viewmodel.EditorToolMode
import com.example.viewmodel.ReaderToolSection
import com.example.viewmodel.ReaderUiState
import com.example.viewmodel.WordLookupState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import com.example.engine.PdfCoreEngine

private data class PendingSignatureTarget(
    val pageIndex: Int,
    val xNorm: Float,
    val yNorm: Float,
    val isInitials: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun ReaderWorkspaceScreen(
    allDocuments: List<DocumentEntity>,
    readerState: ReaderUiState,
    annotations: List<AnnotationEntity>,
    bookmarks: List<BookmarkEntity>,
    voiceNotes: List<VoiceNoteEntity>,
    settings: UserSettings,
    audioState: AudiobookState,
    wordLookup: WordLookupState?,
    savedScrollOffset: Pair<Int, Int>?,
    onGoToPage: (Int) -> Unit,
    onVisiblePageChanged: (Int, Int) -> Unit,
    onSaveScrollPosition: (Long, Int, Int) -> Unit,
    onStartReadAloud: () -> Unit,
    onToggleAudioPlayPause: () -> Unit,
    onAudioPrevSentence: () -> Unit,
    onAudioNextSentence: () -> Unit,
    onAudioSpeedChange: (Float) -> Unit,
    onAudioStop: () -> Unit,
    onRequestPageBitmap: (Int) -> Unit,
    onRequestZoomedPageBitmap: (Int, Int) -> Unit = { _, _ -> },
    onClearZoomedPageBitmap: () -> Unit = {},
    onRequestZoomedPageTile: (Int, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Int, Int) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onClearZoomedPageTile: () -> Unit = {},
    onSetPdfScrollMode: (PdfScrollMode) -> Unit,
    onSetPdfColorFilter: (PdfColorFilterMode) -> Unit,
    onToggleWholeViewTranslation: () -> Unit,
    onChangeWholeViewTranslationLang: (SupportedLanguage) -> Unit,
    onEnsurePageTranslated: (Int) -> Unit,
    onToggleFullScreenAmoledNight: () -> Unit,
    onToggleFullScreenReader: () -> Unit,
    onSetNightWarmth: (Float) -> Unit,
    onToggleKindleMode: (Boolean) -> Unit,
    onToggleTapToTurn: (Boolean) -> Unit,
    onOpenNewWindow: () -> Unit,
    onToggleReflow: () -> Unit,
    onEnsurePageReflow: (Int) -> Unit = {},
    onSetReflowFontSize: (Int) -> Unit = {},
    onSetReflowLineSpacing: (Float) -> Unit = {},
    onSetReflowUseSerif: (Boolean) -> Unit = {},
    onToggleAutoCrop: (Boolean) -> Unit,
    onToggleContrast: (Boolean) -> Unit,
    onToggleAutoScroll: () -> Unit,
    onSetAutoScrollSpeed: (Float) -> Unit = {},
    onOpenAudiobookSheet: () -> Unit,
    onToggleFavoriteActive: (DocumentEntity) -> Unit,
    onOpenToolSection: (ReaderToolSection) -> Unit,
    onCloseToolSection: () -> Unit,
    onSaveEditsToPdf: () -> Unit = {},
    onConfirmSaveEditsAndClose: () -> Unit = {},
    onDismissSaveEditPrompt: () -> Unit = {},
    onDiscardUnsavedEdits: () -> Unit = {},
    onSelectEditorTool: (EditorToolMode) -> Unit,
    onSelectEditorColor: (Long) -> Unit,
    onSelectStrokeWidth: (Float) -> Unit,
    onToggleSnapToShape: () -> Unit,
    onUndoAnnotation: () -> Unit,
    onAddAnnotation: (AnnotationType, Float, Float, Float, Float, String, String, String, Int, Long?) -> Unit,
    onUpdateAnnotation: (AnnotationEntity) -> Unit,
    onDeleteAnnotation: (Long) -> Unit,
    onEraseNear: (Float, Float, Int) -> Unit,
    onSampleTextEditTarget: (Int, Float, Float, Boolean, (SampledPdfEditTarget) -> Unit) -> Unit,
    onCreateInlineTextEditAt: (Int, Float, Float, AnnotationType, (Long) -> Unit) -> Unit = { _, _, _, _, _ -> },
    onEnsurePageWordBoxes: (Int) -> Unit = {},
    onAddTextMarkup: (AnnotationType, Int, Float, Float, Float, Float, Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    downloadedFontIds: Set<String> = emptySet(),
    downloadingFontId: String? = null,
    onDownloadFont: (String) -> Unit = {},
    onInsertImageAt: (Int, Float, Float) -> Unit,
    onPickSignatureImageAt: (Int, Float, Float) -> Unit,
    onRunSmartRedact: (String) -> Unit,
    onToggleVoiceRecord: () -> Unit,
    onPlayVoiceNote: (VoiceNoteEntity) -> Unit,
    onDeleteVoiceNote: (VoiceNoteEntity) -> Unit,
    onAddBookmark: (String) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onExportHighlights: () -> Unit,
    onSetPasswordActivePdf: (DocumentEntity, String) -> Unit = { _, _ -> },
    onSaveCopy: () -> Unit = {},
    onSaveToGoogleDrive: () -> Unit = {},
    onPrintActive: (DocumentEntity) -> Unit,
    onPdfPageTap: (Int, Float, Float) -> Unit,
    onPdfWordLongPress: (Int, Float, Float) -> Unit = { _, _, _ -> },
    onSetWordSelectionRange: (Int, Int) -> Unit = { _, _ -> },
    onAdjustWordSelection: (Boolean, Int) -> Unit = { _, _ -> },
    onExpandWordSelectionToSentence: () -> Unit = {},
    onAddMarkupForSelectedWords: (AnnotationType) -> Unit = {},
    onDismissWordActionMenu: () -> Unit = {},
    onDefineSelectedWord: () -> Unit = {},
    onStartReadAloudFromWord: (Int?, com.example.engine.WordBoundingBox?, String?) -> Unit = { _, _, _ -> },
    onCopyWordText: (String) -> Unit = {},
    onSearchSelectedTextOnWeb: (String) -> Unit = {},
    onToggleTapVocab: () -> Unit,
    onWordTap: (String) -> Unit,
    onSaveWordLookup: () -> Unit,
    onDismissWordLookup: () -> Unit,
    onOpenVocabularyTab: () -> Unit,
    onSpeakWord: (String) -> Unit,
    onSaveSignaturePreset: (String, Boolean) -> Unit = { _, _ -> },
    onOpenSettingsTab: () -> Unit = {},
    voiceSearchQuery: String = "",
    onConsumeVoiceSearch: () -> Unit = {},
    onLaunchVoiceSearch: () -> Unit = {},
    onSearchDocument: (String) -> Unit = {},
    onStepSearchMatch: (Int) -> Int? = { null },
    onClearDocumentSearch: () -> Unit = {},
    onBackFromReader: () -> Unit
) {
    val activeDoc = allDocuments.firstOrNull { it.id == readerState.activeDocId }

    if (activeDoc == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(
                    Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text("No Open Document", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Open any PDF, Word, Excel, PowerPoint, EPUB, or TXT file from your Library.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = onBackFromReader, modifier = Modifier.testTag("reader_open_library_button")) {
                    Text("Browse Library")
                }
            }
        }
        return
    }

    val context = LocalContext.current
    val activeToolSection = readerState.activeToolSection
    val isAnyToolModeOpen = activeToolSection != ReaderToolSection.NONE
    var selectedAnnotationId by remember { mutableStateOf<Long?>(null) }
    var showTocBookmarksSheet by remember { mutableStateOf(false) }
    var showAnnotationsDrawer by remember { mutableStateOf(false) }
    var showOptionsSheet by remember { mutableStateOf(false) }
    var showViewSettingsSheet by remember { mutableStateOf(false) }
    var showMoreToolsSheet by remember { mutableStateOf(false) }
    var showPagesSheet by remember { mutableStateOf(false) }
    var showSetPasswordDialog by remember { mutableStateOf(false) }
    var showFullScreenFilterBar by remember { mutableStateOf(false) }
    var showInPdfSearch by remember { mutableStateOf(false) }
    var pdfSearchQuery by remember { mutableStateOf("") }
    var pdfSearchMatchIdx by remember { mutableStateOf(0) }
    var showGoToPageDialog by remember { mutableStateOf(false) }
    var showBookmarkDialog by remember { mutableStateOf(false) }
    var bookmarkLabel by remember { mutableStateOf("") }
    var showTabletOutlinePanel by remember { mutableStateOf(false) }

    LaunchedEffect(voiceSearchQuery) {
        if (voiceSearchQuery.isNotBlank()) {
            showInPdfSearch = true
            pdfSearchQuery = voiceSearchQuery
            onSearchDocument(voiceSearchQuery)
            onConsumeVoiceSearch()
        }
    }

    var pendingNotePlacement by remember { mutableStateOf<Pair<Int, Triple<AnnotationType, Float, Float>>?>(null) }
    var editingCommentAnnotation by remember { mutableStateOf<AnnotationEntity?>(null) }
    var textBoxInput by remember { mutableStateOf("") }
    var isDraggingSelectionHandle by remember { mutableStateOf(false) }
    var pendingFoxitEdit by remember { mutableStateOf<PendingFoxitTextEdit?>(null) }
    var pendingSignaturePos by remember { mutableStateOf<PendingSignatureTarget?>(null) }
    var pendingStampPos by remember { mutableStateOf<Triple<Int, Float, Float>?>(null) }
    var showSmartRedactDialog by remember { mutableStateOf(false) }
    var fullScreenMenuAnchor by remember { mutableStateOf<Triple<Int, Float, Float>?>(null) }

    val maxPageIdx = (activeDoc.pageCount - 1).coerceAtLeast(0)
    val restoredPage = (savedScrollOffset?.first ?: activeDoc.currentPage).coerceIn(0, maxPageIdx)
    val restoredOffsetPx = if (savedScrollOffset != null && savedScrollOffset.first == restoredPage) {
        savedScrollOffset.second.coerceAtLeast(0)
    } else 0

    val pageScrollState = rememberScrollState()
    val verticalListState = rememberLazyListState(
        initialFirstVisibleItemIndex = restoredPage,
        initialFirstVisibleItemScrollOffset = restoredOffsetPx
    )
    val pagerState = rememberPagerState(
        initialPage = restoredPage,
        pageCount = { activeDoc.pageCount.coerceAtLeast(1) }
    )
    val coroutineScope = rememberCoroutineScope()
    val zoomScaleState = remember(activeDoc.id) { mutableFloatStateOf(settings.defaultZoom.coerceIn(1f, 2.5f)) }
    val panOffsetXState = remember(activeDoc.id) { mutableFloatStateOf(0f) }
    val panOffsetYState = remember(activeDoc.id) { mutableFloatStateOf(0f) }
    var pdfViewportSize by remember { mutableStateOf(IntSize.Zero) }
    var viewportBoundsInRoot by remember(activeDoc.id) { mutableStateOf(Rect.Zero) }
    val pageBoundsInRoot = remember(activeDoc.id) { mutableMapOf<Int, Rect>() }
    val zoomScale = zoomScaleState.floatValue
    val latestMaxZoom by rememberUpdatedState(settings.maxZoom.coerceIn(2.5f, 10.0f))
    val resetPdfZoom: () -> Unit = {
        zoomScaleState.floatValue = 1f
        panOffsetXState.floatValue = 0f
        panOffsetYState.floatValue = 0f
        pageBoundsInRoot.clear()
        onClearZoomedPageBitmap()
    }

    val placeSavedSignaturePreset: (String, Boolean) -> Unit = { presetJson, isInitials ->
        val obj = runCatching { JSONObject(presetJson) }.getOrNull()
        val kind = obj?.optString("kind", "vector") ?: "vector"
        val sigInk = readerState.activeColorArgb or 0xFF000000L
        val targetPage = activeDoc.currentPage
        if (kind == "typed" && obj != null) {
            val txt = obj.optString("text", "").trim()
            if (txt.isNotBlank()) {
                val styleJson = PdfTextStyleMeta(
                    fontFamily = obj.optString("font", "SERIF"),
                    fontSizeSp = if (isInitials) 18f else 20f,
                    isBold = obj.optBoolean("bold", false),
                    isItalic = obj.optBoolean("italic", true),
                    coverBackground = false
                ).toJson()
                val boxW = if (isInitials) 0.18f else 0.36f
                val boxH = 0.055f
                onAddAnnotation(
                    AnnotationType.FORM_FIELD,
                    (0.5f - boxW / 2f).coerceIn(0.03f, 0.94f - boxW),
                    (0.65f - boxH / 2f).coerceIn(0.03f, 0.94f - boxH),
                    boxW,
                    boxH,
                    "",
                    txt,
                    styleJson,
                    targetPage,
                    sigInk
                )
            }
        } else {
            val rawStrokes = obj?.optString("strokes", "") ?: presetJson
            val localStrokes = PdfCoreEngine.parseNormalizedStrokes(rawStrokes)
            if (localStrokes.isNotEmpty()) {
                val boxW = if (isInitials) 0.16f else 0.34f
                val boxH = if (isInitials) 0.075f else 0.12f
                val startX = (0.5f - boxW / 2f).coerceIn(0.03f, 0.96f - boxW)
                val startY = (0.65f - boxH / 2f).coerceIn(0.03f, 0.96f - boxH)
                val pageStrokes = localStrokes.map { stroke ->
                    stroke.map { (lx, ly) ->
                        (startX + lx * boxW).coerceIn(0f, 1f) to (startY + ly * boxH).coerceIn(0f, 1f)
                    }
                }
                val sw = obj?.optDouble("sw", 6.0)?.toFloat()?.coerceIn(3f, 10f) ?: 6f
                onAddAnnotation(
                    AnnotationType.SIGNATURE,
                    startX,
                    startY,
                    boxW,
                    boxH,
                    PdfCoreEngine.serializeNormalizedStrokes(pageStrokes),
                    if (isInitials) "Initials" else "Signed",
                    "sw:$sw",
                    targetPage,
                    sigInk
                )
            }
        }
    }

    val handlePageLongPress: (Int, Float, Float) -> Unit = { pIdx, x, y ->
        if (readerState.isFullScreenReader && settings.cleanFullScreenMode) {
            fullScreenMenuAnchor = Triple(pIdx, x, y)
        } else {
            onPdfWordLongPress(pIdx, x, y)
        }
    }

    val activeColorFilterMode = when {
        settings.pdfColorFilter != PdfColorFilterMode.NONE -> settings.pdfColorFilter
        settings.themeMode == AppThemeMode.AMOLED_NIGHT -> PdfColorFilterMode.AMOLED_NIGHT
        settings.themeMode == AppThemeMode.SEPIA -> PdfColorFilterMode.SEPIA
        else -> PdfColorFilterMode.NONE
    }
    val isAmoledNight = activeColorFilterMode == PdfColorFilterMode.AMOLED_NIGHT
    val isSepiaFilter = activeColorFilterMode == PdfColorFilterMode.SEPIA
    val pdfColorFilter: ColorFilter? = remember(activeColorFilterMode, settings.nightWarmth) {
        resolvePdfColorFilter(activeColorFilterMode, settings.nightWarmth)
    }
    val effectiveScrollMode = settings.pdfScrollMode
    val isPdfDocument = activeDoc.format == DocFormat.PDF.name
    val isInPlacePdfTranslate = readerState.isWholeViewTranslated && isPdfDocument && !readerState.isReflowMode
    val tapVocabEffective = readerState.isTapVocabEnabled && !isAnyToolModeOpen && readerState.activeTool == EditorToolMode.NONE

    val currentTileScrollIndex = when (effectiveScrollMode) {
        PdfScrollMode.VERTICAL_CONTINUOUS -> verticalListState.firstVisibleItemIndex
        PdfScrollMode.HORIZONTAL_SWIPE -> pagerState.currentPage
        else -> activeDoc.currentPage
    }
    val currentTileScrollOffset = when (effectiveScrollMode) {
        PdfScrollMode.VERTICAL_CONTINUOUS -> verticalListState.firstVisibleItemScrollOffset
        PdfScrollMode.SINGLE_PAGE -> pageScrollState.value
        PdfScrollMode.HORIZONTAL_SWIPE -> (pagerState.currentPageOffsetFraction * 1000f).toInt()
        else -> 0
    }
    val tileOverlayAllowed = isPdfDocument &&
        !readerState.isReflowMode &&
        zoomScale > 1.08f &&
        !isAnyToolModeOpen &&
        selectedAnnotationId == null &&
        pendingNotePlacement == null &&
        !readerState.showWordActionMenu &&
        !isDraggingSelectionHandle &&
        !isInPlacePdfTranslate &&
        !settings.autoCropMargins &&
        effectiveScrollMode != PdfScrollMode.BOOK_SPREAD

    LaunchedEffect(
        activeDoc.id,
        zoomScale,
        panOffsetXState.floatValue,
        panOffsetYState.floatValue,
        currentTileScrollIndex,
        currentTileScrollOffset,
        pdfViewportSize,
        tileOverlayAllowed,
        settings.contrastBooster,
        activeColorFilterMode
    ) {
        if (!tileOverlayAllowed || pdfViewportSize.width <= 0 || pdfViewportSize.height <= 0) {
            if (zoomScale <= 1.06f) {
                pageBoundsInRoot.clear()
                onClearZoomedPageBitmap()
            } else {
                onClearZoomedPageTile()
            }
            return@LaunchedEffect
        }
        onClearZoomedPageTile()
        delay(110L)
        val vp = viewportBoundsInRoot
        if (vp.width < 16f || vp.height < 16f) return@LaunchedEffect

        // Pick the page covering the largest area of the visible viewport
        var bestPageIdx = -1
        var bestArea = 0f
        var bestPageRect = Rect.Zero
        var bestInter = Rect.Zero
        for ((pIdx, pr) in pageBoundsInRoot.toMap()) {
            if (pr.width < 16f || pr.height < 16f) continue
            val il = maxOf(pr.left, vp.left)
            val it = maxOf(pr.top, vp.top)
            val ir = minOf(pr.right, vp.right)
            val ib = minOf(pr.bottom, vp.bottom)
            if (ir > il + 4f && ib > it + 4f) {
                val area = (ir - il) * (ib - it)
                if (area > bestArea) {
                    bestArea = area
                    bestPageIdx = pIdx
                    bestPageRect = pr
                    bestInter = Rect(il, it, ir, ib)
                }
            }
        }
        if (bestPageIdx < 0) return@LaunchedEffect

        val nL = ((bestInter.left - bestPageRect.left) / bestPageRect.width).coerceIn(0f, 0.999f)
        val nT = ((bestInter.top - bestPageRect.top) / bestPageRect.height).coerceIn(0f, 0.999f)
        val nR = ((bestInter.right - bestPageRect.left) / bestPageRect.width).coerceIn(nL + 0.001f, 1f)
        val nB = ((bestInter.bottom - bestPageRect.top) / bestPageRect.height).coerceIn(nT + 0.001f, 1f)
        onRequestZoomedPageTile(
            bestPageIdx,
            nL,
            nT,
            nR,
            nB,
            bestInter.left - vp.left,
            bestInter.top - vp.top,
            bestInter.width,
            bestInter.height,
            zoomScale,
            panOffsetXState.floatValue,
            panOffsetYState.floatValue,
            currentTileScrollIndex,
            currentTileScrollOffset
        )
    }

    LaunchedEffect(isAnyToolModeOpen) {
        if (isAnyToolModeOpen) {
            onDismissWordLookup()
        } else {
            val currentSel = selectedAnnotationId?.let { id -> annotations.firstOrNull { it.id == id } }
            val isComment = currentSel?.type == AnnotationType.STICKY_NOTE.name ||
                currentSel?.type == AnnotationType.SHAPE_CALLOUT.name
            if (!isComment) {
                selectedAnnotationId = null
            }
        }
    }

    BackHandler(enabled = selectedAnnotationId != null && !isAnyToolModeOpen && pendingNotePlacement == null) {
        selectedAnnotationId = null
    }

    BackHandler(enabled = showInPdfSearch && !isAnyToolModeOpen) {
        showInPdfSearch = false
        pdfSearchQuery = ""
        pdfSearchMatchIdx = 0
        onClearDocumentSearch()
    }

    BackHandler(enabled = pendingNotePlacement != null) {
        pendingNotePlacement = null
        editingCommentAnnotation = null
        textBoxInput = ""
    }

    BackHandler(enabled = readerState.showWordActionMenu) {
        isDraggingSelectionHandle = false
        onDismissWordActionMenu()
    }

    BackHandler(enabled = isAnyToolModeOpen) {
        selectedAnnotationId = null
        onCloseToolSection()
    }

    LaunchedEffect(activeDoc.id) {
        val target = (savedScrollOffset?.first ?: activeDoc.currentPage).coerceIn(0, maxPageIdx)
        val offset = if (savedScrollOffset?.first == target) savedScrollOffset.second.coerceAtLeast(0) else 0
        verticalListState.scrollToItem(target, offset)
        pagerState.scrollToPage(target)
    }

    LaunchedEffect(verticalListState, activeDoc.id, effectiveScrollMode) {
        if (effectiveScrollMode == PdfScrollMode.VERTICAL_CONTINUOUS) {
            snapshotFlow { verticalListState.firstVisibleItemIndex to verticalListState.firstVisibleItemScrollOffset }
                .distinctUntilChanged()
                .collect { (idx, offsetPx) ->
                    onVisiblePageChanged(idx, offsetPx)
                }
        }
    }

    LaunchedEffect(pagerState, activeDoc.id, effectiveScrollMode) {
        if (effectiveScrollMode == PdfScrollMode.HORIZONTAL_SWIPE) {
            snapshotFlow { pagerState.currentPage }
                .distinctUntilChanged()
                .collect { idx ->
                    onVisiblePageChanged(idx, 0)
                }
        }
    }

    // Always persist exact open page & scroll pixel offset when leaving Reader (e.g., to Home or Vocabulary)
    DisposableEffect(activeDoc.id, effectiveScrollMode) {
        onDispose {
            when (effectiveScrollMode) {
                PdfScrollMode.VERTICAL_CONTINUOUS -> onSaveScrollPosition(
                    activeDoc.id,
                    verticalListState.firstVisibleItemIndex,
                    verticalListState.firstVisibleItemScrollOffset
                )
                PdfScrollMode.HORIZONTAL_SWIPE -> onSaveScrollPosition(activeDoc.id, pagerState.currentPage, 0)
                else -> onSaveScrollPosition(activeDoc.id, activeDoc.currentPage, 0)
            }
        }
    }

    val hostView = LocalView.current
    DisposableEffect(readerState.isAutoScrolling, hostView) {
        if (readerState.isAutoScrolling) {
            hostView.keepScreenOn = true
        }
        onDispose {
            hostView.keepScreenOn = false
        }
    }

    val latestAutoScrollSpeed by rememberUpdatedState(settings.autoScrollSpeed)
    val latestCurrentPage by rememberUpdatedState(activeDoc.currentPage)
    val latestPageCount by rememberUpdatedState(activeDoc.pageCount.coerceAtLeast(1))
    val latestToggleAutoScroll by rememberUpdatedState(onToggleAutoScroll)

    LaunchedEffect(
        readerState.isAutoScrolling,
        effectiveScrollMode,
        readerState.isReflowMode,
        readerState.isFullScreenReader,
        activeDoc.id
    ) {
        if (!readerState.isAutoScrolling) return@LaunchedEffect
        // LiquidReflowReader & WholeViewTranslatedReader run their own smooth LazyColumn auto-scroll loops
        if (readerState.isReflowMode || (readerState.isWholeViewTranslated && !isPdfDocument)) return@LaunchedEffect

        var endReachedFrames = 0
        var elapsedFitPageMs = 0f
        var lastFrameNanos = 0L

        while (true) {
            val speed = latestAutoScrollSpeed.coerceIn(0.4f, 3.0f)
            when (effectiveScrollMode) {
                PdfScrollMode.VERTICAL_CONTINUOUS -> {
                    val frameNanos = withFrameNanos { it }
                    val dtSec = if (lastFrameNanos == 0L) 0.016f
                    else ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                    lastFrameNanos = frameNanos

                    if (verticalListState.isScrollInProgress) {
                        endReachedFrames = 0
                        continue
                    }

                    val deltaPx = (115f * speed * dtSec).coerceAtLeast(0.6f)
                    val curScale = zoomScaleState.floatValue
                    var pannedZoomed = false
                    if (curScale > 1.02f) {
                        val vh = pdfViewportSize.height.toFloat().coerceAtLeast(1f)
                        val maxPanY = ((vh * (curScale - 1f)) / 2f).coerceAtLeast(0f)
                        if (panOffsetYState.floatValue > -maxPanY + 0.5f) {
                            panOffsetYState.floatValue = (panOffsetYState.floatValue - deltaPx).coerceAtLeast(-maxPanY)
                            pannedZoomed = true
                        }
                    }

                    if (pannedZoomed) {
                        endReachedFrames = 0
                    } else {
                        val scrollStep = if (curScale > 1.02f) deltaPx / curScale else deltaPx
                        val consumed = runCatching { verticalListState.scrollBy(scrollStep) }
                            .getOrElse { verticalListState.dispatchRawDelta(scrollStep) }
                        val atLastPage = verticalListState.firstVisibleItemIndex >= (latestPageCount - 1).coerceAtLeast(0)
                        if (consumed < 0.1f && !verticalListState.canScrollForward && atLastPage) {
                            endReachedFrames++
                            if (endReachedFrames >= 60) {
                                latestToggleAutoScroll()
                                break
                            }
                        } else {
                            endReachedFrames = 0
                        }
                    }
                }

                PdfScrollMode.HORIZONTAL_SWIPE -> {
                    lastFrameNanos = 0L
                    val stepDelayMs = (4800f / speed).toLong().coerceIn(1500L, 12000L)
                    delay(stepDelayMs)
                    val nextPage = pagerState.currentPage + 1
                    if (nextPage < latestPageCount) {
                        runCatching { pagerState.animateScrollToPage(nextPage) }
                        onGoToPage(nextPage)
                    } else {
                        latestToggleAutoScroll()
                        break
                    }
                }

                PdfScrollMode.SINGLE_PAGE, PdfScrollMode.BOOK_SPREAD -> {
                    val frameNanos = withFrameNanos { it }
                    val dtSec = if (lastFrameNanos == 0L) 0.016f
                    else ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                    lastFrameNanos = frameNanos

                    val pageStep = if (effectiveScrollMode == PdfScrollMode.BOOK_SPREAD) 2 else 1
                    val curScale = zoomScaleState.floatValue
                    val deltaPx = (115f * speed * dtSec).coerceAtLeast(0.6f)
                    var pannedZoomed = false
                    if (curScale > 1.02f) {
                        val vh = pdfViewportSize.height.toFloat().coerceAtLeast(1f)
                        val maxPanY = ((vh * (curScale - 1f)) / 2f).coerceAtLeast(0f)
                        if (panOffsetYState.floatValue > -maxPanY + 0.5f) {
                            panOffsetYState.floatValue = (panOffsetYState.floatValue - deltaPx).coerceAtLeast(-maxPanY)
                            pannedZoomed = true
                        }
                    }

                    if (pannedZoomed) {
                        endReachedFrames = 0
                        elapsedFitPageMs = 0f
                    } else {
                        val maxScroll = pageScrollState.maxValue
                        if (maxScroll > 4) {
                            elapsedFitPageMs = 0f
                            val scrollStep = if (curScale > 1.02f) deltaPx / curScale else deltaPx
                            val consumed = runCatching { pageScrollState.scrollBy(scrollStep) }
                                .getOrElse { pageScrollState.dispatchRawDelta(scrollStep) }
                            if (consumed < 0.1f && pageScrollState.value >= maxScroll - 2) {
                                endReachedFrames++
                                if (endReachedFrames >= 45) {
                                    endReachedFrames = 0
                                    val nextPage = latestCurrentPage + pageStep
                                    if (nextPage < latestPageCount) {
                                        onGoToPage(nextPage)
                                        runCatching { pageScrollState.scrollTo(0) }
                                        if (curScale > 1.02f) {
                                            val vh = pdfViewportSize.height.toFloat().coerceAtLeast(1f)
                                            panOffsetYState.floatValue = ((vh * (curScale - 1f)) / 2f).coerceAtLeast(0f)
                                        }
                                        delay(350L)
                                        lastFrameNanos = 0L
                                    } else {
                                        latestToggleAutoScroll()
                                        break
                                    }
                                }
                            } else {
                                endReachedFrames = 0
                            }
                        } else {
                            // Whole page fits on screen vertically (common in Full Screen): advance after reading interval
                            val pageIntervalMs = (4500f / speed).coerceIn(1500f, 12000f)
                            elapsedFitPageMs += dtSec * 1000f
                            if (elapsedFitPageMs >= pageIntervalMs) {
                                elapsedFitPageMs = 0f
                                val nextPage = latestCurrentPage + pageStep
                                if (nextPage < latestPageCount) {
                                    onGoToPage(nextPage)
                                } else {
                                    latestToggleAutoScroll()
                                    break
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val currentPageAnnotations = remember(annotations, activeDoc.currentPage) {
        annotations.filter { it.pageIndex == activeDoc.currentPage }
    }
    val currentPageVoiceNotes = remember(voiceNotes, activeDoc.currentPage) {
        voiceNotes.filter { it.pageIndex == activeDoc.currentPage }
    }

    val jumpToPage: (Int) -> Unit = { targetPage ->
        val clamped = targetPage.coerceIn(0, (activeDoc.pageCount - 1).coerceAtLeast(0))
        onGoToPage(clamped)
        coroutineScope.launch {
            if (effectiveScrollMode == PdfScrollMode.VERTICAL_CONTINUOUS) {
                verticalListState.animateScrollToItem(clamped)
            } else if (effectiveScrollMode == PdfScrollMode.HORIZONTAL_SWIPE) {
                pagerState.animateScrollToPage(clamped)
            }
        }
    }

    val jumpToPageInstant: (Int) -> Unit = { targetPage ->
        val clamped = targetPage.coerceIn(0, (activeDoc.pageCount - 1).coerceAtLeast(0))
        onGoToPage(clamped)
        coroutineScope.launch {
            runCatching { pageScrollState.scrollTo(0) }
            if (effectiveScrollMode == PdfScrollMode.VERTICAL_CONTINUOUS) {
                verticalListState.scrollToItem(clamped)
            } else if (effectiveScrollMode == PdfScrollMode.HORIZONTAL_SWIPE) {
                pagerState.scrollToPage(clamped)
            }
        }
    }

    val canvasBackground = when (activeColorFilterMode) {
        PdfColorFilterMode.AMOLED_NIGHT -> Color.Black
        PdfColorFilterMode.SEPIA -> sepiaPaperColor(settings.nightWarmth)
        PdfColorFilterMode.NONE -> MaterialTheme.colorScheme.background
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBackground)
    ) {
        val isTablet = maxWidth >= 600.dp
        val isWideTablet = maxWidth >= 840.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(canvasBackground)
        ) {
        val isReadAloudActive = audioState.sentences.isNotEmpty()
        val selectedTextAnn = remember(annotations, selectedAnnotationId) {
            annotations.firstOrNull { ann ->
                ann.id == selectedAnnotationId && ann.type in setOf(
                    AnnotationType.EDIT_TEXT.name,
                    AnnotationType.FORM_FIELD.name,
                    AnnotationType.TEXT_BOX.name
                )
            }
        }

        if (!readerState.isFullScreenReader) {
            if (isAnyToolModeOpen && !isReadAloudActive) {
                ReaderModeTopBar(
                    section = activeToolSection,
                    canUndo = annotations.isNotEmpty(),
                    onDone = {
                        selectedAnnotationId = null
                        onCloseToolSection()
                    },
                    onUndo = onUndoAnnotation,
                    onSavePdf = onSaveEditsToPdf
                )
            } else if (showInPdfSearch) {
                // Full-Width In-PDF Search Top Bar with live OCR word highlighting across all pages
                val searchMatches = readerState.searchMatches
                val activeMatchIdx = readerState.currentSearchMatchIndex.coerceIn(0, (searchMatches.size - 1).coerceAtLeast(0))
                val searchFocusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) {
                    try {
                        searchFocusRequester.requestFocus()
                    } catch (_: Exception) {
                    }
                }
                LaunchedEffect(searchMatches.size, activeMatchIdx) {
                    val targetMatch = searchMatches.getOrNull(activeMatchIdx)
                    if (targetMatch != null && targetMatch.pageIndex != activeDoc.currentPage) {
                        jumpToPage(targetMatch.pageIndex)
                    }
                }
                Surface(
                    color = if (isAmoledNight) Color(0xFF0A0A0C) else MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    showInPdfSearch = false
                                    pdfSearchQuery = ""
                                    pdfSearchMatchIdx = 0
                                    onClearDocumentSearch()
                                },
                                modifier = Modifier.size(44.dp).testTag("reader_search_back_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Close search",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 6.dp)
                            ) {
                                BasicTextField(
                                    value = pdfSearchQuery,
                                    onValueChange = { nextQ ->
                                        pdfSearchQuery = nextQ
                                        onSearchDocument(nextQ)
                                    },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.titleMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = {
                                            if (searchMatches.isNotEmpty()) {
                                                onStepSearchMatch(1)?.let { jumpToPage(it) }
                                            } else if (pdfSearchQuery.isNotBlank()) {
                                                onSearchDocument(pdfSearchQuery)
                                            }
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(searchFocusRequester)
                                        .testTag("reader_search_input"),
                                    decorationBox = { inner ->
                                        Box(modifier = Modifier.padding(vertical = 6.dp)) {
                                            if (pdfSearchQuery.isEmpty()) {
                                                Text(
                                                    text = "Find in document",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            inner()
                                        }
                                    }
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    thickness = 1.dp
                                )
                            }
                            if (pdfSearchQuery.isBlank()) {
                                IconButton(
                                    onClick = onLaunchVoiceSearch,
                                    modifier = Modifier.size(44.dp).testTag("reader_search_mic_button")
                                ) {
                                    Icon(
                                        Icons.Default.Mic,
                                        contentDescription = "Voice search",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            } else {
                                if (readerState.isSearchingDocument) {
                                    CircularProgressIndicator(
                                        modifier = Modifier
                                            .padding(end = 4.dp)
                                            .size(14.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                                Text(
                                    text = if (searchMatches.isEmpty()) {
                                        if (readerState.isSearchingDocument) "…" else "0/0"
                                    } else {
                                        "${activeMatchIdx + 1}/${searchMatches.size}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                IconButton(
                                    enabled = searchMatches.isNotEmpty(),
                                    onClick = {
                                        onStepSearchMatch(-1)?.let { jumpToPage(it) }
                                    },
                                    modifier = Modifier.size(36.dp).testTag("reader_search_prev_button")
                                ) {
                                    Icon(Icons.Default.ChevronLeft, contentDescription = "Previous match")
                                }
                                IconButton(
                                    enabled = searchMatches.isNotEmpty(),
                                    onClick = {
                                        onStepSearchMatch(1)?.let { jumpToPage(it) }
                                    },
                                    modifier = Modifier.size(36.dp).testTag("reader_search_next_button")
                                ) {
                                    Icon(Icons.Default.ChevronRight, contentDescription = "Next match")
                                }
                                IconButton(
                                    onClick = {
                                        pdfSearchQuery = ""
                                        pdfSearchMatchIdx = 0
                                        onClearDocumentSearch()
                                    },
                                    modifier = Modifier.size(36.dp).testTag("reader_search_clear_button")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    }
                }
            } else {
                // Clean Reader Top Bar (iPad Adobe layout shows compact title + page badge on tablets)
                Surface(
                    color = if (isAmoledNight) Color(0xFF080808) else MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Back Arrow
                        IconButton(
                            onClick = onBackFromReader,
                            modifier = Modifier.size(42.dp).testTag("reader_back_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Library",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (settings.showReadAloudButton) {
                            VerticalDivider(
                                modifier = Modifier
                                    .height(22.dp)
                                    .padding(horizontal = 4.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )

                            // Minimalist Adobe-Style Read Aloud Pill Toggle Switch
                            ReadAloudPillToggle(
                                isActive = isReadAloudActive,
                                onToggle = {
                                    if (isReadAloudActive) {
                                        onAudioStop()
                                    } else {
                                        onStartReadAloud()
                                    }
                                },
                                modifier = Modifier
                                    .padding(start = 4.dp)
                                    .testTag("reader_read_aloud_button")
                            )
                        }

                        if (isTablet) {
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = activeDoc.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = { showGoToPageDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Text(
                                    text = "${activeDoc.currentPage + 1} / ${activeDoc.pageCount}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }

                        // Tap-to-Vocabulary ON/OFF toggle (ABC — clean green when enabled, grey when disabled)
                        if (settings.showVocabButton) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        onClick = onToggleTapVocab,
                                        onLongClick = onOpenVocabularyTab
                                    )
                                    .testTag("reader_vocab_quick_button")
                            ) {
                                Icon(
                                    Icons.Default.Abc,
                                    contentDescription = if (tapVocabEffective) "Tap-to-Vocabulary ON" else "Tap-to-Vocabulary OFF",
                                    tint = if (tapVocabEffective) Color(0xFF22C55E) else Color(0xFF8E9196),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        // Full Screen
                        if (settings.showFullScreenButton) {
                            IconButton(
                                onClick = onToggleFullScreenReader,
                                modifier = Modifier.size(42.dp).testTag("reader_fullscreen_button")
                            ) {
                                Icon(
                                    Icons.Default.Fullscreen,
                                    contentDescription = "Full Screen",
                                    tint = Color(0xFF6366F1)
                                )
                            }
                        }

                        // Reflow / Liquid Mode toggle
                        if (settings.showReflowButton) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (readerState.isReflowMode) Color(0xFF14B8A6).copy(alpha = 0.18f)
                                        else Color.Transparent
                                    )
                                    .clickable(onClick = onToggleReflow)
                                    .testTag("reader_reflow_button")
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_reflow_mode),
                                    contentDescription = if (readerState.isReflowMode) "Exit Reflow / Liquid Mode" else "Reflow / Liquid Mode",
                                    tint = if (readerState.isReflowMode) Color(0xFF14B8A6) else Color(0xFF0D9488),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        // Translate PDF in-place
                        if (settings.showTranslateButton) {
                            IconButton(
                                onClick = onToggleWholeViewTranslation,
                                modifier = Modifier.size(42.dp).testTag("reader_whole_translate_button")
                            ) {
                                Icon(
                                    Icons.Default.Translate,
                                    contentDescription = "Translate PDF",
                                    tint = if (readerState.isWholeViewTranslated) Color(0xFF38BDF8) else Color(0xFF0EA5E9)
                                )
                            }
                        }

                        // View & Kindle Settings
                        if (settings.showViewSettingsButton) {
                            IconButton(
                                onClick = { showViewSettingsSheet = true },
                                modifier = Modifier.size(42.dp).testTag("reader_view_settings_button")
                            ) {
                                Icon(
                                    Icons.Default.AutoStories,
                                    contentDescription = "View & Kindle settings",
                                    tint = Color(0xFFF59E0B)
                                )
                            }
                        }

                        // Search inside PDF
                        if (settings.showSearchButton) {
                            IconButton(
                                onClick = { showInPdfSearch = true },
                                modifier = Modifier.size(42.dp).testTag("reader_search_button")
                            ) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = "Search in PDF",
                                    tint = Color(0xFF8B5CF6)
                                )
                            }
                        }

                        // More Document Options (always visible so hidden toolbar actions remain reachable)
                        IconButton(
                            onClick = { showOptionsSheet = true },
                            modifier = Modifier.size(40.dp).testTag("reader_options_sheet_button")
                        ) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "More options",
                                tint = Color(0xFFEC4899)
                            )
                        }
                    }
                }
            }

            // Compact In-Place Translation Overlay Control Bar (preserves PDF layout underneath!)
            if (isInPlacePdfTranslate) {
                InPlaceTranslationOverlayBar(
                    activeLang = readerState.wholeViewTranslationLanguage ?: settings.language,
                    isTranslating = readerState.isTranslatingWholeView,
                    progressLabel = readerState.translationProgressLabel,
                    onSelectLanguage = onChangeWholeViewTranslationLang,
                    onCloseOverlay = onToggleWholeViewTranslation
                )
            }

            // Voice notes strip for current page if any exist
            if (currentPageVoiceNotes.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(currentPageVoiceNotes, key = { it.id }) { note ->
                        val playing = readerState.playingVoiceNoteId == note.id
                        AssistChip(
                            onClick = { onPlayVoiceNote(note) },
                            label = { Text("${note.title} (${note.durationSec}s)") },
                            leadingIcon = {
                                Icon(
                                    if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Play voice note",
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete voice note",
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onDeleteVoiceNote(note) }
                                )
                            }
                        )
                    }
                }
            }
        }

        if (readerState.isSavingPdfChanges) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    "Saving changes into PDF…",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // 3. Main Document Workspace (Adobe iPad-style left vertical tool rail + centered PDF + optional Pages panel on tablets)
        val showTabletSideRail = isTablet && !readerState.isFullScreenReader && !isReadAloudActive
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(canvasBackground)
        ) {
            if (showTabletSideRail) {
                TabletReaderLeftToolRail(
                    activeToolSection = activeToolSection,
                    activeTool = readerState.activeTool,
                    activeColorArgb = readerState.activeColorArgb,
                    activeStrokeWidth = readerState.activeStrokeWidth,
                    snapToShapeEnabled = readerState.snapToShapeEnabled,
                    isRecordingVoice = readerState.isRecordingVoiceNote,
                    isAmoledNight = isAmoledNight,
                    showOutlineToggle = isWideTablet && activeDoc.pageCount > 1,
                    isOutlinePanelOpen = showTabletOutlinePanel,
                    onToggleOutlinePanel = { showTabletOutlinePanel = !showTabletOutlinePanel },
                    onOpenToolSection = onOpenToolSection,
                    onOpenMoreTools = { showMoreToolsSheet = true },
                    onSelectEditorTool = onSelectEditorTool,
                    onSelectEditorColor = onSelectEditorColor,
                    onSelectStrokeWidth = onSelectStrokeWidth,
                    onToggleSnapToShape = onToggleSnapToShape,
                    onAddSignatureClick = {
                        pendingSignaturePos = PendingSignatureTarget(activeDoc.currentPage, 0.5f, 0.65f, isInitials = false)
                    },
                    onAddInitialsClick = {
                        pendingSignaturePos = PendingSignatureTarget(activeDoc.currentPage, 0.5f, 0.65f, isInitials = true)
                    },
                    savedSignatureJson = settings.savedSignatureJson,
                    savedInitialsJson = settings.savedInitialsJson,
                    onPlaceSavedSignature = { placeSavedSignaturePreset(settings.savedSignatureJson, false) },
                    onPlaceSavedInitials = { placeSavedSignaturePreset(settings.savedInitialsJson, true) },
                    onClearSavedSignature = { onSaveSignaturePreset("", false) },
                    onClearSavedInitials = { onSaveSignaturePreset("", true) },
                    onOpenStampPicker = {
                        pendingStampPos = Triple(activeDoc.currentPage, 0.5f, 0.5f)
                    },
                    onToggleVoiceComment = onToggleVoiceRecord,
                    onSelectAddText = {
                        selectedAnnotationId = null
                        onSelectEditorTool(EditorToolMode.EDIT_TEXT)
                    },
                    onSelectAddImage = {
                        selectedAnnotationId = null
                        onSelectEditorTool(EditorToolMode.IMAGE)
                        onInsertImageAt(activeDoc.currentPage, 0.5f, 0.45f)
                    }
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(canvasBackground)
            ) {
            val primaryPaneContent: @Composable (Modifier) -> Unit = { paneModifier ->
                Box(modifier = paneModifier) {
                    if (readerState.isWholeViewTranslated && !isPdfDocument) {
                        // Text-only documents (DOCX/EPUB/TXT) translated view
                        WholeViewTranslatedReader(
                            activeDoc = activeDoc,
                            readerState = readerState,
                            fontSizeSp = settings.reflowFontSizeSp,
                            colorFilterMode = activeColorFilterMode,
                            nightWarmth = settings.nightWarmth,
                            isAutoScrolling = readerState.isAutoScrolling,
                            autoScrollSpeed = settings.autoScrollSpeed,
                            onStopAutoScroll = {
                                if (readerState.isAutoScrolling) onToggleAutoScroll()
                            },
                            onSelectLanguage = onChangeWholeViewTranslationLang,
                            onEnsurePageTranslated = onEnsurePageTranslated,
                            onCloseTranslatedView = onToggleWholeViewTranslation,
                            onVisiblePageChanged = { idx -> onVisiblePageChanged(idx, 0) },
                            onWordTap = { word ->
                                if (wordLookup != null) {
                                    onDismissWordLookup()
                                } else {
                                    onWordTap(word)
                                }
                            }
                        )
                    } else if (readerState.isReflowMode || (readerState.currentPageBitmap == null && readerState.pageBitmaps.isEmpty())) {
                        // Reflow / Liquid Mode continuous reader with live typography controls & on-demand OCR
                        LiquidReflowReader(
                            activeDoc = activeDoc,
                            readerState = readerState,
                            fontSizeSp = settings.reflowFontSizeSp,
                            lineSpacing = settings.reflowLineSpacing,
                            useSerif = settings.reflowUseSerif,
                            colorFilterMode = activeColorFilterMode,
                            nightWarmth = settings.nightWarmth,
                            isFullScreen = readerState.isFullScreenReader,
                            isAutoScrolling = readerState.isAutoScrolling,
                            autoScrollSpeed = settings.autoScrollSpeed,
                            onStopAutoScroll = {
                                if (readerState.isAutoScrolling) onToggleAutoScroll()
                            },
                            searchQuery = if (showInPdfSearch) pdfSearchQuery else readerState.searchQuery,
                            activeReadingPageIndex = if (audioState.readingDocId == activeDoc.id && audioState.sentences.isNotEmpty()) audioState.readingPageIndex else null,
                            activeSpokenWord = if (audioState.readingDocId == activeDoc.id && audioState.sentences.isNotEmpty()) audioState.activeSpokenWord else "",
                            tapVocabEnabled = tapVocabEffective,
                            hasActiveWordLookup = wordLookup != null,
                            onDismissWordLookup = onDismissWordLookup,
                            onDoubleTapFullScreen = onToggleFullScreenReader,
                            onLongPressMenu = {
                                if (readerState.isFullScreenReader) {
                                    fullScreenMenuAnchor = Triple(activeDoc.currentPage, 0.5f, 0.5f)
                                }
                            },
                            onSetFontSize = onSetReflowFontSize,
                            onSetLineSpacing = onSetReflowLineSpacing,
                            onSetUseSerif = onSetReflowUseSerif,
                            onSelectColorFilter = onSetPdfColorFilter,
                            onEnsurePageReflow = onEnsurePageReflow,
                            onVisiblePageChanged = { idx -> onVisiblePageChanged(idx, 0) },
                            onWordTap = onWordTap,
                            onExitReflow = {
                                if (readerState.isReflowMode) onToggleReflow()
                            }
                        )
                    } else {
                        val canScrollPages = readerState.activeTool == EditorToolMode.NONE &&
                            zoomScale <= 1.02f &&
                            !isDraggingSelectionHandle
                        val currentScrollMode by rememberUpdatedState(effectiveScrollMode)
                        val currentActiveTool by rememberUpdatedState(readerState.activeTool)
                        val latestDraggingSelectionHandle by rememberUpdatedState(isDraggingSelectionHandle)
                        val onDoubleTapViewport: () -> Unit = {
                            if (zoomScaleState.floatValue > 1.05f) {
                                resetPdfZoom()
                            } else {
                                onToggleFullScreenReader()
                            }
                        }
                        val openFoxitEditAt: (Int, Float, Float, AnnotationType) -> Unit = { pIdx, x, y, targetType ->
                            // Direct inline PDF text editing: auto-picks PDF font, size, paper mask & ink without changing layout or opening a doc/popup!
                            onCreateInlineTextEditAt(pIdx, x, y, targetType) { newId ->
                                selectedAnnotationId = newId
                            }
                        }
                        val openEditExisting: (AnnotationEntity) -> Unit = { ann ->
                            val type = AnnotationType.entries.firstOrNull { it.name == ann.type } ?: AnnotationType.TEXT_BOX
                            if (type == AnnotationType.STICKY_NOTE || type == AnnotationType.SHAPE_CALLOUT) {
                                editingCommentAnnotation = ann
                                textBoxInput = ann.textContent
                                pendingNotePlacement = ann.pageIndex to Triple(type, ann.xNorm, ann.yNorm)
                            } else {
                                pendingFoxitEdit = PendingFoxitTextEdit(
                                    pageIndex = ann.pageIndex,
                                    type = type,
                                    existingAnnotation = ann,
                                    xNorm = ann.xNorm,
                                    yNorm = ann.yNorm,
                                    widthNorm = ann.widthNorm,
                                    heightNorm = ann.heightNorm,
                                    initialText = ann.textContent,
                                    initialStyle = PdfTextStyleMeta.fromJson(ann.extraPathOrLabel),
                                    initialInkColorArgb = ann.colorArgb or 0xFF000000L
                                )
                            }
                        }

                        val latestWordLookup by rememberUpdatedState(wordLookup)
                        val latestDismissWordLookup by rememberUpdatedState(onDismissWordLookup)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clipToBounds()
                                .onSizeChanged { pdfViewportSize = it }
                                .onGloballyPositioned { viewportBoundsInRoot = it.boundsInRoot() }
                                .pointerInput(activeDoc.id) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                        val downPos = down.position
                                        var wasMultiTouch = false
                                        var isPanningSingleFinger = false
                                        var movedBeyondSlop = false
                                        var totalSingleDrag = Offset.Zero
                                        val touchSlop = viewConfiguration.touchSlop

                                        do {
                                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                            val pressedChanges = event.changes.filter { it.pressed }
                                            if (!movedBeyondSlop) {
                                                val anyMoved = event.changes.any { (it.position - downPos).getDistance() > touchSlop }
                                                if (anyMoved) movedBeyondSlop = true
                                            }

                                            if (pressedChanges.size >= 2) {
                                                wasMultiTouch = true
                                                isPanningSingleFinger = false
                                                val zoomChange = event.calculateZoom()
                                                val panChange = event.calculatePan()
                                                val centroid = event.calculateCentroid(useCurrent = false)
                                                val oldScale = zoomScaleState.floatValue
                                                val newScale = (oldScale * zoomChange).coerceIn(1f, latestMaxZoom)

                                                val vw = pdfViewportSize.width.toFloat().coerceAtLeast(1f)
                                                val vh = pdfViewportSize.height.toFloat().coerceAtLeast(1f)
                                                val centerX = vw / 2f
                                                val centerY = vh / 2f

                                                if (newScale <= 1.01f) {
                                                    zoomScaleState.floatValue = 1f
                                                    panOffsetXState.floatValue = 0f
                                                    panOffsetYState.floatValue = 0f
                                                } else {
                                                    val ratio = newScale / oldScale
                                                    val maxPanX = ((vw * (newScale - 1f)) / 2f).coerceAtLeast(0f)
                                                    val maxPanY = ((vh * (newScale - 1f)) / 2f).coerceAtLeast(0f)
                                                    val focusShiftX = (centroid.x - centerX) * (1f - ratio)
                                                    val focusShiftY = (centroid.y - centerY) * (1f - ratio)
                                                    zoomScaleState.floatValue = newScale
                                                    panOffsetXState.floatValue = (panOffsetXState.floatValue * ratio + focusShiftX + panChange.x)
                                                        .coerceIn(-maxPanX, maxPanX)
                                                    panOffsetYState.floatValue = (panOffsetYState.floatValue * ratio + focusShiftY + panChange.y)
                                                        .coerceIn(-maxPanY, maxPanY)
                                                }
                                                event.changes.forEach { it.consume() }
                                            } else if (wasMultiTouch && pressedChanges.size == 1) {
                                                event.changes.forEach { it.consume() }
                                            } else if (
                                                !wasMultiTouch &&
                                                !latestDraggingSelectionHandle &&
                                                pressedChanges.size == 1 &&
                                                zoomScaleState.floatValue > 1.02f &&
                                                currentActiveTool == EditorToolMode.NONE
                                            ) {
                                                val pan = event.calculatePan()
                                                if (!isPanningSingleFinger) {
                                                    totalSingleDrag += pan
                                                    if (totalSingleDrag.getDistance() > touchSlop) {
                                                        isPanningSingleFinger = true
                                                    }
                                                }
                                                if (isPanningSingleFinger && pan != Offset.Zero) {
                                                    val scale = zoomScaleState.floatValue
                                                    val vw = pdfViewportSize.width.toFloat().coerceAtLeast(1f)
                                                    val vh = pdfViewportSize.height.toFloat().coerceAtLeast(1f)
                                                    val maxPanX = ((vw * (scale - 1f)) / 2f).coerceAtLeast(0f)
                                                    val maxPanY = ((vh * (scale - 1f)) / 2f).coerceAtLeast(0f)

                                                    val prevX = panOffsetXState.floatValue
                                                    val prevY = panOffsetYState.floatValue
                                                    val nextX = (prevX + pan.x).coerceIn(-maxPanX, maxPanX)
                                                    val nextY = (prevY + pan.y).coerceIn(-maxPanY, maxPanY)
                                                    val leftoverY = (prevY + pan.y) - nextY

                                                    panOffsetXState.floatValue = nextX
                                                    panOffsetYState.floatValue = nextY

                                                    if (currentScrollMode == PdfScrollMode.VERTICAL_CONTINUOUS && kotlin.math.abs(leftoverY) > 0.1f) {
                                                        verticalListState.dispatchRawDelta(-leftoverY / scale)
                                                    } else if (currentScrollMode == PdfScrollMode.SINGLE_PAGE && kotlin.math.abs(leftoverY) > 0.1f) {
                                                        pageScrollState.dispatchRawDelta(-leftoverY / scale)
                                                    }
                                                    event.changes.forEach { it.consume() }
                                                }
                                            } else if (
                                                !wasMultiTouch &&
                                                !movedBeyondSlop &&
                                                pressedChanges.isEmpty() &&
                                                latestWordLookup != null
                                            ) {
                                                // Clean single tap anywhere on the PDF auto-hides the open dictionary
                                                // without accidentally triggering Tap-to-Turn or looking up a new word.
                                                event.changes.forEach { it.consume() }
                                                latestDismissWordLookup()
                                            }
                                        } while (event.changes.any { it.pressed })
                                    }
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = zoomScaleState.floatValue
                                        scaleY = zoomScaleState.floatValue
                                        translationX = panOffsetXState.floatValue
                                        translationY = panOffsetYState.floatValue
                                    }
                            ) {
                        when (effectiveScrollMode) {
                            PdfScrollMode.VERTICAL_CONTINUOUS -> {
                                LazyColumn(
                                    state = verticalListState,
                                    userScrollEnabled = canScrollPages,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(
                                        horizontal = if (isTablet && !readerState.isFullScreenReader) 20.dp else 0.dp,
                                        vertical = 0.dp
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    items(activeDoc.pageCount.coerceAtLeast(1), key = { "${activeDoc.id}_$it" }) { pageIdx ->
                                        LaunchedEffect(activeDoc.id, pageIdx) {
                                            onRequestPageBitmap(pageIdx)
                                        }
                                        LaunchedEffect(activeDoc.id, pageIdx, isInPlacePdfTranslate, readerState.wholeViewTranslationLanguage) {
                                            if (isInPlacePdfTranslate) {
                                                onEnsurePageTranslated(pageIdx)
                                            }
                                        }
                                        LaunchedEffect(activeDoc.id, pageIdx, activeToolSection) {
                                            if (activeToolSection == ReaderToolSection.HIGHLIGHT) {
                                                onEnsurePageWordBoxes(pageIdx)
                                            }
                                        }
                                        val baseBmp = readerState.pageBitmaps[pageIdx]
                                            ?: if (pageIdx == activeDoc.currentPage) readerState.currentPageBitmap else null
                                        val bmp = if (
                                            zoomScale > 1.15f &&
                                            readerState.zoomedPageIndex == pageIdx &&
                                            readerState.zoomedPageBitmap != null &&
                                            !readerState.zoomedPageBitmap.isRecycled
                                        ) {
                                            readerState.zoomedPageBitmap
                                        } else {
                                            baseBmp
                                        }
                                        val pageAnns = remember(annotations, pageIdx) {
                                            annotations.filter { it.pageIndex == pageIdx }
                                        }
                                        val overlayBlocks = if (isInPlacePdfTranslate) {
                                            readerState.translatedOverlayBlocks[pageIdx].orEmpty()
                                        } else emptyList()
                                        val isReadingThisPage = audioState.readingDocId == activeDoc.id && audioState.readingPageIndex == pageIdx && audioState.sentences.isNotEmpty()
                                        val readingBoxes = if (isReadingThisPage) audioState.activeHighlightBoxes else emptyList()
                                        val activeReadingWord = if (isReadingThisPage) audioState.activeWordHighlightBox else null
                                        val pageSearchBoxes = remember(readerState.searchMatches, pageIdx) {
                                            readerState.searchMatches.filter { it.pageIndex == pageIdx }.mapNotNull { it.box }
                                        }
                                        val activeSearchMatch = readerState.searchMatches.getOrNull(readerState.currentSearchMatchIndex)
                                        val activeSearchBox = if (activeSearchMatch?.pageIndex == pageIdx) activeSearchMatch.box else null
                                        PdfPageCanvasItem(
                                            docId = activeDoc.id,
                                            pageIndex = pageIdx,
                                            bitmap = bmp,
                                            zoomScale = 1f,
                                            onZoomChange = {},
                                            trackPageBounds = tileOverlayAllowed,
                                            onPageBoundsChanged = { idx, rect -> pageBoundsInRoot[idx] = rect },
                                            colorFilter = pdfColorFilter,
                                            colorFilterMode = activeColorFilterMode,
                                            nightWarmth = settings.nightWarmth,
                                            isFullScreen = readerState.isFullScreenReader,
                                            tapToTurnEnabled = settings.tapToTurnEnabled,
                                            tapVocabEnabled = tapVocabEffective,
                                            activeTool = readerState.activeTool,
                                            activeColorArgb = readerState.activeColorArgb,
                                            activeStrokeWidth = readerState.activeStrokeWidth,
                                            snapToShapeEnabled = readerState.snapToShapeEnabled,
                                            isEditModeOpen = isAnyToolModeOpen,
                                            selectedAnnotationId = selectedAnnotationId,
                                            onSelectAnnotationId = { selectedAnnotationId = it },
                                            annotations = remember(pageAnns, editingCommentAnnotation?.id) {
                                                val editId = editingCommentAnnotation?.id
                                                if (editId == null) pageAnns else pageAnns.filter { it.id != editId }
                                            },
                                            pageWordBoxes = readerState.pageWordBoxesByPage[pageIdx].orEmpty(),
                                            downloadedFontIds = downloadedFontIds,
                                            translatedBlocks = overlayBlocks,
                                            readingHighlightBoxes = readingBoxes,
                                            activeReadingWordBox = activeReadingWord,
                                            searchMatchBoxes = pageSearchBoxes,
                                            activeSearchMatchBox = activeSearchBox,
                                            isTranslatingOverlay = isInPlacePdfTranslate && overlayBlocks.isEmpty(),
                                            selectedWordBox = if (readerState.selectedWordPageIndex == pageIdx) readerState.selectedWordBox else null,
                                            selectedWordLineBoxes = if (readerState.selectedWordPageIndex == pageIdx) readerState.selectedWordLineBoxes else emptyList(),
                                            selectedPageWords = if (readerState.selectedWordPageIndex == pageIdx) readerState.selectedPageWords else emptyList(),
                                            selectedWordStartIndex = if (readerState.selectedWordPageIndex == pageIdx) readerState.selectedWordStartIndex else null,
                                            selectedWordEndIndex = if (readerState.selectedWordPageIndex == pageIdx) readerState.selectedWordEndIndex else null,
                                            showWordSelectionHandles = readerState.showWordActionMenu && readerState.selectedWordPageIndex == pageIdx,
                                            onSelectionRangeChanged = onSetWordSelectionRange,
                                            onSelectionDragStateChanged = { isDraggingSelectionHandle = it },
                                            pendingCommentPin = pendingNotePlacement?.takeIf {
                                                it.first == pageIdx &&
                                                    (it.second.first == AnnotationType.STICKY_NOTE || it.second.first == AnnotationType.SHAPE_CALLOUT)
                                            }?.let { it.second.second to it.second.third },
                                            pendingCommentText = textBoxInput,
                                            pendingCommentIsCallout = pendingNotePlacement?.second?.first == AnnotationType.SHAPE_CALLOUT,
                                            pendingCommentStyle = CommentBubbleStyle.fromJson(editingCommentAnnotation?.extraPathOrLabel),
                                            onPageTap = { x, y ->
                                                if (selectedAnnotationId != null) {
                                                    selectedAnnotationId = null
                                                } else {
                                                    onPdfPageTap(pageIdx, x, y)
                                                }
                                            },
                                            onPageLongPress = { x, y -> handlePageLongPress(pageIdx, x, y) },
                                            onTapPrevPage = { jumpToPage(pageIdx - 1) },
                                            onTapNextPage = { jumpToPage(pageIdx + 1) },
                                            onDoubleTapFullScreen = onDoubleTapViewport,
                                            onAddAnnotation = { type, x, y, w, h, stroke, txt, extra ->
                                                onAddAnnotation(type, x, y, w, h, stroke, txt, extra, pageIdx, null)
                                            },
                                            onAddTextMarkup = { type, sx, sy, ex, ey, isTap ->
                                                onAddTextMarkup(type, pageIdx, sx, sy, ex, ey, isTap)
                                            },
                                            onUpdateAnnotation = onUpdateAnnotation,
                                            onDeleteAnnotation = onDeleteAnnotation,
                                            onEraseNear = { x, y -> onEraseNear(x, y, pageIdx) },
                                            onRequestEditText = { x, y -> openFoxitEditAt(pageIdx, x, y, AnnotationType.EDIT_TEXT) },
                                            onRequestTextInput = { type, x, y ->
                                                if (type == AnnotationType.TEXT_BOX) {
                                                    openFoxitEditAt(pageIdx, x, y, AnnotationType.TEXT_BOX)
                                                } else {
                                                    editingCommentAnnotation = null
                                                    textBoxInput = ""
                                                    pendingNotePlacement = pageIdx to Triple(type, x, y)
                                                }
                                            },
                                            onRequestSignaturePad = { x, y -> pendingSignaturePos = PendingSignatureTarget(pageIdx, x, y, isInitials = false) },
                                            onRequestStampPicker = { x, y -> pendingStampPos = Triple(pageIdx, x, y) },
                                            onRequestFormFill = { x, y -> openFoxitEditAt(pageIdx, x, y, AnnotationType.FORM_FIELD) },
                                            onRequestInsertImageAt = { x, y -> onInsertImageAt(pageIdx, x, y) },
                                            onEditExistingAnnotation = openEditExisting
                                        )
                                    }
                                }
                            }

                            PdfScrollMode.HORIZONTAL_SWIPE -> {
                                HorizontalPager(
                                    state = pagerState,
                                    userScrollEnabled = canScrollPages,
                                    modifier = Modifier.fillMaxSize(),
                                    pageSpacing = 10.dp
                                ) { pageIdx ->
                                    LaunchedEffect(activeDoc.id, pageIdx) {
                                        onRequestPageBitmap(pageIdx)
                                    }
                                    LaunchedEffect(activeDoc.id, pageIdx, isInPlacePdfTranslate, readerState.wholeViewTranslationLanguage) {
                                        if (isInPlacePdfTranslate) {
                                            onEnsurePageTranslated(pageIdx)
                                        }
                                    }
                                    LaunchedEffect(activeDoc.id, pageIdx, activeToolSection) {
                                        if (activeToolSection == ReaderToolSection.HIGHLIGHT) {
                                            onEnsurePageWordBoxes(pageIdx)
                                        }
                                    }
                                    val baseBmp = readerState.pageBitmaps[pageIdx]
                                        ?: if (pageIdx == activeDoc.currentPage) readerState.currentPageBitmap else null
                                    val bmp = if (
                                        zoomScale > 1.15f &&
                                        readerState.zoomedPageIndex == pageIdx &&
                                        readerState.zoomedPageBitmap != null &&
                                        !readerState.zoomedPageBitmap.isRecycled
                                    ) {
                                        readerState.zoomedPageBitmap
                                    } else {
                                        baseBmp
                                    }
                                    val pageAnns = remember(annotations, pageIdx) {
                                        annotations.filter { it.pageIndex == pageIdx }
                                    }
                                    val overlayBlocks = if (isInPlacePdfTranslate) {
                                        readerState.translatedOverlayBlocks[pageIdx].orEmpty()
                                    } else emptyList()
                                    val isReadingThisPage = audioState.readingDocId == activeDoc.id && audioState.readingPageIndex == pageIdx && audioState.sentences.isNotEmpty()
                                    val readingBoxes = if (isReadingThisPage) audioState.activeHighlightBoxes else emptyList()
                                    val activeReadingWord = if (isReadingThisPage) audioState.activeWordHighlightBox else null
                                    val pageSearchBoxes = remember(readerState.searchMatches, pageIdx) {
                                        readerState.searchMatches.filter { it.pageIndex == pageIdx }.mapNotNull { it.box }
                                    }
                                    val activeSearchMatch = readerState.searchMatches.getOrNull(readerState.currentSearchMatchIndex)
                                    val activeSearchBox = if (activeSearchMatch?.pageIndex == pageIdx) activeSearchMatch.box else null
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState(), enabled = canScrollPages)
                                            .padding(horizontal = if (isTablet && !readerState.isFullScreenReader) 20.dp else 0.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        PdfPageCanvasItem(
                                            docId = activeDoc.id,
                                            pageIndex = pageIdx,
                                            bitmap = bmp,
                                            zoomScale = 1f,
                                            onZoomChange = {},
                                            trackPageBounds = tileOverlayAllowed,
                                            onPageBoundsChanged = { idx, rect -> pageBoundsInRoot[idx] = rect },
                                            colorFilter = pdfColorFilter,
                                            colorFilterMode = activeColorFilterMode,
                                            nightWarmth = settings.nightWarmth,
                                            isFullScreen = readerState.isFullScreenReader,
                                            tapToTurnEnabled = settings.tapToTurnEnabled,
                                            tapVocabEnabled = tapVocabEffective,
                                            activeTool = readerState.activeTool,
                                            activeColorArgb = readerState.activeColorArgb,
                                            activeStrokeWidth = readerState.activeStrokeWidth,
                                            snapToShapeEnabled = readerState.snapToShapeEnabled,
                                            isEditModeOpen = isAnyToolModeOpen,
                                            selectedAnnotationId = selectedAnnotationId,
                                            onSelectAnnotationId = { selectedAnnotationId = it },
                                            annotations = remember(pageAnns, editingCommentAnnotation?.id) {
                                                val editId = editingCommentAnnotation?.id
                                                if (editId == null) pageAnns else pageAnns.filter { it.id != editId }
                                            },
                                            pageWordBoxes = readerState.pageWordBoxesByPage[pageIdx].orEmpty(),
                                            downloadedFontIds = downloadedFontIds,
                                            translatedBlocks = overlayBlocks,
                                            readingHighlightBoxes = readingBoxes,
                                            activeReadingWordBox = activeReadingWord,
                                            searchMatchBoxes = pageSearchBoxes,
                                            activeSearchMatchBox = activeSearchBox,
                                            isTranslatingOverlay = isInPlacePdfTranslate && overlayBlocks.isEmpty(),
                                            selectedWordBox = if (readerState.selectedWordPageIndex == pageIdx) readerState.selectedWordBox else null,
                                            selectedWordLineBoxes = if (readerState.selectedWordPageIndex == pageIdx) readerState.selectedWordLineBoxes else emptyList(),
                                            selectedPageWords = if (readerState.selectedWordPageIndex == pageIdx) readerState.selectedPageWords else emptyList(),
                                            selectedWordStartIndex = if (readerState.selectedWordPageIndex == pageIdx) readerState.selectedWordStartIndex else null,
                                            selectedWordEndIndex = if (readerState.selectedWordPageIndex == pageIdx) readerState.selectedWordEndIndex else null,
                                            showWordSelectionHandles = readerState.showWordActionMenu && readerState.selectedWordPageIndex == pageIdx,
                                            onSelectionRangeChanged = onSetWordSelectionRange,
                                            onSelectionDragStateChanged = { isDraggingSelectionHandle = it },
                                            pendingCommentPin = pendingNotePlacement?.takeIf {
                                                it.first == pageIdx &&
                                                    (it.second.first == AnnotationType.STICKY_NOTE || it.second.first == AnnotationType.SHAPE_CALLOUT)
                                            }?.let { it.second.second to it.second.third },
                                            pendingCommentText = textBoxInput,
                                            pendingCommentIsCallout = pendingNotePlacement?.second?.first == AnnotationType.SHAPE_CALLOUT,
                                            pendingCommentStyle = CommentBubbleStyle.fromJson(editingCommentAnnotation?.extraPathOrLabel),
                                            onPageTap = { x, y ->
                                                if (selectedAnnotationId != null) {
                                                    selectedAnnotationId = null
                                                } else {
                                                    onPdfPageTap(pageIdx, x, y)
                                                }
                                            },
                                            onPageLongPress = { x, y -> handlePageLongPress(pageIdx, x, y) },
                                            onTapPrevPage = { jumpToPage(pageIdx - 1) },
                                            onTapNextPage = { jumpToPage(pageIdx + 1) },
                                            onDoubleTapFullScreen = onDoubleTapViewport,
                                            onAddAnnotation = { type, x, y, w, h, stroke, txt, extra ->
                                                onAddAnnotation(type, x, y, w, h, stroke, txt, extra, pageIdx, null)
                                            },
                                            onAddTextMarkup = { type, sx, sy, ex, ey, isTap ->
                                                onAddTextMarkup(type, pageIdx, sx, sy, ex, ey, isTap)
                                            },
                                            onUpdateAnnotation = onUpdateAnnotation,
                                            onDeleteAnnotation = onDeleteAnnotation,
                                            onEraseNear = { x, y -> onEraseNear(x, y, pageIdx) },
                                            onRequestEditText = { x, y -> openFoxitEditAt(pageIdx, x, y, AnnotationType.EDIT_TEXT) },
                                            onRequestTextInput = { type, x, y ->
                                                if (type == AnnotationType.TEXT_BOX) {
                                                    openFoxitEditAt(pageIdx, x, y, AnnotationType.TEXT_BOX)
                                                } else {
                                                    editingCommentAnnotation = null
                                                    textBoxInput = ""
                                                    pendingNotePlacement = pageIdx to Triple(type, x, y)
                                                }
                                            },
                                            onRequestSignaturePad = { x, y -> pendingSignaturePos = PendingSignatureTarget(pageIdx, x, y, isInitials = false) },
                                            onRequestStampPicker = { x, y -> pendingStampPos = Triple(pageIdx, x, y) },
                                            onRequestFormFill = { x, y -> openFoxitEditAt(pageIdx, x, y, AnnotationType.FORM_FIELD) },
                                            onRequestInsertImageAt = { x, y -> onInsertImageAt(pageIdx, x, y) },
                                            onEditExistingAnnotation = openEditExisting
                                        )
                                    }
                                }
                            }

                            PdfScrollMode.BOOK_SPREAD -> {
                                val leftIdx = activeDoc.currentPage
                                val leftBmp = readerState.pageBitmaps[leftIdx] ?: readerState.currentPageBitmap
                                val rightIdx = activeDoc.currentPage + 1
                                val rightBmp = if (rightIdx < activeDoc.pageCount) {
                                    readerState.pageBitmaps[rightIdx] ?: readerState.rightSpreadBitmap
                                } else null
                                LaunchedEffect(activeDoc.id, leftIdx, rightIdx, isInPlacePdfTranslate, readerState.wholeViewTranslationLanguage) {
                                    if (isInPlacePdfTranslate) {
                                        onEnsurePageTranslated(leftIdx)
                                        if (rightIdx < activeDoc.pageCount) onEnsurePageTranslated(rightIdx)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(pageScrollState, enabled = canScrollPages)
                                        .padding(if (readerState.isFullScreenReader) 2.dp else 8.dp),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (leftBmp != null) {
                                            val leftBlocks = if (isInPlacePdfTranslate) readerState.translatedOverlayBlocks[leftIdx].orEmpty() else emptyList()
                                            Box(modifier = Modifier.weight(1f)) {
                                                PdfPageCanvasItem(
                                                    docId = activeDoc.id,
                                                    pageIndex = leftIdx,
                                                    bitmap = leftBmp,
                                                    zoomScale = 1f,
                                                    onZoomChange = {},
                                                    colorFilter = pdfColorFilter,
                                                    colorFilterMode = activeColorFilterMode,
                                                    nightWarmth = settings.nightWarmth,
                                                    isFullScreen = readerState.isFullScreenReader,
                                                    tapToTurnEnabled = settings.tapToTurnEnabled,
                                                    tapVocabEnabled = tapVocabEffective,
                                                    activeTool = EditorToolMode.NONE,
                                                    activeColorArgb = readerState.activeColorArgb,
                                                    activeStrokeWidth = readerState.activeStrokeWidth,
                                                    snapToShapeEnabled = readerState.snapToShapeEnabled,
                                                    isEditModeOpen = false,
                                                    selectedAnnotationId = null,
                                                    onSelectAnnotationId = {},
                                                    annotations = emptyList(),
                                                    translatedBlocks = leftBlocks,
                                                    readingHighlightBoxes = if (audioState.readingDocId == activeDoc.id && audioState.readingPageIndex == leftIdx && audioState.sentences.isNotEmpty()) audioState.activeHighlightBoxes else emptyList(),
                                                    activeReadingWordBox = if (audioState.readingDocId == activeDoc.id && audioState.readingPageIndex == leftIdx && audioState.sentences.isNotEmpty()) audioState.activeWordHighlightBox else null,
                                                    searchMatchBoxes = readerState.searchMatches.filter { it.pageIndex == leftIdx }.mapNotNull { it.box },
                                                    activeSearchMatchBox = readerState.searchMatches.getOrNull(readerState.currentSearchMatchIndex)?.takeIf { it.pageIndex == leftIdx }?.box,
                                                    isTranslatingOverlay = isInPlacePdfTranslate && leftBlocks.isEmpty(),
                                                    selectedWordBox = if (readerState.selectedWordPageIndex == leftIdx) readerState.selectedWordBox else null,
                                                    selectedWordLineBoxes = if (readerState.selectedWordPageIndex == leftIdx) readerState.selectedWordLineBoxes else emptyList(),
                                                    selectedPageWords = if (readerState.selectedWordPageIndex == leftIdx) readerState.selectedPageWords else emptyList(),
                                                    selectedWordStartIndex = if (readerState.selectedWordPageIndex == leftIdx) readerState.selectedWordStartIndex else null,
                                                    selectedWordEndIndex = if (readerState.selectedWordPageIndex == leftIdx) readerState.selectedWordEndIndex else null,
                                                    showWordSelectionHandles = readerState.showWordActionMenu && readerState.selectedWordPageIndex == leftIdx,
                                                    onSelectionRangeChanged = onSetWordSelectionRange,
                                                    onSelectionDragStateChanged = { isDraggingSelectionHandle = it },
                                                    pendingCommentPin = pendingNotePlacement?.takeIf {
                                                        it.first == leftIdx &&
                                                            (it.second.first == AnnotationType.STICKY_NOTE || it.second.first == AnnotationType.SHAPE_CALLOUT)
                                                    }?.let { it.second.second to it.second.third },
                                                    pendingCommentText = textBoxInput,
                                                    pendingCommentIsCallout = pendingNotePlacement?.second?.first == AnnotationType.SHAPE_CALLOUT,
                                                    pendingCommentStyle = CommentBubbleStyle.fromJson(editingCommentAnnotation?.extraPathOrLabel),
                                                    onPageTap = { x, y -> onPdfPageTap(leftIdx, x, y) },
                                                    onPageLongPress = { x, y -> handlePageLongPress(leftIdx, x, y) },
                                                    onTapPrevPage = { jumpToPage(activeDoc.currentPage - 2) },
                                                    onTapNextPage = { jumpToPage(activeDoc.currentPage + 2) },
                                                    onDoubleTapFullScreen = onToggleFullScreenReader,
                                                    onAddAnnotation = { _, _, _, _, _, _, _, _ -> },
                                                    onUpdateAnnotation = {},
                                                    onDeleteAnnotation = {},
                                                    onEraseNear = { _, _ -> },
                                                    onRequestEditText = { _, _ -> },
                                                    onRequestTextInput = { _, _, _ -> },
                                                    onRequestSignaturePad = { _, _ -> },
                                                    onRequestStampPicker = { _, _ -> },
                                                    onRequestFormFill = { _, _ -> },
                                                    onRequestInsertImageAt = { _, _ -> },
                                                    onEditExistingAnnotation = {}
                                                )
                                            }
                                        }
                                        if (rightBmp != null) {
                                            val rightBlocks = if (isInPlacePdfTranslate) readerState.translatedOverlayBlocks[rightIdx].orEmpty() else emptyList()
                                            Box(modifier = Modifier.weight(1f)) {
                                                PdfPageCanvasItem(
                                                    docId = activeDoc.id,
                                                    pageIndex = rightIdx,
                                                    bitmap = rightBmp,
                                                    zoomScale = 1f,
                                                    onZoomChange = {},
                                                    colorFilter = pdfColorFilter,
                                                    colorFilterMode = activeColorFilterMode,
                                                    nightWarmth = settings.nightWarmth,
                                                    isFullScreen = readerState.isFullScreenReader,
                                                    tapToTurnEnabled = settings.tapToTurnEnabled,
                                                    tapVocabEnabled = tapVocabEffective,
                                                    activeTool = EditorToolMode.NONE,
                                                    activeColorArgb = readerState.activeColorArgb,
                                                    activeStrokeWidth = readerState.activeStrokeWidth,
                                                    snapToShapeEnabled = readerState.snapToShapeEnabled,
                                                    isEditModeOpen = false,
                                                    selectedAnnotationId = null,
                                                    onSelectAnnotationId = {},
                                                    annotations = emptyList(),
                                                    translatedBlocks = rightBlocks,
                                                    readingHighlightBoxes = if (audioState.readingDocId == activeDoc.id && audioState.readingPageIndex == rightIdx && audioState.sentences.isNotEmpty()) audioState.activeHighlightBoxes else emptyList(),
                                                    activeReadingWordBox = if (audioState.readingDocId == activeDoc.id && audioState.readingPageIndex == rightIdx && audioState.sentences.isNotEmpty()) audioState.activeWordHighlightBox else null,
                                                    searchMatchBoxes = readerState.searchMatches.filter { it.pageIndex == rightIdx }.mapNotNull { it.box },
                                                    activeSearchMatchBox = readerState.searchMatches.getOrNull(readerState.currentSearchMatchIndex)?.takeIf { it.pageIndex == rightIdx }?.box,
                                                    isTranslatingOverlay = isInPlacePdfTranslate && rightBlocks.isEmpty(),
                                                    selectedWordBox = if (readerState.selectedWordPageIndex == rightIdx) readerState.selectedWordBox else null,
                                                    selectedWordLineBoxes = if (readerState.selectedWordPageIndex == rightIdx) readerState.selectedWordLineBoxes else emptyList(),
                                                    selectedPageWords = if (readerState.selectedWordPageIndex == rightIdx) readerState.selectedPageWords else emptyList(),
                                                    selectedWordStartIndex = if (readerState.selectedWordPageIndex == rightIdx) readerState.selectedWordStartIndex else null,
                                                    selectedWordEndIndex = if (readerState.selectedWordPageIndex == rightIdx) readerState.selectedWordEndIndex else null,
                                                    showWordSelectionHandles = readerState.showWordActionMenu && readerState.selectedWordPageIndex == rightIdx,
                                                    onSelectionRangeChanged = onSetWordSelectionRange,
                                                    onSelectionDragStateChanged = { isDraggingSelectionHandle = it },
                                                    pendingCommentPin = pendingNotePlacement?.takeIf {
                                                        it.first == rightIdx &&
                                                            (it.second.first == AnnotationType.STICKY_NOTE || it.second.first == AnnotationType.SHAPE_CALLOUT)
                                                    }?.let { it.second.second to it.second.third },
                                                    pendingCommentText = textBoxInput,
                                                    pendingCommentIsCallout = pendingNotePlacement?.second?.first == AnnotationType.SHAPE_CALLOUT,
                                                    pendingCommentStyle = CommentBubbleStyle.fromJson(editingCommentAnnotation?.extraPathOrLabel),
                                                    onPageTap = { x, y -> onPdfPageTap(rightIdx, x, y) },
                                                    onPageLongPress = { x, y -> handlePageLongPress(rightIdx, x, y) },
                                                    onTapPrevPage = { jumpToPage(activeDoc.currentPage - 2) },
                                                    onTapNextPage = { jumpToPage(activeDoc.currentPage + 2) },
                                                    onDoubleTapFullScreen = onToggleFullScreenReader,
                                                    onAddAnnotation = { _, _, _, _, _, _, _, _ -> },
                                                    onUpdateAnnotation = {},
                                                    onDeleteAnnotation = {},
                                                    onEraseNear = { _, _ -> },
                                                    onRequestEditText = { _, _ -> },
                                                    onRequestTextInput = { _, _, _ -> },
                                                    onRequestSignaturePad = { _, _ -> },
                                                    onRequestStampPicker = { _, _ -> },
                                                    onRequestFormFill = { _, _ -> },
                                                    onRequestInsertImageAt = { _, _ -> },
                                                    onEditExistingAnnotation = {}
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            PdfScrollMode.SINGLE_PAGE -> {
                                val pageIdx = activeDoc.currentPage
                                LaunchedEffect(activeDoc.id, pageIdx, isInPlacePdfTranslate, readerState.wholeViewTranslationLanguage) {
                                    if (isInPlacePdfTranslate) {
                                        onEnsurePageTranslated(pageIdx)
                                    }
                                }
                                LaunchedEffect(activeDoc.id, pageIdx, activeToolSection) {
                                    if (activeToolSection == ReaderToolSection.HIGHLIGHT) {
                                        onEnsurePageWordBoxes(pageIdx)
                                    }
                                }
                                val bmp = readerState.pageBitmaps[pageIdx] ?: readerState.currentPageBitmap
                                val overlayBlocks = if (isInPlacePdfTranslate) {
                                    readerState.translatedOverlayBlocks[pageIdx].orEmpty()
                                } else emptyList()
                                val isReadingThisPage = audioState.readingDocId == activeDoc.id && audioState.readingPageIndex == pageIdx && audioState.sentences.isNotEmpty()
                                val readingBoxes = if (isReadingThisPage) audioState.activeHighlightBoxes else emptyList()
                                val activeReadingWord = if (isReadingThisPage) audioState.activeWordHighlightBox else null
                                val pageSearchBoxes = remember(readerState.searchMatches, pageIdx) {
                                    readerState.searchMatches.filter { it.pageIndex == pageIdx }.mapNotNull { it.box }
                                }
                                val activeSearchMatch = readerState.searchMatches.getOrNull(readerState.currentSearchMatchIndex)
                                val activeSearchBox = if (activeSearchMatch?.pageIndex == pageIdx) activeSearchMatch.box else null
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(pageScrollState, enabled = canScrollPages)
                                        .padding(horizontal = if (isTablet && !readerState.isFullScreenReader) 20.dp else 0.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    PdfPageCanvasItem(
                                        docId = activeDoc.id,
                                        pageIndex = pageIdx,
                                        bitmap = bmp,
                                        zoomScale = 1f,
                                        onZoomChange = {},
                                        trackPageBounds = tileOverlayAllowed,
                                        onPageBoundsChanged = { idx, rect -> pageBoundsInRoot[idx] = rect },
                                        colorFilter = pdfColorFilter,
                                        colorFilterMode = activeColorFilterMode,
                                        nightWarmth = settings.nightWarmth,
                                        isFullScreen = readerState.isFullScreenReader,
                                        tapToTurnEnabled = settings.tapToTurnEnabled,
                                        tapVocabEnabled = tapVocabEffective,
                                        activeTool = readerState.activeTool,
                                        activeColorArgb = readerState.activeColorArgb,
                                        activeStrokeWidth = readerState.activeStrokeWidth,
                                        snapToShapeEnabled = readerState.snapToShapeEnabled,
                                        isEditModeOpen = isAnyToolModeOpen,
                                        selectedAnnotationId = selectedAnnotationId,
                                        onSelectAnnotationId = { selectedAnnotationId = it },
                                        annotations = remember(currentPageAnnotations, editingCommentAnnotation?.id) {
                                            val editId = editingCommentAnnotation?.id
                                            if (editId == null) currentPageAnnotations else currentPageAnnotations.filter { it.id != editId }
                                        },
                                        pageWordBoxes = readerState.pageWordBoxesByPage[pageIdx].orEmpty(),
                                        downloadedFontIds = downloadedFontIds,
                                        translatedBlocks = overlayBlocks,
                                        readingHighlightBoxes = readingBoxes,
                                        activeReadingWordBox = activeReadingWord,
                                        searchMatchBoxes = pageSearchBoxes,
                                        activeSearchMatchBox = activeSearchBox,
                                        isTranslatingOverlay = isInPlacePdfTranslate && overlayBlocks.isEmpty(),
                                        selectedWordBox = if (readerState.selectedWordPageIndex == pageIdx) readerState.selectedWordBox else null,
                                        selectedWordLineBoxes = if (readerState.selectedWordPageIndex == pageIdx) readerState.selectedWordLineBoxes else emptyList(),
                                        selectedPageWords = if (readerState.selectedWordPageIndex == pageIdx) readerState.selectedPageWords else emptyList(),
                                        selectedWordStartIndex = if (readerState.selectedWordPageIndex == pageIdx) readerState.selectedWordStartIndex else null,
                                        selectedWordEndIndex = if (readerState.selectedWordPageIndex == pageIdx) readerState.selectedWordEndIndex else null,
                                        showWordSelectionHandles = readerState.showWordActionMenu && readerState.selectedWordPageIndex == pageIdx,
                                        onSelectionRangeChanged = onSetWordSelectionRange,
                                        onSelectionDragStateChanged = { isDraggingSelectionHandle = it },
                                        pendingCommentPin = pendingNotePlacement?.takeIf {
                                            it.first == pageIdx &&
                                                (it.second.first == AnnotationType.STICKY_NOTE || it.second.first == AnnotationType.SHAPE_CALLOUT)
                                        }?.let { it.second.second to it.second.third },
                                        pendingCommentText = textBoxInput,
                                        pendingCommentIsCallout = pendingNotePlacement?.second?.first == AnnotationType.SHAPE_CALLOUT,
                                        pendingCommentStyle = CommentBubbleStyle.fromJson(editingCommentAnnotation?.extraPathOrLabel),
                                        onPageTap = { x, y ->
                                            if (selectedAnnotationId != null) {
                                                selectedAnnotationId = null
                                            } else {
                                                onPdfPageTap(pageIdx, x, y)
                                            }
                                        },
                                        onPageLongPress = { x, y -> handlePageLongPress(pageIdx, x, y) },
                                        onTapPrevPage = { jumpToPage(pageIdx - 1) },
                                        onTapNextPage = { jumpToPage(pageIdx + 1) },
                                        onDoubleTapFullScreen = onDoubleTapViewport,
                                        onAddAnnotation = { type, x, y, w, h, stroke, txt, extra ->
                                            onAddAnnotation(type, x, y, w, h, stroke, txt, extra, pageIdx, null)
                                        },
                                        onAddTextMarkup = { type, sx, sy, ex, ey, isTap ->
                                            onAddTextMarkup(type, pageIdx, sx, sy, ex, ey, isTap)
                                        },
                                        onUpdateAnnotation = onUpdateAnnotation,
                                        onDeleteAnnotation = onDeleteAnnotation,
                                        onEraseNear = { x, y -> onEraseNear(x, y, pageIdx) },
                                        onRequestEditText = { x, y -> openFoxitEditAt(pageIdx, x, y, AnnotationType.EDIT_TEXT) },
                                        onRequestTextInput = { type, x, y ->
                                            if (type == AnnotationType.TEXT_BOX) {
                                                openFoxitEditAt(pageIdx, x, y, AnnotationType.TEXT_BOX)
                                            } else {
                                                editingCommentAnnotation = null
                                                textBoxInput = ""
                                                pendingNotePlacement = pageIdx to Triple(type, x, y)
                                            }
                                        },
                                        onRequestSignaturePad = { x, y -> pendingSignaturePos = PendingSignatureTarget(pageIdx, x, y, isInitials = false) },
                                        onRequestStampPicker = { x, y -> pendingStampPos = Triple(pageIdx, x, y) },
                                        onRequestFormFill = { x, y -> openFoxitEditAt(pageIdx, x, y, AnnotationType.FORM_FIELD) },
                                        onRequestInsertImageAt = { x, y -> onInsertImageAt(pageIdx, x, y) },
                                        onEditExistingAnnotation = openEditExisting
                                    )
                                }
                            }
                        }
                            } // end graphicsLayer Box

                            // Crisp 1:1 native-pixel vector tile overlay rendered OUTSIDE graphicsLayer scaling
                            // so zoomed PDF text stays razor-sharp with zero distortion up to 10x zoom.
                            val activeTile = readerState.zoomedPageTile
                            val tileMatchesViewport = activeTile != null &&
                                tileOverlayAllowed &&
                                !activeTile.bitmap.isRecycled &&
                                activeTile.docId == activeDoc.id &&
                                kotlin.math.abs(activeTile.zoomScale - zoomScale) < 0.005f &&
                                kotlin.math.abs(activeTile.panX - panOffsetXState.floatValue) < 1.0f &&
                                kotlin.math.abs(activeTile.panY - panOffsetYState.floatValue) < 1.0f &&
                                activeTile.scrollIndex == currentTileScrollIndex &&
                                activeTile.scrollOffset == currentTileScrollOffset
                            if (tileMatchesViewport && activeTile != null) {
                                val tilePageAnns = remember(annotations, activeTile.pageIndex) {
                                    annotations.filter { it.pageIndex == activeTile.pageIndex }
                                }
                                val tileReadingWord = if (
                                    audioState.readingDocId == activeDoc.id &&
                                    audioState.readingPageIndex == activeTile.pageIndex &&
                                    audioState.sentences.isNotEmpty()
                                ) audioState.activeWordHighlightBox else null
                                val tileTappedWordBoxes = if (
                                    !readerState.showWordActionMenu &&
                                    readerState.selectedWordPageIndex == activeTile.pageIndex
                                ) {
                                    if (readerState.selectedWordLineBoxes.isNotEmpty()) {
                                        readerState.selectedWordLineBoxes
                                    } else {
                                        listOfNotNull(readerState.selectedWordBox)
                                    }
                                } else {
                                    emptyList()
                                }
                                val tileSearchVisible = remember(readerState.searchMatches, activeTile.pageIndex) {
                                    readerState.searchMatches.any { it.pageIndex == activeTile.pageIndex && it.box != null }
                                }
                                val tileHasObstructingAnn = remember(
                                    tilePageAnns,
                                    activeTile.normLeft,
                                    activeTile.normTop,
                                    activeTile.normRight,
                                    activeTile.normBottom
                                ) {
                                    tilePageAnns.any { ann ->
                                        val isRectHighlight = ann.type == AnnotationType.HIGHLIGHT.name && ann.extraPathOrLabel.isBlank()
                                        if (isRectHighlight) {
                                            false
                                        } else {
                                            val al = ann.xNorm
                                            val at = ann.yNorm
                                            val ar = ann.xNorm + ann.widthNorm.coerceAtLeast(0.03f)
                                            val ab = ann.yNorm + ann.heightNorm.coerceAtLeast(0.03f)
                                            ar > activeTile.normLeft && al < activeTile.normRight &&
                                                ab > activeTile.normTop && at < activeTile.normBottom
                                        }
                                    }
                                }
                                if (!tileSearchVisible && !tileHasObstructingAnn) {
                                    val tileRectHighlights = remember(tilePageAnns) {
                                        tilePageAnns.filter { it.type == AnnotationType.HIGHLIGHT.name && it.extraPathOrLabel.isBlank() }
                                    }
                                    val isDarkPaperTile = activeColorFilterMode == PdfColorFilterMode.AMOLED_NIGHT
                                    val needsTileOffscreen = !isDarkPaperTile && (
                                        tileRectHighlights.isNotEmpty() ||
                                            tileReadingWord != null ||
                                            tileTappedWordBoxes.isNotEmpty()
                                        )
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .then(
                                                if (needsTileOffscreen) {
                                                    Modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    ) {
                                        if (activeTile.bitmap.isRecycled) return@Canvas
                                        val dstL = kotlin.math.round(activeTile.screenLeftPx).toInt()
                                        val dstT = kotlin.math.round(activeTile.screenTopPx).toInt()
                                        val dstW = kotlin.math.round(activeTile.screenWidthPx).toInt().coerceAtLeast(1)
                                        val dstH = kotlin.math.round(activeTile.screenHeightPx).toInt().coerceAtLeast(1)
                                        drawImage(
                                            image = activeTile.bitmap.asImageBitmap(),
                                            srcOffset = IntOffset.Zero,
                                            srcSize = IntSize(activeTile.bitmap.width, activeTile.bitmap.height),
                                            dstOffset = IntOffset(dstL, dstT),
                                            dstSize = IntSize(dstW, dstH),
                                            colorFilter = pdfColorFilter,
                                            filterQuality = FilterQuality.High
                                        )
                                        if (tileRectHighlights.isNotEmpty() || tileReadingWord != null || tileTappedWordBoxes.isNotEmpty()) {
                                            val normW = (activeTile.normRight - activeTile.normLeft).coerceAtLeast(0.0001f)
                                            val normH = (activeTile.normBottom - activeTile.normTop).coerceAtLeast(0.0001f)
                                            val blendMode = if (isDarkPaperTile) BlendMode.SrcOver else BlendMode.Multiply
                                            val fillAlpha = if (isDarkPaperTile) 0.72f else 1f
                                            val screenshotYellow = Color(0xFFFFD600).copy(alpha = fillAlpha)
                                            clipRect(
                                                left = activeTile.screenLeftPx,
                                                top = activeTile.screenTopPx,
                                                right = activeTile.screenLeftPx + activeTile.screenWidthPx,
                                                bottom = activeTile.screenTopPx + activeTile.screenHeightPx
                                            ) {
                                                tileRectHighlights.forEach { ann ->
                                                    val l = activeTile.screenLeftPx + ((ann.xNorm - activeTile.normLeft) / normW) * activeTile.screenWidthPx
                                                    val t = activeTile.screenTopPx + ((ann.yNorm - activeTile.normTop) / normH) * activeTile.screenHeightPx
                                                    val w = (ann.widthNorm / normW) * activeTile.screenWidthPx
                                                    val h = (ann.heightNorm / normH) * activeTile.screenHeightPx
                                                    if (l + w > activeTile.screenLeftPx && l < activeTile.screenLeftPx + activeTile.screenWidthPx &&
                                                        t + h > activeTile.screenTopPx && t < activeTile.screenTopPx + activeTile.screenHeightPx
                                                    ) {
                                                        val annColor = Color(ann.colorArgb or 0xFF000000L)
                                                        val isYellowShade = annColor.red >= 0.85f && annColor.green >= 0.65f && annColor.blue <= 0.45f
                                                        val hlColor = if (isYellowShade) {
                                                            screenshotYellow
                                                        } else {
                                                            annColor.copy(alpha = if (isDarkPaperTile) 0.50f else 0.55f)
                                                        }
                                                        drawRect(
                                                            color = hlColor,
                                                            topLeft = Offset(l, t),
                                                            size = Size(w.coerceAtLeast(4f), h.coerceAtLeast(4f)),
                                                            blendMode = blendMode
                                                        )
                                                    }
                                                }
                                                tileReadingWord?.let { wb ->
                                                    val padX = 2.dp.toPx() * activeTile.zoomScale
                                                    val padY = 1.dp.toPx() * activeTile.zoomScale
                                                    val l = activeTile.screenLeftPx + ((wb.leftNorm - activeTile.normLeft) / normW) * activeTile.screenWidthPx - padX
                                                    val t = activeTile.screenTopPx + ((wb.topNorm - activeTile.normTop) / normH) * activeTile.screenHeightPx - padY
                                                    val w = ((wb.rightNorm - wb.leftNorm) / normW) * activeTile.screenWidthPx + padX * 2f
                                                    val h = ((wb.bottomNorm - wb.topNorm) / normH) * activeTile.screenHeightPx + padY * 2f
                                                    drawRect(
                                                        color = screenshotYellow,
                                                        topLeft = Offset(l, t),
                                                        size = Size(w.coerceAtLeast(10f), h.coerceAtLeast(8f)),
                                                        blendMode = blendMode
                                                    )
                                                }
                                                tileTappedWordBoxes.forEach { wb ->
                                                    val padX = 2.dp.toPx() * activeTile.zoomScale
                                                    val padY = 1.dp.toPx() * activeTile.zoomScale
                                                    val l = activeTile.screenLeftPx + ((wb.leftNorm - activeTile.normLeft) / normW) * activeTile.screenWidthPx - padX
                                                    val t = activeTile.screenTopPx + ((wb.topNorm - activeTile.normTop) / normH) * activeTile.screenHeightPx - padY
                                                    val w = ((wb.rightNorm - wb.leftNorm) / normW) * activeTile.screenWidthPx + padX * 2f
                                                    val h = ((wb.bottomNorm - wb.topNorm) / normH) * activeTile.screenHeightPx + padY * 2f
                                                    drawRect(
                                                        color = screenshotYellow,
                                                        topLeft = Offset(l, t),
                                                        size = Size(w.coerceAtLeast(10f), h.coerceAtLeast(8f)),
                                                        blendMode = blendMode
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Compact Zoom Reset Pill — hidden when user turns off Zoom Badge, and ALWAYS hidden in Full Screen
                            if (zoomScale > 1.05f && settings.showZoomIndicator && !readerState.isFullScreenReader) {
                                Surface(
                                    onClick = resetPdfZoom,
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color(0xCC1E1E22),
                                    contentColor = Color.White,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(14.dp)
                                        .testTag("reader_zoom_reset_pill")
                                ) {
                                    Text(
                                        text = "${String.format("%.1f", zoomScale)}x • Reset",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        } // end pinch-zoom outer Box
                    }
                }
            }

            primaryPaneContent(Modifier.fillMaxSize())

            // Adobe-Style Draggable Right-Edge Page Scrollbar Pill (hidden in Clean Full Screen Study Mode)
            if (activeDoc.pageCount > 1 &&
                !(isWideTablet && showTabletOutlinePanel && showTabletSideRail) &&
                !(readerState.isFullScreenReader && settings.cleanFullScreenMode)
            ) {
                DraggableRightEdgePageThumb(
                    currentPage = activeDoc.currentPage,
                    pageCount = activeDoc.pageCount,
                    isAmoledNight = isAmoledNight,
                    onScrubToPage = { targetIdx ->
                        val clamped = targetIdx.coerceIn(0, (activeDoc.pageCount - 1).coerceAtLeast(0))
                        onGoToPage(clamped)
                        coroutineScope.launch {
                            if (effectiveScrollMode == PdfScrollMode.VERTICAL_CONTINUOUS) {
                                verticalListState.scrollToItem(clamped)
                            } else if (effectiveScrollMode == PdfScrollMode.HORIZONTAL_SWIPE) {
                                pagerState.scrollToPage(clamped)
                            }
                        }
                    },
                    onTapPill = { showGoToPageDialog = true },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                )
            }

            // Right-Edge Slide-Out Bookmarks Pull Tab (tap or left-swipe to open instantly)
            if (settings.showBookmarksButton &&
                !showTocBookmarksSheet &&
                !(readerState.isFullScreenReader && settings.cleanFullScreenMode) &&
                !isAnyToolModeOpen &&
                !(isWideTablet && showTabletOutlinePanel && showTabletSideRail)
            ) {
                BookmarksEdgeHandle(
                    bookmarkCount = bookmarks.size,
                    colorFilterMode = activeColorFilterMode,
                    nightWarmth = settings.nightWarmth,
                    onOpenPanel = { showTocBookmarksSheet = true },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .then(
                            if (readerState.isFullScreenReader) {
                                Modifier.statusBarsPadding().padding(top = 64.dp)
                            } else {
                                Modifier.padding(top = 18.dp)
                            }
                        )
                )
            }

            // Minimalist Icon-Only Full-Screen Floating Pill (only shown when Clean Full Screen Study Mode is OFF)
            if (readerState.isFullScreenReader && !settings.cleanFullScreenMode) {
                val pillInk = when (activeColorFilterMode) {
                    PdfColorFilterMode.AMOLED_NIGHT -> kindleAmoledTextColor(settings.nightWarmth)
                    PdfColorFilterMode.SEPIA -> sepiaInkColor()
                    PdfColorFilterMode.NONE -> MaterialTheme.colorScheme.onSurface
                }
                val pillBg = when (activeColorFilterMode) {
                    PdfColorFilterMode.AMOLED_NIGHT -> Color(0xE60D0C0A)
                    PdfColorFilterMode.SEPIA -> sepiaPaperColor(settings.nightWarmth).copy(alpha = 0.96f)
                    PdfColorFilterMode.NONE -> MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                }
                val pillBorder = when (activeColorFilterMode) {
                    PdfColorFilterMode.AMOLED_NIGHT -> Color(0xFF2B261E)
                    PdfColorFilterMode.SEPIA -> Color(0xFFCBB68E)
                    PdfColorFilterMode.NONE -> MaterialTheme.colorScheme.outlineVariant
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(10.dp)
                ) {
                    Surface(
                        color = pillBg,
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, pillBorder),
                        tonalElevation = 4.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                "${activeDoc.currentPage + 1}/${activeDoc.pageCount}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = pillInk.copy(alpha = 0.85f),
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                            IconButton(
                                onClick = {
                                    if (isReadAloudActive) onOpenAudiobookSheet() else onStartReadAloud()
                                },
                                modifier = Modifier.size(36.dp).testTag("fullscreen_read_aloud_button")
                            ) {
                                Icon(
                                    Icons.Default.Headphones,
                                    contentDescription = "Read Aloud",
                                    tint = if (isReadAloudActive) Color(0xFF38BDF8) else Color(0xFF0EA5E9),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        onClick = onToggleTapVocab,
                                        onLongClick = onOpenVocabularyTab
                                    )
                                    .testTag("fullscreen_vocabulary_button")
                            ) {
                                Icon(
                                    Icons.Default.Abc,
                                    contentDescription = if (tapVocabEffective) "Tap-to-Vocabulary ON" else "Tap-to-Vocabulary OFF",
                                    tint = if (tapVocabEffective) Color(0xFF22C55E) else Color(0xFF8E9196),
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                            if (settings.showReflowButton) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (readerState.isReflowMode) Color(0xFF14B8A6).copy(alpha = 0.2f)
                                            else Color.Transparent
                                        )
                                        .clickable(onClick = onToggleReflow)
                                        .testTag("fullscreen_reflow_button")
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_reflow_mode),
                                        contentDescription = if (readerState.isReflowMode) "Exit Reflow / Liquid Mode" else "Reflow / Liquid Mode",
                                        tint = if (readerState.isReflowMode) Color(0xFF14B8A6) else Color(0xFF0D9488),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = onToggleAutoScroll,
                                modifier = Modifier.size(36.dp).testTag("fullscreen_autoscroll_button")
                            ) {
                                Icon(
                                    Icons.Default.SwapVert,
                                    contentDescription = if (readerState.isAutoScrolling) "Stop Auto Scroll" else "Auto Scroll",
                                    tint = if (readerState.isAutoScrolling) Color(0xFF22C55E) else pillInk.copy(alpha = 0.85f),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            if (settings.showBookmarksButton) {
                                IconButton(
                                    onClick = {
                                        showFullScreenFilterBar = false
                                        showTocBookmarksSheet = true
                                    },
                                    modifier = Modifier.size(36.dp).testTag("fullscreen_bookmarks_button")
                                ) {
                                    Icon(
                                        Icons.Default.Bookmarks,
                                        contentDescription = "Bookmarks",
                                        tint = if (bookmarks.isNotEmpty()) MaterialTheme.colorScheme.primary else pillInk.copy(alpha = 0.85f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showFullScreenFilterBar = !showFullScreenFilterBar },
                                modifier = Modifier.size(36.dp).testTag("fullscreen_filter_toggle_button")
                            ) {
                                Icon(
                                    if (showFullScreenFilterBar) Icons.Default.Close else Icons.Default.AutoStories,
                                    contentDescription = "Display & Kindle mode",
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    showFullScreenFilterBar = false
                                    onToggleFullScreenReader()
                                },
                                modifier = Modifier.size(36.dp).testTag("exit_fullscreen_reader_button")
                            ) {
                                Icon(
                                    Icons.Default.FullscreenExit,
                                    contentDescription = "Exit Full Screen",
                                    tint = Color(0xFFF43F5E),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    if (showFullScreenFilterBar) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            color = pillBg,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, pillBorder),
                            tonalElevation = 6.dp,
                            modifier = Modifier.width(268.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "Kindle Mode",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = pillInk,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = settings.kindleModeEnabled,
                                        onCheckedChange = onToggleKindleMode
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    listOf(
                                        Triple(PdfColorFilterMode.NONE, "Original", Color.White),
                                        Triple(PdfColorFilterMode.SEPIA, "Warm Paper", Color(0xFFF4ECD8)),
                                        Triple(PdfColorFilterMode.AMOLED_NIGHT, "AMOLED", Color.Black)
                                    ).forEach { (mode, label, bg) ->
                                        val selected = activeColorFilterMode == mode
                                        val txtColor = if (mode == PdfColorFilterMode.AMOLED_NIGHT) Color(0xFFE6D5B8) else Color(0xFF2C2C2C)
                                        Surface(
                                            onClick = { onSetPdfColorFilter(mode) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = bg,
                                            border = BorderStroke(
                                                if (selected) 2.dp else 1.dp,
                                                if (selected) Color(0xFF4C8BF5) else pillBorder
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = txtColor,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                            )
                                        }
                                    }
                                }
                                if (activeColorFilterMode != PdfColorFilterMode.NONE) {
                                    Text(
                                        "Warmth: ${(settings.nightWarmth * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = pillInk.copy(alpha = 0.85f)
                                    )
                                    Slider(
                                        value = settings.nightWarmth,
                                        onValueChange = onSetNightWarmth,
                                        valueRange = 0f..1f
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Minimalist Read Aloud Bottom Bar in Full-Screen Mode
            if (readerState.isFullScreenReader && isReadAloudActive && wordLookup == null) {
                MinimalistReadAloudBottomBar(
                    audioState = audioState,
                    onExpandPlayer = onOpenAudiobookSheet,
                    onPrevSentence = onAudioPrevSentence,
                    onTogglePlayPause = onToggleAudioPlayPause,
                    onNextSentence = onAudioNextSentence,
                    onSpeedChange = onAudioSpeedChange,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                )
            }

            // Floating Word Selection Action Menu (auto-positioned away from selected text, hidden while dragging handles)
            if (readerState.showWordActionMenu && readerState.selectedWordBox != null && !isDraggingSelectionHandle) {
                val selBox = readerState.selectedWordBox
                val selBoxes = readerState.selectedWordBoxes
                val firstSel = selBoxes.firstOrNull() ?: selBox
                val lastSel = selBoxes.lastOrNull() ?: selBox
                val selPage = readerState.selectedWordPageIndex ?: activeDoc.currentPage
                val selText = readerState.selectedWordText.ifBlank { selBox.word }
                val wordCenterX = (firstSel.leftNorm + firstSel.rightNorm) / 2f
                val wordCenterY = (firstSel.topNorm + firstSel.bottomNorm) / 2f
                val selMidY = (firstSel.topNorm + lastSel.bottomNorm) / 2f
                val startIdx = readerState.selectedWordStartIndex
                val endIdx = readerState.selectedWordEndIndex
                val totalWords = readerState.selectedPageWords.size
                val menuAlign = if (selMidY < 0.52f) Alignment.BottomCenter else Alignment.TopCenter

                PdfWordSelectionActionMenu(
                    selectedWord = selText,
                    selectedWordCount = selBoxes.size.coerceAtLeast(1),
                    canExpandStart = startIdx != null && startIdx > 0,
                    canShrinkStart = startIdx != null && endIdx != null && startIdx < endIdx,
                    canShrinkEnd = startIdx != null && endIdx != null && endIdx > startIdx,
                    canExpandEnd = endIdx != null && endIdx < totalWords - 1,
                    onExpandStart = { onAdjustWordSelection(true, -1) },
                    onShrinkStart = { onAdjustWordSelection(true, +1) },
                    onShrinkEnd = { onAdjustWordSelection(false, -1) },
                    onExpandEnd = { onAdjustWordSelection(false, +1) },
                    onExpandToSentence = onExpandWordSelectionToSentence,
                    onComment = {
                        onDismissWordActionMenu()
                        editingCommentAnnotation = null
                        textBoxInput = ""
                        pendingNotePlacement = selPage to Triple(AnnotationType.STICKY_NOTE, wordCenterX, wordCenterY)
                    },
                    onHighlight = {
                        onAddMarkupForSelectedWords(AnnotationType.HIGHLIGHT)
                    },
                    onUnderline = {
                        onAddMarkupForSelectedWords(AnnotationType.UNDERLINE)
                    },
                    onStrikethrough = {
                        onAddMarkupForSelectedWords(AnnotationType.STRIKETHROUGH)
                    },
                    onEditText = {
                        onDismissWordActionMenu()
                        onOpenToolSection(ReaderToolSection.EDIT_PDF)
                        onCreateInlineTextEditAt(selPage, wordCenterX, wordCenterY, AnnotationType.EDIT_TEXT) { newId ->
                            selectedAnnotationId = newId
                        }
                    },
                    onCopyText = {
                        onCopyWordText(selText)
                        onDismissWordActionMenu()
                    },
                    onSearchOnWeb = {
                        onSearchSelectedTextOnWeb(selText)
                        onDismissWordActionMenu()
                    },
                    onReadAloudFromWord = {
                        onStartReadAloudFromWord(selPage, firstSel, selText)
                    },
                    onDefine = onDefineSelectedWord,
                    onDismiss = onDismissWordActionMenu,
                    isFullScreenCompact = false,
                    modifier = Modifier
                        .align(menuAlign)
                        .then(
                            if (readerState.isFullScreenReader) {
                                if (menuAlign == Alignment.BottomCenter) {
                                    Modifier.padding(bottom = 26.dp, start = 16.dp, end = 16.dp)
                                } else {
                                    Modifier.padding(top = 26.dp, start = 16.dp, end = 16.dp)
                                }
                            } else if (menuAlign == Alignment.BottomCenter) {
                                Modifier.navigationBarsPadding().padding(bottom = 22.dp, start = 16.dp, end = 16.dp)
                            } else {
                                Modifier.statusBarsPadding().padding(top = 18.dp, start = 16.dp, end = 16.dp)
                            }
                        )
                )
            }

            // Transparent-Backed Adobe-Style Bottom Comment Composer (no dim scrim covering the PDF!)
            pendingNotePlacement?.let { (pageIdx, triple) ->
                val (type, x, y) = triple
                val existingAnn = editingCommentAnnotation
                AdobeCommentComposerBar(
                    value = textBoxInput,
                    onValueChange = { textBoxInput = it },
                    isEditingExisting = existingAnn != null,
                    onSubmit = {
                        val trimmed = textBoxInput.trim()
                        if (trimmed.isNotEmpty()) {
                            if (existingAnn != null) {
                                onUpdateAnnotation(existingAnn.copy(textContent = trimmed))
                            } else {
                                onAddAnnotation(
                                    type,
                                    x,
                                    y,
                                    0.08f,
                                    0.05f,
                                    "",
                                    trimmed,
                                    CommentBubbleStyle().toJson(),
                                    pageIdx,
                                    null
                                )
                            }
                        }
                        selectedAnnotationId = null
                        pendingNotePlacement = null
                        editingCommentAnnotation = null
                        textBoxInput = ""
                    },
                    onDelete = existingAnn?.let { annToDelete ->
                        {
                            selectedAnnotationId = null
                            onDeleteAnnotation(annToDelete.id)
                            pendingNotePlacement = null
                            editingCommentAnnotation = null
                            textBoxInput = ""
                        }
                    },
                    onDismiss = {
                        pendingNotePlacement = null
                        editingCommentAnnotation = null
                        textBoxInput = ""
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            // Clean Floating Auto-Scroll Control Pill (Speed − / Speed + / Stop)
            if (readerState.isAutoScrolling && wordLookup == null && !readerState.showWordActionMenu) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 0.dp,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = if (readerState.isFullScreenReader && isReadAloudActive) 74.dp else 14.dp)
                        .testTag("autoscroll_control_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        IconButton(
                            onClick = {
                                onSetAutoScrollSpeed((settings.autoScrollSpeed - 0.25f).coerceAtLeast(0.5f))
                            },
                            modifier = Modifier.size(34.dp).testTag("autoscroll_slower_button")
                        ) {
                            Text("−", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                        Text(
                            text = "Auto Scroll ${String.format("%.2gx", settings.autoScrollSpeed)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        IconButton(
                            onClick = {
                                onSetAutoScrollSpeed((settings.autoScrollSpeed + 0.25f).coerceAtMost(3.0f))
                            },
                            modifier = Modifier.size(34.dp).testTag("autoscroll_faster_button")
                        ) {
                            Text("+", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                        IconButton(
                            onClick = onToggleAutoScroll,
                            modifier = Modifier.size(34.dp).testTag("autoscroll_stop_button")
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Stop Auto Scroll",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Clean Tap-to-Meaning Dictionary Floating Card (keeps tapped PDF word visible above!)
            if (wordLookup != null) {
                DictionaryPopupCard(
                    lookup = wordLookup,
                    languageLabel = settings.language.nativeLabel,
                    onSpeak = { onSpeakWord(wordLookup.word) },
                    onSaveWord = onSaveWordLookup,
                    onOpenVocabulary = {
                        onDismissWordLookup()
                        onOpenVocabularyTab()
                    },
                    onDismiss = onDismissWordLookup,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(14.dp)
                )
            }
            }

            // Wide-tablet docked Pages & Bookmarks Navigator Panel (Adobe Acrobat iPad style)
            if (isWideTablet && showTabletOutlinePanel && showTabletSideRail) {
                val tocItems = remember(activeDoc.tocJson) { parseTocJson(activeDoc.tocJson) }
                TabletPagesOutlineSidePanel(
                    pageCount = activeDoc.pageCount,
                    currentPage = activeDoc.currentPage,
                    tocItems = tocItems,
                    bookmarks = bookmarks,
                    onJumpToPage = jumpToPageInstant,
                    onAddBookmarkClick = {
                        bookmarkLabel = "Page ${activeDoc.currentPage + 1}"
                        showBookmarkDialog = true
                    },
                    onDeleteBookmark = onDeleteBookmark,
                    onClose = { showTabletOutlinePanel = false }
                )
            }
        }

        if (!readerState.isFullScreenReader) {
            if (isReadAloudActive) {
                // Minimalist Adobe-Style Read Aloud Bottom Mini-Bar
                MinimalistReadAloudBottomBar(
                    audioState = audioState,
                    onExpandPlayer = onOpenAudiobookSheet,
                    onPrevSentence = onAudioPrevSentence,
                    onTogglePlayPause = onToggleAudioPlayPause,
                    onNextSentence = onAudioNextSentence,
                    onSpeedChange = onAudioSpeedChange
                )
            } else if (isTablet) {
                // On tablets, tools live in the Adobe iPad-style left vertical rail.
                // Show contextual inline text formatting bar at the bottom ONLY when editing an inline text block!
                if (activeToolSection == ReaderToolSection.EDIT_PDF && selectedTextAnn != null) {
                    EditPdfModeBottomBar(
                        activeTool = readerState.activeTool,
                        selectedTextAnnotation = selectedTextAnn,
                        downloadedFontIds = downloadedFontIds,
                        downloadingFontId = downloadingFontId,
                        onDownloadFont = onDownloadFont,
                        onSelectAddText = {
                            selectedAnnotationId = null
                            onSelectEditorTool(EditorToolMode.EDIT_TEXT)
                        },
                        onSelectAddImage = {
                            selectedAnnotationId = null
                            onSelectEditorTool(EditorToolMode.IMAGE)
                            onInsertImageAt(activeDoc.currentPage, 0.5f, 0.45f)
                        },
                        onUpdateSelectedAnnotation = onUpdateAnnotation
                    )
                }
            } else if (isAnyToolModeOpen) {
                when (activeToolSection) {
                    ReaderToolSection.HIGHLIGHT -> HighlightModeBottomBar(
                        activeTool = readerState.activeTool,
                        activeColorArgb = readerState.activeColorArgb,
                        onSelectTool = onSelectEditorTool,
                        onSelectColor = onSelectEditorColor
                    )

                    ReaderToolSection.DRAW -> DrawModeBottomBar(
                        activeTool = readerState.activeTool,
                        activeColorArgb = readerState.activeColorArgb,
                        activeStrokeWidth = readerState.activeStrokeWidth,
                        snapToShapeEnabled = readerState.snapToShapeEnabled,
                        onSelectTool = onSelectEditorTool,
                        onSelectColor = onSelectEditorColor,
                        onSelectStrokeWidth = onSelectStrokeWidth,
                        onToggleSnapToShape = onToggleSnapToShape
                    )

                    ReaderToolSection.FILL_SIGN -> FillSignModeBottomBar(
                        activeTool = readerState.activeTool,
                        activeColorArgb = readerState.activeColorArgb,
                        activeStrokeWidth = readerState.activeStrokeWidth,
                        savedSignatureJson = settings.savedSignatureJson,
                        savedInitialsJson = settings.savedInitialsJson,
                        onSelectTool = onSelectEditorTool,
                        onSelectColor = onSelectEditorColor,
                        onSelectStrokeWidth = onSelectStrokeWidth,
                        onAddSignatureClick = {
                            pendingSignaturePos = PendingSignatureTarget(activeDoc.currentPage, 0.5f, 0.65f, isInitials = false)
                        },
                        onAddInitialsClick = {
                            pendingSignaturePos = PendingSignatureTarget(activeDoc.currentPage, 0.5f, 0.65f, isInitials = true)
                        },
                        onPlaceSavedSignature = { placeSavedSignaturePreset(settings.savedSignatureJson, false) },
                        onPlaceSavedInitials = { placeSavedSignaturePreset(settings.savedInitialsJson, true) },
                        onClearSavedSignature = { onSaveSignaturePreset("", false) },
                        onClearSavedInitials = { onSaveSignaturePreset("", true) },
                        onOpenStampPicker = {
                            pendingStampPos = Triple(activeDoc.currentPage, 0.5f, 0.5f)
                        }
                    )

                    ReaderToolSection.COMMENT -> CommentModeBottomBar(
                        activeTool = readerState.activeTool,
                        isRecordingVoice = readerState.isRecordingVoiceNote,
                        onSelectTextComment = { onSelectEditorTool(EditorToolMode.STICKY_NOTE) },
                        onToggleVoiceComment = onToggleVoiceRecord
                    )

                    ReaderToolSection.EDIT_PDF -> EditPdfModeBottomBar(
                        activeTool = readerState.activeTool,
                        selectedTextAnnotation = selectedTextAnn,
                        downloadedFontIds = downloadedFontIds,
                        downloadingFontId = downloadingFontId,
                        onDownloadFont = onDownloadFont,
                        onSelectAddText = {
                            selectedAnnotationId = null
                            onSelectEditorTool(EditorToolMode.EDIT_TEXT)
                        },
                        onSelectAddImage = {
                            selectedAnnotationId = null
                            onSelectEditorTool(EditorToolMode.IMAGE)
                            onInsertImageAt(activeDoc.currentPage, 0.5f, 0.45f)
                        },
                        onUpdateSelectedAnnotation = onUpdateAnnotation
                    )

                    ReaderToolSection.NONE -> Unit
                }
            } else {
                // Phone Compact Reader Bottom Action Toolbar (Each button opens ONLY its own dedicated separate mode!)
                Surface(
                    color = if (isAmoledNight) Color(0xFF080808) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (isAmoledNight) Color(0xFF1F1D1A) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ReaderBottomToolItem(
                            icon = Icons.Default.Edit,
                            label = "Edit PDF",
                            tint = Color(0xFFEC4899),
                            testTag = "reader_bottom_edit",
                            onClick = { onOpenToolSection(ReaderToolSection.EDIT_PDF) }
                        )
                        ReaderBottomToolItem(
                            icon = Icons.Default.ChatBubbleOutline,
                            label = "Comment",
                            tint = Color(0xFFF59E0B),
                            testTag = "reader_bottom_comment",
                            onClick = { onOpenToolSection(ReaderToolSection.COMMENT) }
                        )
                        ReaderBottomToolItem(
                            icon = Icons.Default.BorderColor,
                            label = "Highlight",
                            tint = Color(0xFFEAB308),
                            testTag = "reader_bottom_highlight",
                            onClick = { onOpenToolSection(ReaderToolSection.HIGHLIGHT) }
                        )
                        ReaderBottomToolItem(
                            icon = Icons.Default.Brush,
                            label = "Draw",
                            tint = Color(0xFFEF4444),
                            testTag = "reader_bottom_draw",
                            onClick = { onOpenToolSection(ReaderToolSection.DRAW) }
                        )
                        ReaderBottomToolItem(
                            icon = Icons.Default.Draw,
                            label = "Fill & Sign",
                            tint = Color(0xFF6366F1),
                            testTag = "reader_bottom_sign",
                            onClick = { onOpenToolSection(ReaderToolSection.FILL_SIGN) }
                        )
                        ReaderBottomToolItem(
                            icon = Icons.Default.Apps,
                            label = "More tools",
                            tint = Color(0xFF14B8A6),
                            testTag = "reader_more_tools_button",
                            onClick = { showMoreToolsSheet = true }
                        )
                    }
                }
            }
        }
        }

        // Slide-Out Custom Bookmarks & Contents Side Panel (instant jump across all reading modes)
        val slideOutTocItems = remember(activeDoc.tocJson) { parseTocJson(activeDoc.tocJson) }
        BookmarksSlideOutPanel(
            visible = showTocBookmarksSheet,
            bookmarks = bookmarks,
            tocItems = slideOutTocItems,
            currentPage = activeDoc.currentPage,
            pageCount = activeDoc.pageCount,
            pageBitmaps = readerState.pageBitmaps,
            colorFilterMode = activeColorFilterMode,
            nightWarmth = settings.nightWarmth,
            onRequestPageBitmap = onRequestPageBitmap,
            onJumpToPage = jumpToPageInstant,
            onAddBookmark = onAddBookmark,
            onDeleteBookmark = onDeleteBookmark,
            onDismiss = { showTocBookmarksSheet = false }
        )
    }

    // Clean, spacious Save Changes Prompt (zero button text wrapping on any screen size)
    if (readerState.showSaveEditPrompt) {
        Dialog(
            onDismissRequest = onDismissSaveEditPrompt,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .widthIn(min = 280.dp, max = 396.dp),
                shape = FolioDialogShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 0.dp,
                shadowElevation = 24.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Save,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = "Save changes to PDF?",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Do you want to save your edits into \"${activeDoc.title}\" before closing?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    FolioDialogConfirmButton(
                        text = "Save changes",
                        onClick = {
                            selectedAnnotationId = null
                            onConfirmSaveEditsAndClose()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("save_edits_confirm_button")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                selectedAnnotationId = null
                                onDiscardUnsavedEdits()
                            },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("save_edits_discard_button")
                        ) {
                            Text(
                                text = "Discard",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        FolioDialogCancelButton(
                            text = "Cancel",
                            onClick = onDismissSaveEditPrompt,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("save_edits_cancel_button")
                        )
                    }
                }
            }
        }
    }

    // Adobe-Inspired View Settings Sheet (Continuous, Single, Horizontal, Book, Reflow, Original / Sepia / AMOLED)
    if (showViewSettingsSheet) {
        ReaderViewSettingsSheet(
            settings = settings,
            isReflowMode = readerState.isReflowMode,
            isFullScreen = readerState.isFullScreenReader,
            onSelectScrollMode = onSetPdfScrollMode,
            onToggleReflow = onToggleReflow,
            onSelectColorFilter = onSetPdfColorFilter,
            onSetWarmth = onSetNightWarmth,
            onToggleKindleMode = onToggleKindleMode,
            onToggleTapToTurn = onToggleTapToTurn,
            onToggleFullScreen = onToggleFullScreenReader,
            onToggleAutoCrop = onToggleAutoCrop,
            onToggleContrast = onToggleContrast,
            onSetReflowFontSize = onSetReflowFontSize,
            onDismiss = { showViewSettingsSheet = false }
        )
    }

    if (showGoToPageDialog) {
        GoToPageNumberDialog(
            currentPage = activeDoc.currentPage + 1,
            totalPages = activeDoc.pageCount.coerceAtLeast(1),
            onDismiss = { showGoToPageDialog = false },
            onConfirmPage = { oneBasedPage ->
                showGoToPageDialog = false
                jumpToPage((oneBasedPage - 1).coerceIn(0, (activeDoc.pageCount - 1).coerceAtLeast(0)))
            }
        )
    }

    // Adobe-Inspired Document Options Bottom Sheet (⋮)
    if (showOptionsSheet) {
        ReaderOptionsBottomSheet(
            doc = activeDoc,
            annotationsCount = annotations.size,
            isAutoScrolling = readerState.isAutoScrolling,
            isReflowMode = readerState.isReflowMode,
            driveSyncBadgeText = readerState.driveSyncBadgeText,
            onToggleFavorite = { onToggleFavoriteActive(activeDoc) },
            onPrint = { onPrintActive(activeDoc) },
            onOpenViewSettings = { showViewSettingsSheet = true },
            onToggleReflow = onToggleReflow,
            onOpenPages = { showPagesSheet = true },
            onToggleFullScreen = onToggleFullScreenReader,
            onOpenVocabulary = onOpenVocabularyTab,
            onOpenBookmarks = { showTocBookmarksSheet = true },
            onOpenComments = { showAnnotationsDrawer = true },
            onAddBookmark = {
                bookmarkLabel = "Page ${activeDoc.currentPage + 1}"
                showBookmarkDialog = true
            },
            onOpenEditPdf = { onOpenToolSection(ReaderToolSection.EDIT_PDF) },
            onSetPassword = { showSetPasswordDialog = true },
            onOpenNewWindow = onOpenNewWindow,
            onTranslateWholePdf = onToggleWholeViewTranslation,
            onToggleAutoScroll = onToggleAutoScroll,
            onReadAloud = onOpenAudiobookSheet,
            onSaveCopy = onSaveCopy,
            onSaveToGoogleDrive = onSaveToGoogleDrive,
            onDismiss = { showOptionsSheet = false }
        )
    }

    if (showPagesSheet) {
        ReaderPagesGridSheet(
            totalPages = activeDoc.pageCount.coerceAtLeast(1),
            currentPage = activeDoc.currentPage,
            pageBitmaps = readerState.pageBitmaps,
            onRequestPageBitmap = onRequestPageBitmap,
            onSelectPage = { pageIdx -> jumpToPage(pageIdx) },
            onOpenGoToPageDialog = { showGoToPageDialog = true },
            onDismiss = { showPagesSheet = false }
        )
    }

    if (showSetPasswordDialog) {
        ReaderSetPasswordDialog(
            docTitle = activeDoc.title,
            onConfirmPassword = { pwd -> onSetPasswordActivePdf(activeDoc, pwd) },
            onDismiss = { showSetPasswordDialog = false }
        )
    }

    // More Tools Colored Icon Grid Sheet
    if (showMoreToolsSheet) {
        ReaderMoreToolsSheet(
            onTranslateWholePdf = onToggleWholeViewTranslation,
            onReadAloud = onOpenAudiobookSheet,
            onEditPdf = { onOpenToolSection(ReaderToolSection.EDIT_PDF) },
            onOpenNewWindow = onOpenNewWindow,
            onOpenViewSettings = { showViewSettingsSheet = true },
            onOpenVocabulary = onOpenVocabularyTab,
            onToggleFullScreen = onToggleFullScreenReader,
            onDismiss = { showMoreToolsSheet = false }
        )
    }

    // Comment composer is rendered inline at bottom of reader overlay (transparent PDF above, no modal dialog box)

    pendingFoxitEdit?.let { req ->
        val dialogTitle = when {
            req.existingAnnotation != null -> "Edit PDF Text"
            req.type == AnnotationType.EDIT_TEXT -> "Edit PDF Text (Matched Font)"
            req.type == AnnotationType.FORM_FIELD -> "Fill Form Field (Matched Font)"
            else -> "Add Styled PDF Text"
        }
        FoxitTextEditDialog(
            title = dialogTitle,
            initialText = req.initialText,
            initialStyle = req.initialStyle,
            initialInkColorArgb = req.initialInkColorArgb,
            isFormMode = req.type == AnnotationType.FORM_FIELD,
            downloadedFontIds = downloadedFontIds,
            downloadingFontId = downloadingFontId,
            onDownloadFont = onDownloadFont,
            onDismiss = { pendingFoxitEdit = null },
            onConfirm = { newText, styleMeta, inkColorArgb ->
                val existing = req.existingAnnotation
                if (existing != null) {
                    onUpdateAnnotation(
                        existing.copy(
                            textContent = newText,
                            colorArgb = inkColorArgb,
                            extraPathOrLabel = styleMeta.toJson()
                        )
                    )
                } else {
                    onAddAnnotation(
                        req.type,
                        req.xNorm,
                        req.yNorm,
                        req.widthNorm,
                        req.heightNorm,
                        "",
                        newText,
                        styleMeta.toJson(),
                        req.pageIndex,
                        inkColorArgb
                    )
                }
                pendingFoxitEdit = null
            }
        )
    }

    pendingSignaturePos?.let { target ->
        SignaturePadDialog(
            tapX = target.xNorm,
            tapY = target.yNorm,
            isInitials = target.isInitials,
            initialColorArgb = readerState.activeColorArgb,
            onDismiss = { pendingSignaturePos = null },
            onPickSignatureImage = {
                pendingSignaturePos = null
                onPickSignatureImageAt(target.pageIndex, target.xNorm, target.yNorm)
            },
            onPlaceVectorSignature = { strokeJson, presetJson, bx, by, bw, bh, sigColor, strokeWidthTag ->
                if (presetJson != null) {
                    onSaveSignaturePreset(presetJson, target.isInitials)
                }
                onAddAnnotation(
                    AnnotationType.SIGNATURE,
                    bx,
                    by,
                    bw,
                    bh,
                    strokeJson,
                    if (target.isInitials) "Initials" else "Signed",
                    strokeWidthTag,
                    target.pageIndex,
                    sigColor
                )
                pendingSignaturePos = null
            },
            onPlaceTypedSignature = { typedText, styleMetaJson, presetJson, bx, by, bw, bh, sigColor ->
                if (presetJson != null) {
                    onSaveSignaturePreset(presetJson, target.isInitials)
                }
                onAddAnnotation(
                    AnnotationType.FORM_FIELD,
                    bx,
                    by,
                    bw,
                    bh,
                    "",
                    typedText,
                    styleMetaJson,
                    target.pageIndex,
                    sigColor
                )
                pendingSignaturePos = null
            }
        )
    }

    pendingStampPos?.let { (pageIdx, x, y) ->
        QuickStampPickerDialog(
            initialColorArgb = readerState.activeColorArgb,
            onDismiss = { pendingStampPos = null },
            onPickStamp = { stamp, stampColor ->
                onAddAnnotation(AnnotationType.STAMP, x, y, 0.34f, 0.07f, "", stamp, "", pageIdx, stampColor)
                pendingStampPos = null
            }
        )
    }

    // Compact floating dark quick-controls card (never takes full screen, no unnecessary Zoom row)
    fullScreenMenuAnchor?.let { anchor ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                    onClick = { fullScreenMenuAnchor = null }
                )
        ) {
            val menuBg = Color(0xFF141416)
            val menuBorder = Color(0xFF2E2E34)
            val menuDivider = Color(0xFF29292F)
            val menuInk = Color(0xFFF4F4F5)
            val mutedInk = Color(0xFFA1A1AA)

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = menuBg,
                contentColor = menuInk,
                tonalElevation = 0.dp,
                shadowElevation = 22.dp,
                border = BorderStroke(1.dp, menuBorder),
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(232.dp)
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("compact_floating_controls_menu")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Compact paper filter pills row (Original | Sepia | Night)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        listOf(
                            "Original" to PdfColorFilterMode.NONE,
                            "Sepia" to PdfColorFilterMode.SEPIA,
                            "Night" to PdfColorFilterMode.AMOLED_NIGHT
                        ).forEach { (lbl, mode) ->
                            val selected = activeColorFilterMode == mode
                            Surface(
                                onClick = { onSetPdfColorFilter(mode) },
                                shape = RoundedCornerShape(6.dp),
                                color = if (selected) Color(0xFF2563EB).copy(alpha = 0.24f) else Color(0xFF1F1F24),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) Color(0xFF3B82F6) else menuBorder
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 7.dp)
                                ) {
                                    Text(
                                        lbl,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) Color(0xFF93C5FD) else menuInk,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = menuDivider, thickness = 0.8.dp)

                    @Composable
                    fun CompactFloatingRow(
                        icon: ImageVector,
                        label: String,
                        badge: String? = null,
                        tint: Color = menuInk,
                        badgeColor: Color = mutedInk,
                        onClick: () -> Unit
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onClick)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(
                                label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = menuInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (badge != null) {
                                Text(
                                    badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = badgeColor
                                )
                            }
                        }
                    }

                    CompactFloatingRow(
                        icon = Icons.Default.FormatListNumbered,
                        label = "Go to page",
                        badge = "${activeDoc.currentPage + 1}/${activeDoc.pageCount}",
                        badgeColor = Color(0xFF60A5FA)
                    ) {
                        fullScreenMenuAnchor = null
                        showGoToPageDialog = true
                    }
                    if (settings.showBookmarksButton) {
                        CompactFloatingRow(
                            icon = Icons.Default.Bookmarks,
                            label = "Bookmarks",
                            badge = "${bookmarks.size}"
                        ) {
                            fullScreenMenuAnchor = null
                            showTocBookmarksSheet = true
                        }
                    }
                    CompactFloatingRow(
                        icon = Icons.Default.SwapVert,
                        label = "Auto scroll",
                        badge = if (readerState.isAutoScrolling) "ON" else "OFF",
                        badgeColor = if (readerState.isAutoScrolling) Color(0xFF4ADE80) else mutedInk
                    ) {
                        fullScreenMenuAnchor = null
                        onToggleAutoScroll()
                    }
                    CompactFloatingRow(
                        icon = Icons.Default.AutoStories,
                        label = "Reflow mode",
                        badge = if (readerState.isReflowMode) "ON" else "OFF",
                        badgeColor = if (readerState.isReflowMode) Color(0xFF2DD4BF) else mutedInk
                    ) {
                        fullScreenMenuAnchor = null
                        onToggleReflow()
                    }
                    CompactFloatingRow(
                        icon = Icons.Default.Translate,
                        label = "Translate",
                        badge = if (readerState.isWholeViewTranslated) "ON" else "OFF",
                        badgeColor = if (readerState.isWholeViewTranslated) Color(0xFF38BDF8) else mutedInk
                    ) {
                        fullScreenMenuAnchor = null
                        onToggleWholeViewTranslation()
                    }
                    CompactFloatingRow(
                        icon = Icons.Default.Abc,
                        label = "Vocabulary",
                        badge = if (tapVocabEffective) "ON" else "OFF",
                        badgeColor = if (tapVocabEffective) Color(0xFF4ADE80) else mutedInk
                    ) {
                        fullScreenMenuAnchor = null
                        onToggleTapVocab()
                    }

                    HorizontalDivider(color = menuDivider, thickness = 0.8.dp)

                    val isAudioPlayingNow = audioState.sentences.isNotEmpty()
                    CompactFloatingRow(
                        icon = Icons.Default.Headphones,
                        label = "Read aloud",
                        badge = if (isAudioPlayingNow) "ON" else null,
                        tint = Color(0xFF60A5FA),
                        badgeColor = Color(0xFF60A5FA)
                    ) {
                        fullScreenMenuAnchor = null
                        if (isAudioPlayingNow) onOpenAudiobookSheet() else onStartReadAloud()
                    }
                    CompactFloatingRow(
                        icon = Icons.Default.Search,
                        label = "Search"
                    ) {
                        fullScreenMenuAnchor = null
                        showInPdfSearch = true
                    }
                    if (!readerState.isReflowMode) {
                        CompactFloatingRow(
                            icon = Icons.Default.TextFields,
                            label = "Select word here"
                        ) {
                            fullScreenMenuAnchor = null
                            onPdfWordLongPress(anchor.first, anchor.second, anchor.third)
                        }
                    }
                    CompactFloatingRow(
                        icon = Icons.Default.Settings,
                        label = "Settings"
                    ) {
                        fullScreenMenuAnchor = null
                        if (readerState.isFullScreenReader) onToggleFullScreenReader()
                        onOpenSettingsTab()
                    }

                    if (readerState.isFullScreenReader) {
                        HorizontalDivider(color = menuDivider, thickness = 0.8.dp)
                        CompactFloatingRow(
                            icon = Icons.Default.FullscreenExit,
                            label = "Exit full screen",
                            tint = Color(0xFFFB7185)
                        ) {
                            fullScreenMenuAnchor = null
                            onToggleFullScreenReader()
                        }
                    }
                }
            }
        }
    }

    if (showSmartRedactDialog) {
        SmartRedactDialog(
            onDismiss = { showSmartRedactDialog = false },
            onRunSmartRedact = { keyword ->
                showSmartRedactDialog = false
                onRunSmartRedact(keyword)
            }
        )
    }

    if (showBookmarkDialog) {
        FolioAlertDialog(
            onDismissRequest = { showBookmarkDialog = false },
            title = { Text("Add Custom Bookmark") },
            text = {
                OutlinedTextField(
                    value = bookmarkLabel,
                    onValueChange = { bookmarkLabel = it },
                    label = { Text("Bookmark label") },
                    singleLine = true,
                    shape = FolioDialogInputShape,
                    colors = folioDialogTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                FolioDialogConfirmButton(
                    text = "Save",
                    enabled = bookmarkLabel.isNotBlank(),
                    onClick = { onAddBookmark(bookmarkLabel); showBookmarkDialog = false }
                )
            },
            dismissButton = { FolioDialogCancelButton(onClick = { showBookmarkDialog = false }) }
        )
    }

    // Slide-out Custom Bookmarks panel is rendered as an overlay inside the Reader BoxWithConstraints above.

    if (showAnnotationsDrawer) {
        FolioBottomSheet(
            onDismissRequest = { showAnnotationsDrawer = false }
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Comment List (${annotations.size})", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = { onExportHighlights(); showAnnotationsDrawer = false }) {
                        Icon(Icons.Default.Share, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export")
                    }
                }
                if (annotations.isEmpty()) {
                    Text("No annotations on this document yet. Tap Edit PDF to start annotating.", style = MaterialTheme.typography.bodySmall)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(280.dp)) {
                        items(annotations, key = { it.id }) { ann ->
                            Surface(
                                onClick = { jumpToPage(ann.pageIndex); showAnnotationsDrawer = false },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${ann.type} • Page ${ann.pageIndex + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        if (ann.textContent.isNotBlank()) {
                                            Text(ann.textContent, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                        }
                                    }
                                    IconButton(onClick = { onDeleteAnnotation(ann.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete annotation")
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ReadAloudPillToggle(
    isActive: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor = if (isActive) Color(0xFF4C8BF5) else Color(0xFF3E4046)
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(20.dp),
        color = trackColor,
        modifier = modifier
            .width(56.dp)
            .height(30.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp),
            contentAlignment = if (isActive) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier.size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Headphones,
                        contentDescription = if (isActive) "Stop Read Aloud" else "Start Read Aloud",
                        tint = if (isActive) Color(0xFF2563EB) else Color(0xFF141416),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MinimalistReadAloudBottomBar(
    audioState: AudiobookState,
    onExpandPlayer: () -> Unit,
    onPrevSentence: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextSentence: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSpeedMenu by remember { mutableStateOf(false) }
    val total = audioState.sentences.size.coerceAtLeast(1)
    val progress = ((audioState.currentSentenceIndex + 1).toFloat() / total.toFloat()).coerceIn(0f, 1f)

    val barBg = MaterialTheme.colorScheme.surface
    val barInk = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    val menuBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val pillBg = MaterialTheme.colorScheme.surfaceContainerHighest

    Surface(
        color = barBg,
        contentColor = barInk,
        tonalElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_reading_tracker_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            LinearProgressIndicator(
                progress = { progress },
                color = accent,
                trackColor = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                // Circular Up Arrow to open full minimalist Audiobook Player
                Surface(
                    onClick = onExpandPlayer,
                    shape = CircleShape,
                    color = pillBg,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("live_reading_open_settings_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.KeyboardArrowUp,
                            contentDescription = "Open Read Aloud player",
                            tint = barInk,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                IconButton(onClick = onPrevSentence, modifier = Modifier.size(44.dp)) {
                    Icon(
                        Icons.Default.Replay10,
                        contentDescription = "Previous sentence",
                        tint = barInk,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(Modifier.width(8.dp))

                IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(48.dp)) {
                    Icon(
                        if (audioState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (audioState.isPlaying) "Pause" else "Play",
                        tint = barInk,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(Modifier.width(8.dp))

                IconButton(onClick = onNextSentence, modifier = Modifier.size(44.dp)) {
                    Icon(
                        Icons.Default.Forward10,
                        contentDescription = "Next sentence",
                        tint = barInk,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(Modifier.weight(1f))

                // Speed Selector (1.0x / 1.75x) with solid theme menu
                Box {
                    TextButton(
                        onClick = { showSpeedMenu = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("mini_bar_speed_button")
                    ) {
                        Text(
                            text = formatSpeedLabel(audioState.speechRate),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                            color = barInk
                        )
                    }
                    DropdownMenu(
                        expanded = showSpeedMenu,
                        onDismissRequest = { showSpeedMenu = false },
                        containerColor = menuBg
                    ) {
                        READ_ALOUD_SPEED_PRESETS.forEach { preset ->
                            val selected = kotlin.math.abs(audioState.speechRate - preset) < 0.06f
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = formatSpeedLabel(preset),
                                        color = barInk,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                trailingIcon = {
                                    if (selected) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = "Selected speed",
                                            tint = accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                },
                                onClick = {
                                    showSpeedMenu = false
                                    onSpeedChange(preset)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun findMatchingPdfPages(
    query: String,
    extractedTextCache: String,
    currentPageText: String,
    currentPageIndex: Int
): List<Int> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return emptyList()
    val matches = linkedSetOf<Int>()
    if (extractedTextCache.isNotBlank()) {
        val pageRegex = Regex("---\\s*Page\\s*(\\d+)\\s*---")
        val headers = pageRegex.findAll(extractedTextCache).toList()
        if (headers.isNotEmpty()) {
            headers.forEachIndexed { idx, match ->
                val pageNum = (match.groupValues[1].toIntOrNull() ?: (idx + 1)) - 1
                val start = match.range.last + 1
                val end = headers.getOrNull(idx + 1)?.range?.first ?: extractedTextCache.length
                val slice = extractedTextCache.substring(start, end)
                if (slice.lowercase().contains(q)) {
                    matches.add(pageNum.coerceAtLeast(0))
                }
            }
        } else if (extractedTextCache.lowercase().contains(q)) {
            matches.add(currentPageIndex.coerceAtLeast(0))
        }
    }
    if (currentPageText.lowercase().contains(q)) {
        matches.add(currentPageIndex.coerceAtLeast(0))
    }
    return matches.sorted()
}

@Composable
private fun ReaderBottomToolItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(21.dp),
            tint = tint
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            maxLines = 1,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private data class PendingFoxitTextEdit(
    val pageIndex: Int,
    val type: AnnotationType,
    val existingAnnotation: AnnotationEntity?,
    val xNorm: Float,
    val yNorm: Float,
    val widthNorm: Float,
    val heightNorm: Float,
    val initialText: String,
    val initialStyle: PdfTextStyleMeta,
    val initialInkColorArgb: Long
)

@Composable
private fun InPlaceTranslationOverlayBar(
    activeLang: SupportedLanguage,
    isTranslating: Boolean,
    progressLabel: String,
    onSelectLanguage: (SupportedLanguage) -> Unit,
    onCloseOverlay: () -> Unit
) {
    var showLangMenu by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box {
                    AssistChip(
                        onClick = { showLangMenu = true },
                        label = { Text("Translate: ${activeLang.displayName}", maxLines = 1) },
                        leadingIcon = { Icon(Icons.Default.Translate, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("overlay_translate_lang_chip")
                    )
                    DropdownMenu(
                        expanded = showLangMenu,
                        onDismissRequest = { showLangMenu = false },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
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
                    onClick = onCloseOverlay,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("back_to_original_pdf_button")
                ) {
                    Text("Original", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        if (isTranslating) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    progressLabel.ifBlank { "Translating to ${activeLang.displayName}…" },
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun PdfPageCanvasItem(
    docId: Long,
    pageIndex: Int,
    bitmap: Bitmap?,
    zoomScale: Float,
    onZoomChange: (Float) -> Unit,
    trackPageBounds: Boolean = false,
    onPageBoundsChanged: (Int, Rect) -> Unit = { _, _ -> },
    colorFilter: ColorFilter?,
    colorFilterMode: PdfColorFilterMode,
    nightWarmth: Float,
    isFullScreen: Boolean,
    tapToTurnEnabled: Boolean,
    tapVocabEnabled: Boolean,
    activeTool: EditorToolMode,
    activeColorArgb: Long,
    activeStrokeWidth: Float,
    snapToShapeEnabled: Boolean,
    isEditModeOpen: Boolean,
    selectedAnnotationId: Long?,
    onSelectAnnotationId: (Long?) -> Unit,
    annotations: List<AnnotationEntity>,
    pageWordBoxes: List<com.example.engine.WordBoundingBox> = emptyList(),
    downloadedFontIds: Set<String> = emptySet(),
    translatedBlocks: List<TranslatedTextBlock>,
    readingHighlightBoxes: List<ReadingHighlightBox> = emptyList(),
    activeReadingWordBox: ReadingHighlightBox? = null,
    searchMatchBoxes: List<com.example.engine.WordBoundingBox> = emptyList(),
    activeSearchMatchBox: com.example.engine.WordBoundingBox? = null,
    isTranslatingOverlay: Boolean,
    selectedWordBox: com.example.engine.WordBoundingBox?,
    selectedWordLineBoxes: List<com.example.engine.WordBoundingBox> = emptyList(),
    selectedPageWords: List<com.example.engine.WordBoundingBox> = emptyList(),
    selectedWordStartIndex: Int? = null,
    selectedWordEndIndex: Int? = null,
    showWordSelectionHandles: Boolean = false,
    onSelectionRangeChanged: (Int, Int) -> Unit = { _, _ -> },
    onSelectionDragStateChanged: (Boolean) -> Unit = {},
    pendingCommentPin: Pair<Float, Float>? = null,
    pendingCommentText: String = "",
    pendingCommentIsCallout: Boolean = false,
    pendingCommentStyle: CommentBubbleStyle = CommentBubbleStyle(),
    onPageTap: (Float, Float) -> Unit,
    onPageLongPress: (Float, Float) -> Unit = { _, _ -> },
    onTapPrevPage: () -> Unit,
    onTapNextPage: () -> Unit,
    onDoubleTapFullScreen: () -> Unit,
    onAddAnnotation: (AnnotationType, Float, Float, Float, Float, String, String, String) -> Unit,
    onAddTextMarkup: (AnnotationType, Float, Float, Float, Float, Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onUpdateAnnotation: (AnnotationEntity) -> Unit,
    onDeleteAnnotation: (Long) -> Unit,
    onEraseNear: (Float, Float) -> Unit,
    onRequestEditText: (Float, Float) -> Unit,
    onRequestTextInput: (AnnotationType, Float, Float) -> Unit,
    onRequestSignaturePad: (Float, Float) -> Unit,
    onRequestStampPicker: (Float, Float) -> Unit,
    onRequestFormFill: (Float, Float) -> Unit,
    onRequestInsertImageAt: (Float, Float) -> Unit,
    onEditExistingAnnotation: (AnnotationEntity) -> Unit
) {
    if (bitmap == null || bitmap.isRecycled) {
        Surface(
            shape = RectangleShape,
            color = if (colorFilterMode == PdfColorFilterMode.AMOLED_NIGHT) Color(0xFF0A0A0A) else MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxWidth()
                .height(420.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
            }
        }
        return
    }

    val aspect = (bitmap.width.toFloat() / bitmap.height.toFloat().coerceAtLeast(1f)).coerceIn(0.45f, 1.8f)
    val needsOffscreenBlend = remember(
        colorFilterMode,
        activeReadingWordBox,
        selectedWordBox,
        selectedWordLineBoxes,
        showWordSelectionHandles,
        annotations,
        activeTool
    ) {
        colorFilterMode != PdfColorFilterMode.AMOLED_NIGHT && (
            activeReadingWordBox != null ||
                (!showWordSelectionHandles && (selectedWordBox != null || selectedWordLineBoxes.isNotEmpty())) ||
                activeTool == EditorToolMode.HIGHLIGHT ||
                annotations.any { it.type == AnnotationType.HIGHLIGHT.name }
            )
    }
    BoxWithConstraints(
        modifier = Modifier
            .widthIn(max = 860.dp)
            .fillMaxWidth()
            .aspectRatio(aspect)
            .clip(RectangleShape)
            .then(
                if (trackPageBounds) {
                    Modifier.onGloballyPositioned { coords ->
                        onPageBoundsChanged(pageIndex, coords.boundsInRoot())
                    }
                } else {
                    Modifier
                }
            )
            .then(
                if (needsOffscreenBlend) {
                    Modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                } else {
                    Modifier
                }
            )
    ) {
        val pageWidthDp = maxWidth
        val pageHeightDp = maxHeight

        // Exact Original PDF Bitmap (uses live PointerInputScope size so full-screen word tap, long-press word select & tap-to-turn are always exact!)
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "PDF page ${pageIndex + 1}",
            contentScale = ContentScale.FillBounds,
            colorFilter = colorFilter,
            filterQuality = FilterQuality.High,
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (activeTool == EditorToolMode.NONE && !isEditModeOpen) {
                        Modifier.pointerInput(docId, pageIndex, isFullScreen, tapToTurnEnabled, tapVocabEnabled) {
                            detectTapGestures(
                                onDoubleTap = { onDoubleTapFullScreen() },
                                onLongPress = { offset ->
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    onPageLongPress(
                                        (offset.x / w).coerceIn(0f, 1f),
                                        (offset.y / h).coerceIn(0f, 1f)
                                    )
                                },
                                onTap = { offset ->
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    val xNorm = (offset.x / w).coerceIn(0f, 1f)
                                    val yNorm = (offset.y / h).coerceIn(0f, 1f)
                                    if (tapToTurnEnabled) {
                                        if (xNorm <= 0.25f) {
                                            onTapPrevPage()
                                        } else {
                                            onTapNextPage()
                                        }
                                    } else {
                                        onPageTap(xNorm, yNorm)
                                    }
                                }
                            )
                        }
                    } else Modifier
                )
        )

        // In-Place Layout-Preserving Translated Text Overlays directly on top of each original line
        if (translatedBlocks.isNotEmpty()) {
            val overlayPaper = when (colorFilterMode) {
                PdfColorFilterMode.AMOLED_NIGHT -> Color(0xFA000000)
                PdfColorFilterMode.SEPIA -> sepiaPaperColor(nightWarmth).copy(alpha = 0.98f)
                PdfColorFilterMode.NONE -> Color(0xFAFCFCFC)
            }
            val overlayInk = when (colorFilterMode) {
                PdfColorFilterMode.AMOLED_NIGHT -> kindleAmoledTextColor(nightWarmth)
                PdfColorFilterMode.SEPIA -> sepiaInkColor()
                PdfColorFilterMode.NONE -> Color(0xFF141414)
            }
            val isFullPageFallback = translatedBlocks.size == 1 &&
                (translatedBlocks[0].bottomNorm - translatedBlocks[0].topNorm) > 0.72f

            if (isFullPageFallback) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(overlayPaper)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    Text(
                        text = translatedBlocks[0].translatedText,
                        color = overlayInk,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            } else {
                translatedBlocks.forEach { block ->
                    val padX = 0.004f
                    val padY = 0.002f
                    val leftFrac = (block.leftNorm - padX).coerceIn(0f, 0.98f)
                    val topFrac = (block.topNorm - padY).coerceIn(0f, 0.98f)
                    val widthFrac = ((block.rightNorm - block.leftNorm) + padX * 2f).coerceIn(0.03f, 1f - leftFrac)
                    val heightFrac = ((block.bottomNorm - block.topNorm) + padY * 2f).coerceIn(0.016f, 1f - topFrac)

                    val boxX = pageWidthDp * leftFrac
                    val boxY = pageHeightDp * topFrac
                    val boxWidthDp = pageWidthDp * widthFrac
                    val boxHeightDp = pageHeightDp * heightFrac
                    val fontSp = (boxHeightDp.value * 0.66f).coerceIn(6.8f, 14.5f)

                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .offset(x = boxX, y = boxY)
                            .size(width = boxWidthDp, height = boxHeightDp)
                            .background(overlayPaper, RoundedCornerShape(2.dp))
                            .padding(horizontal = 1.dp)
                    ) {
                        Text(
                            text = block.translatedText,
                            color = overlayInk,
                            fontSize = fontSp.sp,
                            lineHeight = (fontSp * 1.12f).sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else if (isTranslatingOverlay) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xCC16161C),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text("Overlaying translation…", style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
        }

        // Find-in-Document Search Match Highlights (all matches in yellow, active focused match in vivid orange)
        if (searchMatchBoxes.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                searchMatchBoxes.forEach { sb ->
                    val isActiveMatch = activeSearchMatchBox != null &&
                        kotlin.math.abs(sb.leftNorm - activeSearchMatchBox.leftNorm) < 0.002f &&
                        kotlin.math.abs(sb.topNorm - activeSearchMatchBox.topNorm) < 0.002f
                    val padX = 4f
                    val padY = 3f
                    val l = (sb.leftNorm * size.width - padX).coerceAtLeast(0f)
                    val t = (sb.topNorm * size.height - padY).coerceAtLeast(0f)
                    val rw = ((sb.rightNorm - sb.leftNorm) * size.width + padX * 2f).coerceAtLeast(14f)
                    val rh = ((sb.bottomNorm - sb.topNorm) * size.height + padY * 2f).coerceAtLeast(12f)
                    drawRoundRect(
                        color = if (isActiveMatch) Color(0x99FB923C) else Color(0x66FACC15),
                        topLeft = Offset(l, t),
                        size = Size(rw, rh),
                        cornerRadius = CornerRadius(5f, 5f)
                    )
                    if (isActiveMatch) {
                        drawRoundRect(
                            color = Color(0xFFEA580C),
                            topLeft = Offset(l, t),
                            size = Size(rw, rh),
                            cornerRadius = CornerRadius(5f, 5f),
                            style = Stroke(width = 3f)
                        )
                    }
                }
            }
        }

        // Read Aloud Highlight: crisp sharp-cornered flat yellow rectangle with no border (matches screenshot)
        if (activeReadingWordBox != null) {
            val isDarkPaper = colorFilterMode == PdfColorFilterMode.AMOLED_NIGHT
            val blendMode = if (isDarkPaper) BlendMode.SrcOver else BlendMode.Multiply
            val fillAlpha = if (isDarkPaper) 0.72f else 1f
            Canvas(modifier = Modifier.fillMaxSize()) {
                val wb = activeReadingWordBox
                val padX = 2.dp.toPx()
                val padY = 1.dp.toPx()
                val l = (wb.leftNorm * size.width - padX).coerceAtLeast(0f)
                val t = (wb.topNorm * size.height - padY).coerceAtLeast(0f)
                val rw = ((wb.rightNorm - wb.leftNorm) * size.width + padX * 2f)
                    .coerceAtLeast(10f)
                    .coerceAtMost((size.width - l).coerceAtLeast(0f))
                val rh = ((wb.bottomNorm - wb.topNorm) * size.height + padY * 2f)
                    .coerceAtLeast(8f)
                    .coerceAtMost((size.height - t).coerceAtLeast(0f))
                drawRect(
                    color = Color(0xFFFFD600).copy(alpha = fillAlpha),
                    topLeft = Offset(l, t),
                    size = Size(rw, rh),
                    blendMode = blendMode
                )
            }
        }

        val activeLineBoxes = remember(selectedWordLineBoxes, selectedWordBox) {
            if (selectedWordLineBoxes.isNotEmpty()) selectedWordLineBoxes else listOfNotNull(selectedWordBox)
        }
        val startHandleWord = remember(selectedPageWords, selectedWordStartIndex, selectedWordBox) {
            val idx = selectedWordStartIndex
            if (idx != null && idx in selectedPageWords.indices) selectedPageWords[idx] else selectedWordBox
        }
        val endHandleWord = remember(selectedPageWords, selectedWordEndIndex, selectedWordBox) {
            val idx = selectedWordEndIndex
            if (idx != null && idx in selectedPageWords.indices) selectedPageWords[idx] else selectedWordBox
        }

        if (activeLineBoxes.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (size.width <= 8f || size.height <= 8f) return@Canvas
                val maxBoundX = (size.width - 2f).coerceAtLeast(2f)
                val padX = 3.dp.toPx()
                val padY = 2.dp.toPx()
                if (showWordSelectionHandles) {
                    val accentBlue = Color(0xFF2E8BFF)
                    activeLineBoxes.forEach { lb ->
                        val l = (lb.leftNorm * size.width - padX).coerceAtLeast(0f)
                        val t = (lb.topNorm * size.height - padY).coerceAtLeast(0f)
                        val rw = ((lb.rightNorm - lb.leftNorm) * size.width + padX * 2f).coerceAtLeast(10f)
                        val rh = ((lb.bottomNorm - lb.topNorm) * size.height + padY * 2f).coerceAtLeast(10f)
                        drawRoundRect(
                            color = Color(0x553898FF),
                            topLeft = Offset(l, t),
                            size = Size(rw, rh),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                    // Left (Start) vertical caret + teardrop handle
                    startHandleWord?.let { sw ->
                        val sx = (sw.leftNorm * size.width - padX * 0.5f).coerceIn(2f, maxBoundX)
                        val sTop = (sw.topNorm * size.height - padY).coerceAtLeast(0f)
                        val sBot = (sw.bottomNorm * size.height + padY).coerceAtMost(size.height)
                        val r = 10.dp.toPx()
                        val cy = (sBot + r * 0.95f).coerceAtMost((size.height - r * 0.5f).coerceAtLeast(0f))
                        drawLine(
                            color = accentBlue,
                            start = Offset(sx, sTop),
                            end = Offset(sx, sBot),
                            strokeWidth = 2.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        val leftDrop = Path().apply {
                            moveTo(sx, sBot)
                            lineTo(sx - r * 0.95f, cy - r * 0.1f)
                            lineTo(sx + r * 0.2f, cy + r * 0.35f)
                            close()
                        }
                        drawPath(path = leftDrop, color = accentBlue)
                        drawCircle(color = accentBlue, radius = r, center = Offset(sx - r * 0.45f, cy))
                        drawCircle(
                            color = Color.White.copy(alpha = 0.9f),
                            radius = r,
                            center = Offset(sx - r * 0.45f, cy),
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                    }
                    // Right (End) vertical caret + teardrop handle
                    endHandleWord?.let { ew ->
                        val ex = (ew.rightNorm * size.width + padX * 0.5f).coerceIn(2f, maxBoundX)
                        val eTop = (ew.topNorm * size.height - padY).coerceAtLeast(0f)
                        val eBot = (ew.bottomNorm * size.height + padY).coerceAtMost(size.height)
                        val r = 10.dp.toPx()
                        val cy = (eBot + r * 0.95f).coerceAtMost((size.height - r * 0.5f).coerceAtLeast(0f))
                        drawLine(
                            color = accentBlue,
                            start = Offset(ex, eTop),
                            end = Offset(ex, eBot),
                            strokeWidth = 2.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        val rightDrop = Path().apply {
                            moveTo(ex, eBot)
                            lineTo(ex + r * 0.95f, cy - r * 0.1f)
                            lineTo(ex - r * 0.2f, cy + r * 0.35f)
                            close()
                        }
                        drawPath(path = rightDrop, color = accentBlue)
                        drawCircle(color = accentBlue, radius = r, center = Offset(ex + r * 0.45f, cy))
                        drawCircle(
                            color = Color.White.copy(alpha = 0.9f),
                            radius = r,
                            center = Offset(ex + r * 0.45f, cy),
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                    }
                } else {
                    // Tapped word highlight: crisp sharp-cornered flat yellow rectangle with no border (matches Read Aloud & screenshot)
                    val isDarkPaper = colorFilterMode == PdfColorFilterMode.AMOLED_NIGHT
                    val blendMode = if (isDarkPaper) BlendMode.SrcOver else BlendMode.Multiply
                    val fillAlpha = if (isDarkPaper) 0.72f else 1f
                    val tPadX = 2.dp.toPx()
                    val tPadY = 1.dp.toPx()
                    activeLineBoxes.forEach { wb ->
                        val l = (wb.leftNorm * size.width - tPadX).coerceAtLeast(0f)
                        val t = (wb.topNorm * size.height - tPadY).coerceAtLeast(0f)
                        val rw = ((wb.rightNorm - wb.leftNorm) * size.width + tPadX * 2f)
                            .coerceAtLeast(10f)
                            .coerceAtMost((size.width - l).coerceAtLeast(0f))
                        val rh = ((wb.bottomNorm - wb.topNorm) * size.height + tPadY * 2f)
                            .coerceAtLeast(8f)
                            .coerceAtMost((size.height - t).coerceAtLeast(0f))
                        drawRect(
                            color = Color(0xFFFFD600).copy(alpha = fillAlpha),
                            topLeft = Offset(l, t),
                            size = Size(rw, rh),
                            blendMode = blendMode
                        )
                    }
                }
            }
        }

        InteractiveAnnotationCanvasOverlay(
            annotations = annotations,
            activeTool = activeTool,
            activeColorArgb = activeColorArgb,
            activeStrokeWidth = activeStrokeWidth,
            snapToShapeEnabled = snapToShapeEnabled,
            isEditModeOpen = isEditModeOpen,
            isDarkPaperFilter = colorFilterMode == PdfColorFilterMode.AMOLED_NIGHT,
            pageWordBoxes = pageWordBoxes,
            downloadedFontIds = downloadedFontIds,
            selectedAnnotationId = selectedAnnotationId,
            onSelectAnnotationId = onSelectAnnotationId,
            onAddAnnotation = onAddAnnotation,
            onAddTextMarkup = onAddTextMarkup,
            onUpdateAnnotation = onUpdateAnnotation,
            onDeleteAnnotation = onDeleteAnnotation,
            onEraseNear = onEraseNear,
            onRequestEditText = onRequestEditText,
            onRequestTextInput = onRequestTextInput,
            onRequestSignaturePad = onRequestSignaturePad,
            onRequestStampPicker = onRequestStampPicker,
            onRequestFormFill = onRequestFormFill,
            onRequestInsertImageAt = onRequestInsertImageAt,
            onEditExistingAnnotation = onEditExistingAnnotation
        )

        // Live auto-sizing translucent comic-book speech bubble preview while typing a comment
        pendingCommentPin?.let { (pinXNorm, pinYNorm) ->
            val previewDensity = LocalDensity.current
            val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            var previewSizePx by remember { mutableStateOf(IntSize.Zero) }
            val tailOnRight = pinXNorm > 0.58f
            val tailInsetPx = with(previewDensity) { (16.dp * pendingCommentStyle.scale).toPx() }
            val edgePadPx = with(previewDensity) { 6.dp.toPx() }
            val bubbleW = previewSizePx.width.toFloat()
            val bubbleH = previewSizePx.height.toFloat()
            val anchorX = pinXNorm.coerceIn(0.03f, 0.97f) * widthPx
            val anchorY = pinYNorm.coerceIn(0.04f, 0.97f) * heightPx
            val rawX = if (tailOnRight && bubbleW > 0f) anchorX - bubbleW + tailInsetPx else anchorX - tailInsetPx
            val rawY = if (bubbleH > 0f) anchorY - bubbleH else anchorY - with(previewDensity) { 36.dp.toPx() }
            val maxX = (widthPx - bubbleW - edgePadPx).coerceAtLeast(edgePadPx)
            val maxY = (heightPx - bubbleH - edgePadPx).coerceAtLeast(edgePadPx)
            val clampedX = rawX.coerceIn(edgePadPx, maxX).roundToInt()
            val clampedY = rawY.coerceIn(edgePadPx, maxY).roundToInt()

            Box(
                modifier = Modifier
                    .offset { IntOffset(clampedX, clampedY) }
                    .onSizeChanged { previewSizePx = it }
            ) {
                ComicSpeechBubble(
                    text = pendingCommentText.ifBlank { "Add a comment…" },
                    style = pendingCommentStyle,
                    isCallout = pendingCommentIsCallout,
                    isDarkPaper = colorFilterMode == PdfColorFilterMode.AMOLED_NIGHT,
                    isSelected = true,
                    isPreview = true,
                    pageWidthDp = pageWidthDp,
                    tailOnRight = tailOnRight
                )
            }
        }

        // Interactive Drag Layer for Start & End PDF Text Selection Teardrop Handles (kept on top so annotations never block handle dragging)
        if (showWordSelectionHandles &&
            startHandleWord != null &&
            endHandleWord != null &&
            selectedPageWords.isNotEmpty() &&
            selectedWordStartIndex != null &&
            selectedWordEndIndex != null
        ) {
            val latestWords by rememberUpdatedState(selectedPageWords)
            val latestStartIdx by rememberUpdatedState(selectedWordStartIndex)
            val latestEndIdx by rememberUpdatedState(selectedWordEndIndex)
            val latestStartWord by rememberUpdatedState(startHandleWord)
            val latestEndWord by rememberUpdatedState(endHandleWord)
            val latestRangeChanged by rememberUpdatedState(onSelectionRangeChanged)
            val latestDragStateChanged by rememberUpdatedState(onSelectionDragStateChanged)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(docId, pageIndex, showWordSelectionHandles) {
                        val hitRadiusPx = 44.dp.toPx()
                        val handleDropOffsetPx = 12.dp.toPx()
                        val fingerLiftPx = 14.dp.toPx()
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            if (latestWords.isEmpty()) return@awaitEachGesture
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val sw = latestStartWord
                            val ew = latestEndWord
                            val startHandlePos = Offset(
                                sw.leftNorm * w - 5.dp.toPx(),
                                (sw.bottomNorm * h + handleDropOffsetPx).coerceAtMost(h)
                            )
                            val endHandlePos = Offset(
                                ew.rightNorm * w + 5.dp.toPx(),
                                (ew.bottomNorm * h + handleDropOffsetPx).coerceAtMost(h)
                            )
                            val distStart = (down.position - startHandlePos).getDistance()
                            val distEnd = (down.position - endHandlePos).getDistance()
                            val draggingStart = when {
                                distStart <= hitRadiusPx && distEnd <= hitRadiusPx -> distStart <= distEnd
                                distStart <= hitRadiusPx -> true
                                distEnd <= hitRadiusPx -> false
                                else -> null
                            }
                            if (draggingStart == null) {
                                return@awaitEachGesture
                            }

                            down.consume()
                            val anchorIdx = (if (draggingStart) latestEndIdx else latestStartIdx)
                                .coerceIn(0, latestWords.lastIndex)
                            latestDragStateChanged(true)
                            try {
                                do {
                                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                    val activeChange = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                    if (activeChange != null && activeChange.pressed) {
                                        activeChange.consume()
                                        if (latestWords.isNotEmpty()) {
                                            val safeAnchor = anchorIdx.coerceIn(0, latestWords.lastIndex)
                                            val xNorm = (activeChange.position.x / w).coerceIn(0f, 1f)
                                            val yNorm = ((activeChange.position.y - fingerLiftPx) / h).coerceIn(0f, 1f)
                                            val targetIdx = PdfCoreEngine.findNearestWordIndexInReadingOrder(
                                                latestWords,
                                                xNorm,
                                                yNorm
                                            )
                                            if (targetIdx != null) {
                                                latestRangeChanged(
                                                    minOf(safeAnchor, targetIdx),
                                                    maxOf(safeAnchor, targetIdx)
                                                )
                                            }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                            } finally {
                                latestDragStateChanged(false)
                            }
                        }
                    }
            )
        }
    }
}

private fun parseTocJson(json: String): List<Pair<String, Int>> {
    return try {
        val arr = JSONArray(json)
        (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            obj.optString("title") to obj.optInt("page", 0)
        }
    } catch (_: Exception) {
        emptyList()
    }
}

@Composable
private fun DraggableRightEdgePageThumb(
    currentPage: Int,
    pageCount: Int,
    isAmoledNight: Boolean,
    onScrubToPage: (Int) -> Unit,
    onTapPill: () -> Unit,
    modifier: Modifier = Modifier
) {
    val maxIdx = (pageCount - 1).coerceAtLeast(1)
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var lastScrubbedPage by remember { mutableStateOf(currentPage) }

    LaunchedEffect(currentPage, isDragging) {
        if (!isDragging) {
            dragFraction = (currentPage.toFloat() / maxIdx.toFloat()).coerceIn(0f, 1f)
            lastScrubbedPage = currentPage
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .width(56.dp)
            .padding(vertical = 22.dp)
    ) {
        val density = LocalDensity.current
        val pillHeightDp = 34.dp
        val trackHeightPx = with(density) { (maxHeight - pillHeightDp).coerceAtLeast(1.dp).toPx() }
        val activeFraction = if (isDragging) dragFraction else (currentPage.toFloat() / maxIdx.toFloat()).coerceIn(0f, 1f)
        val thumbOffsetPx = (activeFraction * trackHeightPx).roundToInt()
        val displayPage = if (isDragging) (dragFraction * maxIdx).roundToInt().coerceIn(0, maxIdx) + 1 else currentPage + 1

        // Subtle right-edge scrollbar track while dragging
        if (isDragging) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 4.dp)
                    .width(3.dp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        if (isAmoledNight) Color(0xFF444444)
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                    )
            )
        }

        // Draggable + Tappable Adobe-Style Right-Edge Page Number Pill
        Surface(
            shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp, topEnd = 6.dp, bottomEnd = 6.dp),
            color = if (isDragging) MaterialTheme.colorScheme.primary else Color(0xE81C1C1E),
            contentColor = if (isDragging) MaterialTheme.colorScheme.onPrimary else Color.White,
            shadowElevation = if (isDragging) 6.dp else 3.dp,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset { IntOffset(0, thumbOffsetPx) }
                .height(pillHeightDp)
                .clickable(onClick = onTapPill)
                .pointerInput(pageCount, trackHeightPx) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            isDragging = true
                            dragFraction = (currentPage.toFloat() / maxIdx.toFloat()).coerceIn(0f, 1f)
                            lastScrubbedPage = currentPage
                        },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val nextFrac = (dragFraction + dragAmount / trackHeightPx).coerceIn(0f, 1f)
                            dragFraction = nextFrac
                            val targetIdx = (nextFrac * maxIdx).roundToInt().coerceIn(0, maxIdx)
                            if (targetIdx != lastScrubbedPage) {
                                lastScrubbedPage = targetIdx
                                onScrubToPage(targetIdx)
                            }
                        }
                    )
                }
                .testTag("reader_page_scrollbar_pill")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 10.dp)
            ) {
                Text(
                    text = if (isDragging) "$displayPage/$pageCount" else "$displayPage",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun GoToPageNumberDialog(
    currentPage: Int,
    totalPages: Int,
    onDismiss: () -> Unit,
    onConfirmPage: (Int) -> Unit
) {
    var input by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val parsedPage = input.trim().toIntOrNull()
    val isValid = parsedPage != null && parsedPage in 1..totalPages

    LaunchedEffect(Unit) {
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {
        }
    }

    FolioAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Go to page",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "1 - $totalPages",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { raw -> input = raw.filter { it.isDigit() }.take(6) },
                    placeholder = {
                        Text(
                            text = "Enter page number",
                            fontStyle = FontStyle.Italic,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    colors = folioDialogTextFieldColors(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (isValid && parsedPage != null) onConfirmPage(parsedPage)
                        }
                    ),
                    shape = FolioDialogInputShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("go_to_page_input")
                )
            }
        },
        confirmButton = {
            FolioDialogConfirmButton(
                text = "OK",
                enabled = isValid,
                onClick = { parsedPage?.let(onConfirmPage) },
                modifier = Modifier.testTag("go_to_page_ok_button")
            )
        },
        dismissButton = {
            FolioDialogCancelButton(
                text = "Cancel",
                onClick = onDismiss,
                modifier = Modifier.testTag("go_to_page_cancel_button")
            )
        }
    )
}

