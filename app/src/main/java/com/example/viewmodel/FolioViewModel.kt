package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.OnDeviceTranslator
import com.example.audio.AudiobookController
import com.example.audio.AudiobookState
import com.example.audio.VoiceNoteRecorder
import com.example.data.AnnotationEntity
import com.example.data.AnnotationType
import com.example.data.AppDatabase
import com.example.data.BookmarkEntity
import com.example.data.DocFormat
import com.example.data.DocumentEntity
import com.example.data.FolioRepository
import com.example.data.OfflineDictionary
import com.example.data.PdfColorFilterMode
import com.example.data.PdfScrollMode
import com.example.data.SettingsRepository
import com.example.data.SupportedLanguage
import com.example.data.UserSettings
import com.example.data.VocabWordEntity
import com.example.data.VoiceNoteEntity
import android.content.Intent
import android.provider.DocumentsContract
import com.example.engine.AllDocumentParser
import com.example.engine.BlankPageTemplate
import com.example.engine.DriveAnnotationSyncPayload
import com.example.engine.DriveBreadcrumb
import com.example.engine.DriveItem
import com.example.engine.DriveSyncedAnnotation
import com.example.engine.GoogleDriveEngine
import com.example.engine.OnlineDictionaryEngine
import com.example.engine.PageOrganizerItem
import com.example.engine.PdfConverterTools
import com.example.engine.PdfCoreEngine
import com.example.engine.PdfFontManager
import com.example.engine.PdfTextStyleMeta
import com.example.engine.SampledPdfEditTarget
import com.example.engine.SecurityBackupEngine
import com.example.engine.TranslatedTextBlock
import com.example.engine.WordBoundingBox
import com.example.ui.theme.AppThemeMode
import com.example.widget.WordOfTheDayWidgetReceiver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val TAG = "FolioViewModel"

enum class MainDestination {
    LIBRARY, READER, VAULT, TOOLS, SETTINGS
}

enum class LibraryFilter(val label: String) {
    ALL("All"),
    RECENT("Recent"),
    FOLDERS("Folders"),
    FAVORITES("Starred"),
    PINNED("Pin"),
    CUSTOM_FOLDER_TAB("Folder"),
    DRIVE("Drive")
}

data class GoogleDriveUiState(
    val isConnected: Boolean = false,
    val activeAccountEmail: String = "",
    val activeAccountName: String = "",
    val items: List<DriveItem> = emptyList(),
    val breadcrumbs: List<DriveBreadcrumb> = listOf(DriveBreadcrumb("root", "My Drive")),
    val isLoading: Boolean = false,
    val isSyncingFolder: Boolean = false,
    val syncStatusText: String = "",
    val errorMessage: String? = null
)

enum class ReaderToolSection {
    NONE,
    EDIT_PDF,
    COMMENT,
    HIGHLIGHT,
    DRAW,
    FILL_SIGN
}

enum class EditorToolMode(val label: String) {
    NONE("Scroll"),
    EDIT_TEXT("Edit Text"),
    FORM_FIELD("Form Fill"),
    FORM_CROSS("Cross"),
    FORM_CHECK("Check"),
    FORM_DOT("Dot"),
    FORM_OVAL_MARK("Circle"),
    FORM_CIRCLE_MARK("Box"),
    FORM_LINE_MARK("Line"),
    FORM_DATE("Date"),
    SIGNATURE("Sign"),
    IMAGE("Add Photo"),
    HIGHLIGHT("Highlight"),
    FREEHAND("Draw"),
    STICKY_NOTE("Comment"),
    UNDERLINE("Underline"),
    STRIKETHROUGH("Strike"),
    TEXT_BOX("Text Box"),
    STAMP("Stamp"),
    SHAPE_BOX("Box"),
    SHAPE_ARROW("Arrow"),
    SHAPE_CIRCLE("Circle"),
    SHAPE_CALLOUT("Callout"),
    REDACTION("Redact"),
    ERASER("Eraser"),
    VOICE_NOTE("Voice")
}

data class WordLookupState(
    val word: String,
    val partOfSpeech: String,
    val englishMeaning: String,
    val translatedMeaning: String,
    val exampleSentence: String = "",
    val topicTag: String = "",
    val sourceDocumentTitle: String = "",
    val isSavedInVocabulary: Boolean = false,
    val isLoading: Boolean = false
)

data class ReflowParagraphBlock(
    val text: String,
    val isHeading: Boolean = false
)

data class PdfSearchMatch(
    val pageIndex: Int,
    val box: WordBoundingBox?,
    val matchedText: String = ""
)

data class ZoomedPageTile(
    val docId: Long,
    val pageIndex: Int,
    val normLeft: Float,
    val normTop: Float,
    val normRight: Float,
    val normBottom: Float,
    val bitmap: Bitmap,
    val screenLeftPx: Float,
    val screenTopPx: Float,
    val screenWidthPx: Float,
    val screenHeightPx: Float,
    val zoomScale: Float,
    val panX: Float,
    val panY: Float,
    val scrollIndex: Int,
    val scrollOffset: Int
)

data class ReaderUiState(
    val openTabIds: List<Long> = emptyList(),
    val activeDocId: Long? = null,
    val secondarySplitDocId: Long? = null,
    val isSplitScreen: Boolean = false,
    val isSplitHorizontal: Boolean = false,
    val isFullScreenReader: Boolean = false,
    val isDoublePageBookView: Boolean = false,
    val isReflowMode: Boolean = false,
    val isAutoScrolling: Boolean = false,
    val isTapVocabEnabled: Boolean = true,
    val activeToolSection: ReaderToolSection = ReaderToolSection.NONE,
    val activeTool: EditorToolMode = EditorToolMode.NONE,
    val activeColorArgb: Long = 0xFFFFD600L,
    val activeStrokeWidth: Float = 5.5f,
    val snapToShapeEnabled: Boolean = false,
    val currentPageBitmap: Bitmap? = null,
    val rightSpreadBitmap: Bitmap? = null,
    val pageBitmaps: Map<Int, Bitmap> = emptyMap(),
    val zoomedPageIndex: Int? = null,
    val zoomedPageWidthPx: Int = 0,
    val zoomedPageBitmap: Bitmap? = null,
    val zoomedPageTile: ZoomedPageTile? = null,
    val splitSecondaryBitmap: Bitmap? = null,
    val splitSecondaryBitmaps: Map<Int, Bitmap> = emptyMap(),
    val splitSecondaryPage: Int = 0,
    val currentPageText: String = "",
    val parsedTextPages: List<String> = emptyList(),
    val reflowPages: Map<Int, List<ReflowParagraphBlock>> = emptyMap(),
    val reflowExtractingPages: Set<Int> = emptySet(),
    val pageWordBoxes: List<WordBoundingBox> = emptyList(),
    val pageWordBoxesByPage: Map<Int, List<WordBoundingBox>> = emptyMap(),
    val selectedWordBox: WordBoundingBox? = null,
    val selectedWordPageIndex: Int? = null,
    val selectedPageWords: List<WordBoundingBox> = emptyList(),
    val selectedWordStartIndex: Int? = null,
    val selectedWordEndIndex: Int? = null,
    val showWordActionMenu: Boolean = false,
    val searchQuery: String = "",
    val searchMatches: List<PdfSearchMatch> = emptyList(),
    val currentSearchMatchIndex: Int = 0,
    val isSearchingDocument: Boolean = false,
    val isWholeViewTranslated: Boolean = false,
    val isTranslatingWholeView: Boolean = false,
    val wholeViewTranslationLanguage: SupportedLanguage? = null,
    val translatedPages: Map<Int, String> = emptyMap(),
    val translatedOverlayBlocks: Map<Int, List<TranslatedTextBlock>> = emptyMap(),
    val translationProgressLabel: String = "",
    val isRecordingVoiceNote: Boolean = false,
    val playingVoiceNoteId: Long? = null,
    val showSaveEditPrompt: Boolean = false,
    val isSavingPdfChanges: Boolean = false,
    val driveSyncBadgeText: String = ""
) {
    val selectedWordBoxes: List<WordBoundingBox>
        get() {
            val s = selectedWordStartIndex
            val e = selectedWordEndIndex
            if (s != null && e != null && selectedPageWords.isNotEmpty()) {
                val lo = minOf(s, e).coerceIn(0, selectedPageWords.lastIndex)
                val hi = maxOf(s, e).coerceIn(0, selectedPageWords.lastIndex)
                return selectedPageWords.subList(lo, hi + 1)
            }
            return listOfNotNull(selectedWordBox)
        }

    val selectedWordLineBoxes: List<WordBoundingBox>
        get() = PdfCoreEngine.mergeWordsIntoLineBoxes(selectedWordBoxes)

    val selectedWordText: String
        get() {
            val lines = selectedWordLineBoxes
            if (lines.isNotEmpty()) {
                val joined = lines.map { it.word.trim() }.filter { it.isNotEmpty() }.joinToString(" ")
                if (joined.isNotBlank()) return joined
            }
            return selectedWordBox?.word.orEmpty()
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
class FolioViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val db = AppDatabase.getInstance(appContext)
    private val repository = FolioRepository(db)
    val settingsRepo = SettingsRepository(appContext)
    val audiobookController = AudiobookController(appContext)
    private val voiceNoteRecorder = VoiceNoteRecorder(appContext)
    private val wordBoxCache = mutableMapOf<Pair<Long, Int>, List<WordBoundingBox>>()
    private val markupWordBoxCache = mutableMapOf<Pair<Long, Int>, List<WordBoundingBox>>()
    private val detectingMarkupWordsKeys = mutableSetOf<Pair<Long, Int>>()
    private val renderingPageKeys = mutableSetOf<Pair<Long, Int>>()
    private val renderingSplitKeys = mutableSetOf<Pair<Long, Int>>()
    private val translatingPageKeys = mutableSetOf<Triple<Long, String, Int>>()
    private val docTranslationCache = mutableMapOf<Pair<Long, String>, MutableMap<Int, String>>()
    private val docOverlayTranslationCache = mutableMapOf<Pair<Long, String>, MutableMap<Int, List<TranslatedTextBlock>>>()
    private val extractingReflowKeys = mutableSetOf<Pair<Long, Int>>()
    private val reflowPageCache = mutableMapOf<Long, MutableMap<Int, List<ReflowParagraphBlock>>>()
    private var wholeViewTranslationJob: Job? = null
    private var zoomRenderJob: Job? = null
    private var autoSavePdfJob: Job? = null
    private var fastSidecarPushJob: Job? = null
    private var driveLivePollJob: Job? = null
    private var editingSessionSnapshot: List<AnnotationEntity>? = null
    private var editingSessionDocId: Long? = null

    val downloadedFontIds: StateFlow<Set<String>> = PdfFontManager.downloadedFontIds
    val downloadingFontId: StateFlow<String?> = PdfFontManager.downloadingFontId

    private val _currentDestination = MutableStateFlow(MainDestination.LIBRARY)
    val currentDestination: StateFlow<MainDestination> = _currentDestination.asStateFlow()

    private val _returnToReaderFromVocab = MutableStateFlow(false)
    val returnToReaderFromVocab: StateFlow<Boolean> = _returnToReaderFromVocab.asStateFlow()

    private val _savedScrollOffsets = MutableStateFlow<Map<Long, Pair<Int, Int>>>(emptyMap())
    val savedScrollOffsets: StateFlow<Map<Long, Pair<Int, Int>>> = _savedScrollOffsets.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _libraryFilter = MutableStateFlow(LibraryFilter.ALL)
    val libraryFilter: StateFlow<LibraryFilter> = _libraryFilter.asStateFlow()

    private val _selectedFolder = MutableStateFlow<String?>(null)
    val selectedFolder: StateFlow<String?> = _selectedFolder.asStateFlow()

    private val _activeFolderTab = MutableStateFlow<String?>(null)
    val activeFolderTab: StateFlow<String?> = _activeFolderTab.asStateFlow()

    private val _multiSelectIds = MutableStateFlow<Set<Long>>(emptySet())
    val multiSelectIds: StateFlow<Set<Long>> = _multiSelectIds.asStateFlow()

    val settings: StateFlow<UserSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val allDocuments: StateFlow<List<DocumentEntity>> = repository.allDocuments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredDocuments: StateFlow<List<DocumentEntity>> = _searchQuery
        .flatMapLatest { q -> repository.searchDocuments(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allVocabWords: StateFlow<List<VocabWordEntity>> = repository.allVocabWords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _readerState = MutableStateFlow(ReaderUiState())
    val readerState: StateFlow<ReaderUiState> = _readerState.asStateFlow()

    private val _activeDocIdFlow = MutableStateFlow<Long?>(null)

    val activeAnnotations: StateFlow<List<AnnotationEntity>> = _activeDocIdFlow
        .flatMapLatest { id -> if (id != null) repository.observeAnnotations(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeBookmarks: StateFlow<List<BookmarkEntity>> = _activeDocIdFlow
        .flatMapLatest { id -> if (id != null) repository.observeBookmarks(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeVoiceNotes: StateFlow<List<VoiceNoteEntity>> = _activeDocIdFlow
        .flatMapLatest { id -> if (id != null) repository.observeVoiceNotes(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _wordLookup = MutableStateFlow<WordLookupState?>(null)
    val wordLookup: StateFlow<WordLookupState?> = _wordLookup.asStateFlow()

    private val _vocabOnlineLookup = MutableStateFlow<WordLookupState?>(null)
    val vocabOnlineLookup: StateFlow<WordLookupState?> = _vocabOnlineLookup.asStateFlow()

    private val _driveState = MutableStateFlow(GoogleDriveUiState())
    val driveState: StateFlow<GoogleDriveUiState> = _driveState.asStateFlow()

    private var driveAccessToken: String? = null
    private var pendingDriveSyncTarget: Pair<String, String>? = null
    private var pendingSaveToDriveDocId: Long? = null
    private val pendingDriveUploadDocIds = mutableSetOf<Long>()
    private val pendingFastSyncDocIds = mutableSetOf<Long>()
    private val lastSeenSidecarModTime = mutableMapOf<String, String>()
    private val lastAppliedSyncRevision = mutableMapOf<String, Long>()
    private val bakedPdfMetaByDriveId = mutableMapOf<String, Pair<String, Set<String>>>()
    private val syncDeviceId: String by lazy {
        val prefs = appContext.getSharedPreferences("foliopdf_sync_prefs", android.content.Context.MODE_PRIVATE)
        prefs.getString("device_id", null) ?: java.util.UUID.randomUUID().toString().also {
            prefs.edit().putString("device_id", it).apply()
        }
    }

    private val _isToolBusy = MutableStateFlow(false)
    val isToolBusy: StateFlow<Boolean> = _isToolBusy.asStateFlow()

    private val _docThumbnails = MutableStateFlow<Map<Long, Bitmap>>(emptyMap())
    val docThumbnails: StateFlow<Map<Long, Bitmap>> = _docThumbnails.asStateFlow()
    private val renderingThumbIds = mutableSetOf<Long>()

    fun requestDocumentThumbnail(doc: DocumentEntity) {
        if (doc.format != DocFormat.PDF.name || doc.isPasswordLocked) return
        if (_docThumbnails.value.containsKey(doc.id)) return
        if (!renderingThumbIds.add(doc.id)) return
        viewModelScope.launch {
            try {
                val bmp = PdfCoreEngine.renderPdfPage(File(doc.filePath), 0, targetWidthPx = 180)
                if (bmp != null) {
                    _docThumbnails.update { it + (doc.id to bmp) }
                }
            } finally {
                renderingThumbIds.remove(doc.id)
            }
        }
    }

    val audiobookState: StateFlow<AudiobookState> = audiobookController.state

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    init {
        PdfFontManager.ensureInitialized(appContext)
        viewModelScope.launch {
            val existing = repository.getAllDocumentsSnapshot()
            if (existing.isEmpty()) {
                val starters = PdfCoreEngine.ensureStarterDocuments(appContext)
                starters.forEach { repository.insertDocument(it) }
                // Seed 3 curated vocabulary words so Vocabulary & Widget immediately feel alive
                val seedWords = listOf("good", "perspicacious", "resilient")
                seedWords.forEach { key ->
                    OfflineDictionary.lookup(key)?.let { entry ->
                        repository.saveVocabWordUnique(
                            VocabWordEntity(
                                word = entry.word,
                                normalizedWord = entry.word.lowercase(),
                                partOfSpeech = entry.partOfSpeech,
                                englishMeaning = entry.englishMeaning,
                                translatedMeaning = entry.meaningFor(SupportedLanguage.HINDI),
                                languageCode = SupportedLanguage.HINDI.code,
                                exampleSentence = "",
                                topicTag = "",
                                sourceDocumentTitle = ""
                            )
                        )
                    }
                }
                WordOfTheDayWidgetReceiver.triggerUpdate(appContext)
            }
        }
    }

    fun emitMessage(msg: String) {
        _snackbarEvents.tryEmit(msg)
    }

    fun navigateTo(dest: MainDestination) {
        if (dest != MainDestination.VAULT) {
            _returnToReaderFromVocab.value = false
        }
        if (dest != MainDestination.READER) {
            stopDriveLiveSyncPolling()
        }
        _currentDestination.value = dest
    }

    fun openVocabularyFromReader() {
        _returnToReaderFromVocab.value = (_currentDestination.value == MainDestination.READER && _readerState.value.activeDocId != null)
        stopDriveLiveSyncPolling()
        _currentDestination.value = MainDestination.VAULT
    }

    fun navigateBackFromDestination() {
        when (_currentDestination.value) {
            MainDestination.LIBRARY -> {
                if (_libraryFilter.value == LibraryFilter.DRIVE && _driveState.value.breadcrumbs.size > 1) {
                    navigateDriveUp()
                } else if (_selectedFolder.value != null) {
                    _selectedFolder.value = null
                }
            }
            MainDestination.VAULT -> {
                if (_returnToReaderFromVocab.value && _readerState.value.activeDocId != null) {
                    _returnToReaderFromVocab.value = false
                    _currentDestination.value = MainDestination.READER
                    _readerState.value.activeDocId?.let { startDriveLiveSyncPollingIfNeeded(it) }
                } else {
                    _currentDestination.value = MainDestination.LIBRARY
                }
            }
            MainDestination.READER -> {
                stopDriveLiveSyncPolling()
                _currentDestination.value = MainDestination.LIBRARY
            }
            else -> {
                _currentDestination.value = MainDestination.LIBRARY
            }
        }
    }

    fun saveReaderScrollPosition(docId: Long, pageIndex: Int, scrollOffsetPx: Int) {
        val clampedPage = pageIndex.coerceAtLeast(0)
        _savedScrollOffsets.update { it + (docId to (clampedPage to scrollOffsetPx.coerceAtLeast(0))) }
        viewModelScope.launch {
            repository.updateProgress(docId, clampedPage)
        }
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun setLibraryFilter(filter: LibraryFilter) {
        _libraryFilter.value = filter
        if (filter != LibraryFilter.FOLDERS) _selectedFolder.value = null
        if (filter != LibraryFilter.CUSTOM_FOLDER_TAB) _activeFolderTab.value = null
    }

    fun selectFolder(folder: String?) {
        _selectedFolder.value = folder
    }

    fun selectFolderTab(folderName: String) {
        _activeFolderTab.value = folderName
        _selectedFolder.value = null
        _libraryFilter.value = LibraryFilter.CUSTOM_FOLDER_TAB
    }

    fun toggleMultiSelect(docId: Long) {
        _multiSelectIds.update { set ->
            if (docId in set) set - docId else set + docId
        }
    }

    fun clearMultiSelect() {
        _multiSelectIds.value = emptySet()
    }

    fun openMultiSelectedInTabs() {
        val ids = _multiSelectIds.value.toList()
        if (ids.isEmpty()) return
        _multiSelectIds.value = emptySet()
        ids.forEach { id ->
            _readerState.update { rs ->
                val tabs = if (id in rs.openTabIds) rs.openTabIds else rs.openTabIds + id
                rs.copy(openTabIds = tabs)
            }
        }
        openDocumentInReader(ids.first())
    }

    fun openMultiSelectedInSplitWindow() {
        val ids = _multiSelectIds.value.toList()
        if (ids.size < 2) {
            emitMessage("Select 2 documents to open side-by-side in a single window.")
            return
        }
        _multiSelectIds.value = emptySet()
        openTwoDocumentsInSplitWindow(ids[0], ids[1])
    }

    fun openTwoDocumentsInSplitWindow(firstDocId: Long, secondDocId: Long) {
        viewModelScope.launch {
            val first = repository.getDocumentById(firstDocId) ?: return@launch
            val second = repository.getDocumentById(secondDocId) ?: return@launch
            if (first.isPasswordLocked || second.isPasswordLocked) {
                emitMessage("Unlock password-protected PDFs before opening in split window.")
                return@launch
            }
            _activeDocIdFlow.value = first.id
            _readerState.update { rs ->
                var tabs = rs.openTabIds
                if (first.id !in tabs) tabs = tabs + first.id
                if (second.id !in tabs) tabs = tabs + second.id
                rs.copy(
                    openTabIds = tabs,
                    activeDocId = first.id,
                    activeTool = EditorToolMode.NONE,
                    pageBitmaps = emptyMap(),
                    selectedWordBox = null,
                    selectedWordPageIndex = null,
                    selectedPageWords = emptyList(),
                    selectedWordStartIndex = null,
                    selectedWordEndIndex = null,
                    showWordActionMenu = false
                )
            }
            _currentDestination.value = MainDestination.READER
            loadPageForActiveDocument(first, first.currentPage, clearCache = true)
            openSplitWithDocument(second.id)
        }
    }

    fun openDocumentInReader(docId: Long) {
        viewModelScope.launch {
            val doc = repository.getDocumentById(docId) ?: return@launch
            if (doc.isPasswordLocked) {
                emitMessage("Document is AES-256 locked. Unlock it first from Tools or menu.")
                return@launch
            }
            // Mark lastOpenedAt ONLY when a user actually opens a PDF so folder imports never flood Recent
            repository.updateProgress(docId, doc.currentPage)
            val changedDoc = _readerState.value.activeDocId != docId
            _activeDocIdFlow.value = docId
            val activeLang = _readerState.value.wholeViewTranslationLanguage ?: settings.value.language
            val cachedTrans = docTranslationCache[docId to activeLang.code]?.toMap().orEmpty()
            val cachedOverlays = docOverlayTranslationCache[docId to activeLang.code]?.toMap().orEmpty()
            val cachedReflow = reflowPageCache[docId]?.toMap().orEmpty()
            _readerState.update { rs ->
                val tabs = if (docId in rs.openTabIds) rs.openTabIds else rs.openTabIds + docId
                rs.copy(
                    openTabIds = tabs,
                    activeDocId = docId,
                    activeTool = EditorToolMode.NONE,
                    pageBitmaps = if (changedDoc) emptyMap() else rs.pageBitmaps,
                    pageWordBoxesByPage = if (changedDoc) emptyMap() else rs.pageWordBoxesByPage,
                    reflowPages = if (changedDoc) cachedReflow else rs.reflowPages,
                    reflowExtractingPages = if (changedDoc) emptySet() else rs.reflowExtractingPages,
                    translatedPages = if (changedDoc) cachedTrans else rs.translatedPages,
                    translatedOverlayBlocks = if (changedDoc) cachedOverlays else rs.translatedOverlayBlocks,
                    isWholeViewTranslated = if (changedDoc) false else rs.isWholeViewTranslated,
                    selectedWordBox = null,
                    selectedWordPageIndex = null,
                    selectedPageWords = emptyList(),
                    selectedWordStartIndex = null,
                    selectedWordEndIndex = null,
                    showWordActionMenu = false,
                    searchQuery = if (changedDoc) "" else rs.searchQuery,
                    searchMatches = if (changedDoc) emptyList() else rs.searchMatches,
                    currentSearchMatchIndex = if (changedDoc) 0 else rs.currentSearchMatchIndex,
                    isSearchingDocument = if (changedDoc) false else rs.isSearchingDocument
                )
            }
            if (changedDoc) {
                documentSearchJob?.cancel()
            }
            _currentDestination.value = MainDestination.READER
            _readerState.update {
                it.copy(driveSyncBadgeText = if (doc.driveFileId.isNotBlank()) "Drive Live Sync" else "")
            }
            loadPageForActiveDocument(doc, doc.currentPage, clearCache = changedDoc)
            if (doc.driveFileId.isNotBlank()) {
                startDriveLiveSyncPollingIfNeeded(doc.id)
                if (!driveAccessToken.isNullOrBlank()) {
                    launch {
                        pullLatestSidecarNow(doc.id, forceCheck = true)
                        pullLatestFromDriveIfNewer(doc.id)
                    }
                }
            } else {
                stopDriveLiveSyncPolling()
            }
        }
    }

    fun closeReaderTab(docId: Long) {
        val rs = _readerState.value
        val remaining = rs.openTabIds.filterNot { it == docId }
        val nextActive = if (rs.activeDocId == docId) remaining.lastOrNull() else rs.activeDocId
        _activeDocIdFlow.value = nextActive
        _readerState.update {
            it.copy(
                openTabIds = remaining,
                activeDocId = nextActive,
                pageBitmaps = if (rs.activeDocId == docId) emptyMap() else it.pageBitmaps,
                secondarySplitDocId = if (it.secondarySplitDocId == docId) null else it.secondarySplitDocId,
                isSplitScreen = if (it.secondarySplitDocId == docId) false else it.isSplitScreen,
                splitSecondaryBitmap = if (it.secondarySplitDocId == docId) null else it.splitSecondaryBitmap,
                splitSecondaryBitmaps = if (it.secondarySplitDocId == docId) emptyMap() else it.splitSecondaryBitmaps
            )
        }
        if (nextActive != null && rs.activeDocId == docId) {
            viewModelScope.launch {
                repository.getDocumentById(nextActive)?.let { loadPageForActiveDocument(it, it.currentPage, clearCache = true) }
            }
        }
    }

    fun toggleSplitScreen(secondDocId: Long? = null) {
        viewModelScope.launch {
            val rs = _readerState.value
            if (rs.isSplitScreen && secondDocId == null) {
                _readerState.update {
                    it.copy(
                        isSplitScreen = false,
                        secondarySplitDocId = null,
                        splitSecondaryBitmap = null,
                        splitSecondaryBitmaps = emptyMap()
                    )
                }
                return@launch
            }
            val candidateId = secondDocId
                ?: rs.openTabIds.firstOrNull { it != rs.activeDocId }
                ?: allDocuments.value.firstOrNull { it.id != rs.activeDocId && !it.isPasswordLocked }?.id
                ?: rs.activeDocId
            if (candidateId == null) {
                emitMessage("Import a PDF first to open dual-PDF view.")
                return@launch
            }
            openSplitWithDocument(candidateId)
        }
    }

    fun openSplitWithDocument(secondDocId: Long) {
        viewModelScope.launch {
            val secondDoc = repository.getDocumentById(secondDocId) ?: return@launch
            if (secondDoc.isPasswordLocked) {
                emitMessage("Unlock \"${secondDoc.title}\" before opening in split window.")
                return@launch
            }
            repository.updateProgress(secondDocId, secondDoc.currentPage)
            val startPage = secondDoc.currentPage.coerceIn(0, (secondDoc.pageCount - 1).coerceAtLeast(0))
            val bmp = if (secondDoc.format == DocFormat.PDF.name) {
                renderPageWithSettings(PdfCoreEngine.getCleanSourcePdfFile(appContext, secondDoc), startPage, targetWidthPx = 760)
            } else null
            val initialMap = if (bmp != null) mapOf(startPage to bmp) else emptyMap()
            _readerState.update { rs ->
                val tabs = if (secondDocId in rs.openTabIds) rs.openTabIds else rs.openTabIds + secondDocId
                rs.copy(
                    openTabIds = tabs,
                    isSplitScreen = true,
                    secondarySplitDocId = secondDocId,
                    splitSecondaryPage = startPage,
                    splitSecondaryBitmap = bmp,
                    splitSecondaryBitmaps = initialMap
                )
            }
            if (secondDoc.format == DocFormat.PDF.name) {
                if (startPage + 1 < secondDoc.pageCount) requestSplitPageBitmap(startPage + 1)
                if (startPage - 1 >= 0) requestSplitPageBitmap(startPage - 1)
            }
        }
    }

    fun toggleSplitOrientation() {
        _readerState.update { it.copy(isSplitHorizontal = !it.isSplitHorizontal) }
    }

    fun navigateSplitSecondaryPage(delta: Int) {
        viewModelScope.launch {
            val secondId = _readerState.value.secondarySplitDocId ?: return@launch
            val doc = repository.getDocumentById(secondId) ?: return@launch
            val nextPage = (_readerState.value.splitSecondaryPage + delta).coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
            setSplitSecondaryPage(nextPage)
        }
    }

    fun setSplitSecondaryPage(pageIndex: Int) {
        viewModelScope.launch {
            val secondId = _readerState.value.secondarySplitDocId ?: return@launch
            val doc = repository.getDocumentById(secondId) ?: return@launch
            val clamped = pageIndex.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
            val existing = _readerState.value.splitSecondaryBitmaps[clamped]
            val bmp = existing ?: if (doc.format == DocFormat.PDF.name) {
                renderPageWithSettings(PdfCoreEngine.getCleanSourcePdfFile(appContext, doc), clamped, targetWidthPx = 760)
            } else null
            _readerState.update { rs ->
                val updated = if (bmp != null) trimBitmapCache(rs.splitSecondaryBitmaps + (clamped to bmp), clamped, 8) else rs.splitSecondaryBitmaps
                rs.copy(
                    splitSecondaryPage = clamped,
                    splitSecondaryBitmap = bmp ?: rs.splitSecondaryBitmap,
                    splitSecondaryBitmaps = updated
                )
            }
            if (doc.format == DocFormat.PDF.name) {
                if (clamped + 1 < doc.pageCount) requestSplitPageBitmap(clamped + 1)
                if (clamped - 1 >= 0) requestSplitPageBitmap(clamped - 1)
            }
        }
    }

    fun requestSplitPageBitmap(pageIndex: Int) {
        val secondId = _readerState.value.secondarySplitDocId ?: return
        if (_readerState.value.splitSecondaryBitmaps.containsKey(pageIndex)) return
        val key = secondId to pageIndex
        if (!renderingSplitKeys.add(key)) return
        viewModelScope.launch {
            try {
                val doc = repository.getDocumentById(secondId) ?: return@launch
                if (doc.format != DocFormat.PDF.name || pageIndex !in 0 until doc.pageCount) return@launch
                val bmp = renderPageWithSettings(PdfCoreEngine.getCleanSourcePdfFile(appContext, doc), pageIndex, targetWidthPx = 760) ?: return@launch
                if (_readerState.value.secondarySplitDocId == secondId) {
                    _readerState.update { rs ->
                        rs.copy(
                            splitSecondaryBitmaps = trimBitmapCache(
                                rs.splitSecondaryBitmaps + (pageIndex to bmp),
                                rs.splitSecondaryPage,
                                8
                            )
                        )
                    }
                }
            } finally {
                renderingSplitKeys.remove(key)
            }
        }
    }

    fun goToPage(pageIndex: Int) {
        viewModelScope.launch {
            val docId = _readerState.value.activeDocId ?: return@launch
            val doc = repository.getDocumentById(docId) ?: return@launch
            val clamped = pageIndex.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
            repository.updateProgress(docId, clamped)
            loadPageForActiveDocument(doc.copy(currentPage = clamped), clamped, clearCache = false)
            if (_readerState.value.isWholeViewTranslated) {
                ensurePageTranslated(clamped)
                if (clamped + 1 < doc.pageCount) ensurePageTranslated(clamped + 1)
            }
            if (_readerState.value.isReflowMode) {
                ensurePageReflowText(clamped)
                if (clamped + 1 < doc.pageCount) ensurePageReflowText(clamped + 1)
            }
        }
    }

    fun onVisiblePageChanged(pageIndex: Int, scrollOffsetPx: Int = 0) {
        val docId = _readerState.value.activeDocId ?: return
        val doc = allDocuments.value.firstOrNull { it.id == docId } ?: return
        val clamped = pageIndex.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
        _savedScrollOffsets.update { it + (docId to (clamped to scrollOffsetPx.coerceAtLeast(0))) }
        val alreadySame = doc.currentPage == clamped && _readerState.value.pageBitmaps.containsKey(clamped)
        // Always ensure visible page AND next page are translated when translation mode is ON
        if (_readerState.value.isWholeViewTranslated) {
            ensurePageTranslated(clamped)
            if (clamped + 1 < doc.pageCount) ensurePageTranslated(clamped + 1)
        }
        if (_readerState.value.isReflowMode) {
            ensurePageReflowText(clamped)
            if (clamped + 1 < doc.pageCount) ensurePageReflowText(clamped + 1)
        }
        viewModelScope.launch {
            if (doc.currentPage != clamped) {
                repository.updateProgress(docId, clamped)
            }
            if (alreadySame) return@launch
            val pageText = extractTextForSpecificPage(doc.extractedTextCache, clamped)
            val cachedBmp = _readerState.value.pageBitmaps[clamped]
            val cachedBoxes = wordBoxCache[docId to clamped]
            _readerState.update { rs ->
                rs.copy(
                    currentPageBitmap = cachedBmp ?: rs.currentPageBitmap,
                    currentPageText = pageText,
                    pageWordBoxes = cachedBoxes.orEmpty()
                )
            }
            requestPageBitmap(clamped)
            if (clamped + 1 < doc.pageCount) requestPageBitmap(clamped + 1)
            if (clamped + 2 < doc.pageCount) requestPageBitmap(clamped + 2)
            if (clamped - 1 >= 0) requestPageBitmap(clamped - 1)
        }
    }

    fun ensurePageTranslated(pageIndex: Int) {
        val rs = _readerState.value
        if (!rs.isWholeViewTranslated) return
        val docId = rs.activeDocId ?: return
        val doc = allDocuments.value.firstOrNull { it.id == docId } ?: return
        if (pageIndex !in 0 until doc.pageCount.coerceAtLeast(1)) return
        val lang = rs.wholeViewTranslationLanguage ?: settings.value.language

        // Fast-path: hydrate immediately from in-memory cache if present
        val cachedOverlay = docOverlayTranslationCache[docId to lang.code]?.get(pageIndex)
        val cachedText = docTranslationCache[docId to lang.code]?.get(pageIndex)
        if (doc.format == DocFormat.PDF.name && cachedOverlay != null) {
            if (!rs.translatedOverlayBlocks.containsKey(pageIndex)) {
                _readerState.update { state ->
                    state.copy(translatedOverlayBlocks = state.translatedOverlayBlocks + (pageIndex to cachedOverlay))
                }
            }
            return
        }
        if (doc.format != DocFormat.PDF.name && !cachedText.isNullOrBlank()) {
            if (!rs.translatedPages.containsKey(pageIndex)) {
                _readerState.update { state ->
                    state.copy(translatedPages = state.translatedPages + (pageIndex to cachedText))
                }
            }
            return
        }

        // Deduplicate in-flight requests per (docId, lang, pageIndex)
        val key = Triple(docId, lang.code, pageIndex)
        if (!translatingPageKeys.add(key)) return

        viewModelScope.launch {
            try {
                translateSinglePageInWholeView(doc.copy(currentPage = pageIndex), pageIndex, lang)
            } finally {
                translatingPageKeys.remove(key)
                val stillTranslating = translatingPageKeys.any { it.first == docId && it.second == lang.code }
                if (!stillTranslating) {
                    _readerState.update { it.copy(isTranslatingWholeView = false, translationProgressLabel = "") }
                }
            }
        }
    }

    fun requestPageBitmap(pageIndex: Int) {
        val docId = _readerState.value.activeDocId ?: return
        if (_readerState.value.pageBitmaps.containsKey(pageIndex)) return
        val key = docId to pageIndex
        if (!renderingPageKeys.add(key)) return
        viewModelScope.launch {
            try {
                val doc = repository.getDocumentById(docId) ?: return@launch
                if (doc.format != DocFormat.PDF.name || pageIndex !in 0 until doc.pageCount) return@launch
                val bmp = renderPageWithSettings(PdfCoreEngine.getCleanSourcePdfFile(appContext, doc), pageIndex, targetWidthPx = 1040) ?: return@launch
                if (_readerState.value.activeDocId == docId) {
                    _readerState.update { rs ->
                        val center = doc.currentPage
                        val updatedMap = trimBitmapCache(rs.pageBitmaps + (pageIndex to bmp), center, 16)
                        rs.copy(
                            pageBitmaps = updatedMap,
                            currentPageBitmap = if (pageIndex == doc.currentPage) bmp else rs.currentPageBitmap
                        )
                    }
                }
            } finally {
                renderingPageKeys.remove(key)
            }
        }
    }

    fun requestZoomedPageBitmap(pageIndex: Int, targetWidthPx: Int) {
        val rs = _readerState.value
        val docId = rs.activeDocId ?: return
        val tieredWidth = when {
            targetWidthPx >= 2350 -> 2600
            targetWidthPx >= 1850 -> 2100
            else -> 1600
        }
        if (rs.zoomedPageIndex == pageIndex &&
            rs.zoomedPageWidthPx >= tieredWidth &&
            rs.zoomedPageBitmap != null &&
            !rs.zoomedPageBitmap.isRecycled
        ) {
            return
        }
        zoomRenderJob?.cancel()
        zoomRenderJob = viewModelScope.launch {
            val doc = repository.getDocumentById(docId) ?: return@launch
            if (doc.format != DocFormat.PDF.name || pageIndex !in 0 until doc.pageCount) return@launch
            val bmp = renderPageWithSettings(
                PdfCoreEngine.getCleanSourcePdfFile(appContext, doc),
                pageIndex,
                targetWidthPx = tieredWidth
            ) ?: return@launch
            if (_readerState.value.activeDocId == docId) {
                _readerState.update { cur ->
                    cur.copy(
                        zoomedPageIndex = pageIndex,
                        zoomedPageWidthPx = tieredWidth,
                        zoomedPageBitmap = bmp
                    )
                }
            }
        }
    }

    fun requestZoomedPageTile(
        pageIndex: Int,
        normLeft: Float,
        normTop: Float,
        normRight: Float,
        normBottom: Float,
        screenLeftPx: Float,
        screenTopPx: Float,
        screenWidthPx: Float,
        screenHeightPx: Float,
        zoomScale: Float,
        panX: Float,
        panY: Float,
        scrollIndex: Int,
        scrollOffset: Int
    ) {
        val rs = _readerState.value
        val docId = rs.activeDocId ?: return
        val existing = rs.zoomedPageTile
        if (existing != null &&
            !existing.bitmap.isRecycled &&
            existing.docId == docId &&
            existing.pageIndex == pageIndex &&
            kotlin.math.abs(existing.zoomScale - zoomScale) < 0.005f &&
            kotlin.math.abs(existing.panX - panX) < 1.0f &&
            kotlin.math.abs(existing.panY - panY) < 1.0f &&
            existing.scrollIndex == scrollIndex &&
            existing.scrollOffset == scrollOffset &&
            kotlin.math.abs(existing.screenWidthPx - screenWidthPx) < 1.5f &&
            kotlin.math.abs(existing.screenHeightPx - screenHeightPx) < 1.5f
        ) {
            return
        }
        zoomRenderJob?.cancel()
        zoomRenderJob = viewModelScope.launch {
            val doc = repository.getDocumentById(docId) ?: return@launch
            if (doc.format != DocFormat.PDF.name || pageIndex !in 0 until doc.pageCount) return@launch
            val currentSettings = settings.value
            val outW = kotlin.math.round(screenWidthPx).toInt().coerceIn(64, 2400)
            val outH = kotlin.math.round(screenHeightPx).toInt().coerceIn(64, 2800)
            val bmp = PdfCoreEngine.renderPdfPageRegion(
                file = PdfCoreEngine.getCleanSourcePdfFile(appContext, doc),
                pageIndex = pageIndex,
                normLeft = normLeft,
                normTop = normTop,
                normRight = normRight,
                normBottom = normBottom,
                outWidthPx = outW,
                outHeightPx = outH,
                contrastBooster = currentSettings.contrastBooster,
                sepiaTint = false
            ) ?: return@launch
            if (_readerState.value.activeDocId == docId) {
                _readerState.update { cur ->
                    cur.copy(
                        zoomedPageTile = ZoomedPageTile(
                            docId = docId,
                            pageIndex = pageIndex,
                            normLeft = normLeft,
                            normTop = normTop,
                            normRight = normRight,
                            normBottom = normBottom,
                            bitmap = bmp,
                            screenLeftPx = screenLeftPx,
                            screenTopPx = screenTopPx,
                            screenWidthPx = screenWidthPx,
                            screenHeightPx = screenHeightPx,
                            zoomScale = zoomScale,
                            panX = panX,
                            panY = panY,
                            scrollIndex = scrollIndex,
                            scrollOffset = scrollOffset
                        )
                    )
                }
            }
        }
    }

    fun clearZoomedPageTile() {
        zoomRenderJob?.cancel()
        zoomRenderJob = null
        if (_readerState.value.zoomedPageTile != null) {
            _readerState.update { it.copy(zoomedPageTile = null) }
        }
    }

    fun clearZoomedPageBitmap() {
        zoomRenderJob?.cancel()
        zoomRenderJob = null
        val cur = _readerState.value
        if (cur.zoomedPageBitmap != null || cur.zoomedPageIndex != null || cur.zoomedPageTile != null) {
            _readerState.update {
                it.copy(
                    zoomedPageIndex = null,
                    zoomedPageWidthPx = 0,
                    zoomedPageBitmap = null,
                    zoomedPageTile = null
                )
            }
        }
    }

    fun reloadCurrentPageRendering() {
        viewModelScope.launch {
            val docId = _readerState.value.activeDocId ?: return@launch
            val doc = repository.getDocumentById(docId) ?: return@launch
            loadPageForActiveDocument(doc, doc.currentPage, clearCache = true)
            _readerState.value.secondarySplitDocId?.let { splitId ->
                openSplitWithDocument(splitId)
            }
        }
    }

    private suspend fun renderPageWithSettings(file: File, pageIndex: Int, targetWidthPx: Int): Bitmap? {
        val currentSettings = settings.value
        return PdfCoreEngine.renderPdfPage(
            file = file,
            pageIndex = pageIndex,
            targetWidthPx = targetWidthPx,
            autoCropMargins = currentSettings.autoCropMargins,
            contrastBooster = currentSettings.contrastBooster,
            sepiaTint = false
        )
    }

    private fun trimBitmapCache(map: Map<Int, Bitmap>, centerPage: Int, maxEntries: Int): Map<Int, Bitmap> {
        if (map.size <= maxEntries) return map
        val keepKeys = map.keys.sortedBy { kotlin.math.abs(it - centerPage) }.take(maxEntries).toSet()
        return map.filterKeys { it in keepKeys }
    }

    private suspend fun loadPageForActiveDocument(doc: DocumentEntity, pageIndex: Int, clearCache: Boolean = false) {
        val currentSettings = settings.value
        val format = DocFormat.entries.firstOrNull { it.name == doc.format } ?: DocFormat.PDF
        if (format == DocFormat.PDF) {
            if (clearCache) {
                wordBoxCache.keys.removeAll { it.first == doc.id }
            }
            val file = PdfCoreEngine.getCleanSourcePdfFile(appContext, doc)
            val existingMap = if (clearCache) emptyMap() else _readerState.value.pageBitmaps
            val bmp = existingMap[pageIndex] ?: renderPageWithSettings(file, pageIndex, targetWidthPx = 1080)
            val isBookSpread = currentSettings.pdfScrollMode == PdfScrollMode.BOOK_SPREAD || _readerState.value.isDoublePageBookView
            val rightBmp = if (isBookSpread && pageIndex + 1 < doc.pageCount) {
                existingMap[pageIndex + 1] ?: renderPageWithSettings(file, pageIndex + 1, targetWidthPx = 760)
            } else null

            val pageText = extractTextForSpecificPage(doc.extractedTextCache, pageIndex)
            val cacheKey = doc.id to pageIndex
            val cachedBoxes = wordBoxCache[cacheKey]
            val mergedBitmaps = buildMap {
                putAll(existingMap)
                if (bmp != null) put(pageIndex, bmp)
                if (rightBmp != null && pageIndex + 1 < doc.pageCount) put(pageIndex + 1, rightBmp)
            }
            _readerState.update {
                it.copy(
                    currentPageBitmap = bmp,
                    rightSpreadBitmap = rightBmp,
                    pageBitmaps = trimBitmapCache(mergedBitmaps, pageIndex, 16),
                    zoomedPageIndex = if (clearCache) null else it.zoomedPageIndex,
                    zoomedPageWidthPx = if (clearCache) 0 else it.zoomedPageWidthPx,
                    zoomedPageBitmap = if (clearCache) null else it.zoomedPageBitmap,
                    zoomedPageTile = if (clearCache) null else it.zoomedPageTile,
                    currentPageText = pageText,
                    parsedTextPages = emptyList(),
                    pageWordBoxes = cachedBoxes.orEmpty(),
                    selectedWordBox = null,
                    selectedWordPageIndex = null,
                    selectedPageWords = emptyList(),
                    selectedWordStartIndex = null,
                    selectedWordEndIndex = null,
                    showWordActionMenu = false
                )
            }
            if (pageIndex + 1 < doc.pageCount) requestPageBitmap(pageIndex + 1)
            if (pageIndex + 2 < doc.pageCount) requestPageBitmap(pageIndex + 2)
            if (pageIndex - 1 >= 0) requestPageBitmap(pageIndex - 1)
            if (bmp != null && cachedBoxes == null) {
                viewModelScope.launch {
                    val detected = PdfCoreEngine.detectWordBoundingBoxes(bmp)
                    wordBoxCache[cacheKey] = detected
                    if (_readerState.value.activeDocId == doc.id) {
                        _readerState.update { rs -> rs.copy(pageWordBoxes = detected) }
                    }
                }
            }
        } else {
            val parsed = AllDocumentParser.parseNonPdfDocument(File(doc.filePath), format)
            val pageText = parsed.pages.getOrElse(pageIndex) { parsed.pages.firstOrNull().orEmpty() }
            _readerState.update {
                it.copy(
                    currentPageBitmap = null,
                    rightSpreadBitmap = null,
                    pageBitmaps = emptyMap(),
                    currentPageText = pageText,
                    parsedTextPages = parsed.pages,
                    pageWordBoxes = emptyList(),
                    selectedWordBox = null,
                    selectedWordPageIndex = null,
                    selectedPageWords = emptyList(),
                    selectedWordStartIndex = null,
                    selectedWordEndIndex = null,
                    showWordActionMenu = false,
                    isReflowMode = true
                )
            }
        }
    }

    fun toggleTapVocabEnabled() {
        val next = !_readerState.value.isTapVocabEnabled
        setTapVocabEnabled(next)
    }

    fun setTapVocabEnabled(enabled: Boolean) {
        _readerState.update {
            it.copy(
                isTapVocabEnabled = enabled,
                selectedWordBox = if (enabled) it.selectedWordBox else null,
                selectedWordPageIndex = if (enabled) it.selectedWordPageIndex else null
            )
        }
        if (!enabled) {
            _wordLookup.value = null
        }
    }

    fun onPdfPageTap(pageIndex: Int, xNorm: Float, yNorm: Float) {
        viewModelScope.launch {
            val rs = _readerState.value
            if (_wordLookup.value != null) {
                dismissWordLookup()
                return@launch
            }
            if (rs.showWordActionMenu) {
                _readerState.update {
                    it.copy(
                        showWordActionMenu = false,
                        selectedWordBox = null,
                        selectedWordPageIndex = null,
                        selectedPageWords = emptyList(),
                        selectedWordStartIndex = null,
                        selectedWordEndIndex = null
                    )
                }
                return@launch
            }
            if (!rs.isTapVocabEnabled || rs.activeToolSection != ReaderToolSection.NONE || rs.activeTool != EditorToolMode.NONE) return@launch
            val hit = findWordBoxNear(pageIndex, xNorm, yNorm)
            if (hit != null) {
                _readerState.update {
                    it.copy(
                        selectedWordBox = hit,
                        selectedWordPageIndex = pageIndex,
                        selectedPageWords = emptyList(),
                        selectedWordStartIndex = null,
                        selectedWordEndIndex = null,
                        showWordActionMenu = false
                    )
                }
                lookupTappedWord(hit.word)
            } else {
                _readerState.update {
                    it.copy(
                        selectedWordBox = null,
                        selectedWordPageIndex = null,
                        selectedPageWords = emptyList(),
                        selectedWordStartIndex = null,
                        selectedWordEndIndex = null,
                        showWordActionMenu = false
                    )
                }
                _wordLookup.value = null
            }
        }
    }

    /**
     * Long-pressing any word in a PDF selects that word with interactive draggable Start & End
     * selection handles (for increasing/decreasing the selection across words and lines) and opens
     * the floating Word Action Menu (Highlight / Underline / Strikethrough / Comment / Edit text /
     * Copy text / Search on web / Read aloud / Define).
     */
    fun onPdfWordLongPress(pageIndex: Int, xNorm: Float, yNorm: Float) {
        viewModelScope.launch {
            try {
                val rs = _readerState.value
                if (rs.activeToolSection != ReaderToolSection.NONE || rs.activeTool != EditorToolMode.NONE) return@launch
                val orderedWords = ensureOrderedSelectionWordsForPage(pageIndex)
                if (orderedWords.isEmpty()) return@launch

                val padX = 0.020f
                val padY = 0.018f
                val directIdx = orderedWords.indices.firstOrNull { i ->
                    val b = orderedWords[i]
                    xNorm in (b.leftNorm - padX)..(b.rightNorm + padX) &&
                        yNorm in (b.topNorm - padY)..(b.bottomNorm + padY)
                }
                val hitIdx = directIdx ?: orderedWords.indices.minByOrNull { i ->
                    val b = orderedWords[i]
                    val cx = (b.leftNorm + b.rightNorm) / 2f
                    val cy = (b.topNorm + b.bottomNorm) / 2f
                    val dx = (xNorm - cx) * 0.7f
                    val dy = (yNorm - cy) * 1.4f
                    dx * dx + dy * dy
                }?.takeIf { i ->
                    val b = orderedWords[i]
                    val cx = (b.leftNorm + b.rightNorm) / 2f
                    val cy = (b.topNorm + b.bottomNorm) / 2f
                    kotlin.math.abs(xNorm - cx) <= 0.11f && kotlin.math.abs(yNorm - cy) <= 0.045f
                } ?: return@launch

                val hit = orderedWords[hitIdx]
                _wordLookup.value = null
                _readerState.update {
                    it.copy(
                        selectedWordBox = hit,
                        selectedWordPageIndex = pageIndex,
                        selectedPageWords = orderedWords,
                        selectedWordStartIndex = hitIdx,
                        selectedWordEndIndex = hitIdx,
                        showWordActionMenu = true
                    )
                }
            } catch (_: Throwable) {
                // Keep reader responsive if OCR or bitmap rendering fails transiently
            }
        }
    }

    private suspend fun ensureOrderedSelectionWordsForPage(pageIndex: Int): List<WordBoundingBox> {
        val rs = _readerState.value
        val docId = rs.activeDocId ?: return emptyList()
        val cacheKey = docId to pageIndex
        val existing = markupWordBoxCache[cacheKey]
        if (!existing.isNullOrEmpty() && existing.any { it.word.isNotBlank() }) {
            return PdfCoreEngine.sortWordsInReadingOrder(existing.filter { it.word.isNotBlank() })
        }
        val doc = repository.getDocumentById(docId)
        val cachedBmp = rs.pageBitmaps[pageIndex]?.takeIf { !it.isRecycled }
            ?: (if (doc != null && pageIndex == doc.currentPage) rs.currentPageBitmap?.takeIf { !it.isRecycled } else null)
        val targetBmp: Bitmap = cachedBmp
            ?: doc?.takeIf { it.format == DocFormat.PDF.name }?.let {
                runCatching {
                    renderPageWithSettings(PdfCoreEngine.getCleanSourcePdfFile(appContext, it), pageIndex, targetWidthPx = 1080)
                }.getOrNull()?.takeIf { bmp -> !bmp.isRecycled }
            }
            ?: return emptyList()
        val detected = PdfCoreEngine.detectWordBoundingBoxes(targetBmp, includeAllTokens = true)
        if (detected.isNotEmpty()) {
            markupWordBoxCache[cacheKey] = detected
            val ordered = PdfCoreEngine.sortWordsInReadingOrder(detected.filter { it.word.isNotBlank() })
            if (_readerState.value.activeDocId == docId) {
                _readerState.update { state ->
                    state.copy(
                        pageWordBoxes = if (pageIndex == doc?.currentPage) ordered else state.pageWordBoxes,
                        pageWordBoxesByPage = state.pageWordBoxesByPage + (pageIndex to ordered)
                    )
                }
            }
            return ordered
        }
        return emptyList()
    }

    fun setWordSelectionRange(startIndex: Int, endIndex: Int) {
        _readerState.update { rs ->
            val words = rs.selectedPageWords
            if (words.isEmpty()) return@update rs
            val lo = minOf(startIndex, endIndex).coerceIn(0, words.lastIndex)
            val hi = maxOf(startIndex, endIndex).coerceIn(0, words.lastIndex)
            rs.copy(
                selectedWordStartIndex = lo,
                selectedWordEndIndex = hi,
                selectedWordBox = words[lo]
            )
        }
    }

    /**
     * Fine-tunes the current PDF word selection range by 1 word on either the start or end handle.
     * - adjustStart = true, delta = -1 -> increase selection leftward (include previous word)
     * - adjustStart = true, delta = +1 -> decrease selection from left (drop first word)
     * - adjustStart = false, delta = -1 -> decrease selection from right (drop last word)
     * - adjustStart = false, delta = +1 -> increase selection rightward (include next word)
     */
    fun adjustWordSelection(adjustStart: Boolean, delta: Int) {
        _readerState.update { rs ->
            val words = rs.selectedPageWords
            val rawStart = rs.selectedWordStartIndex ?: return@update rs
            val rawEnd = rs.selectedWordEndIndex ?: return@update rs
            if (words.isEmpty()) return@update rs
            val curStart = minOf(rawStart, rawEnd).coerceIn(0, words.lastIndex)
            val curEnd = maxOf(rawStart, rawEnd).coerceIn(curStart, words.lastIndex)
            val nextStart = if (adjustStart) (curStart + delta).coerceIn(0, curEnd) else curStart
            val nextEnd = if (!adjustStart) (curEnd + delta).coerceIn(curStart, words.lastIndex) else curEnd
            rs.copy(
                selectedWordStartIndex = nextStart,
                selectedWordEndIndex = nextEnd,
                selectedWordBox = words[nextStart]
            )
        }
    }

    /**
     * Expands the current word selection to cover the entire sentence containing it.
     */
    fun expandWordSelectionToSentence() {
        _readerState.update { rs ->
            val words = rs.selectedPageWords
            val rawStart = rs.selectedWordStartIndex ?: return@update rs
            val rawEnd = rs.selectedWordEndIndex ?: return@update rs
            if (words.isEmpty()) return@update rs
            val curStart = minOf(rawStart, rawEnd).coerceIn(0, words.lastIndex)
            val curEnd = maxOf(rawStart, rawEnd).coerceIn(curStart, words.lastIndex)
            val sentenceEndRegex = Regex("[.!?][\"'”’)\\]]*$")
            var s = curStart
            while (s > 0 && !sentenceEndRegex.containsMatchIn(words[s - 1].word.trim())) {
                s--
            }
            var e = curEnd
            while (e < words.lastIndex && !sentenceEndRegex.containsMatchIn(words[e].word.trim())) {
                e++
            }
            rs.copy(
                selectedWordStartIndex = s,
                selectedWordEndIndex = e,
                selectedWordBox = words[s]
            )
        }
    }

    /**
     * Applies Highlight, Underline, or Strikethrough cleanly across every line of the current
     * multi-word selection and auto-saves directly into the PDF.
     */
    fun addMarkupForSelectedWords(type: AnnotationType) {
        val rs = _readerState.value
        val docId = rs.activeDocId ?: return
        val targetPage = rs.selectedWordPageIndex ?: return
        val lineRects = rs.selectedWordLineBoxes
        if (lineRects.isEmpty()) return
        val markupColor = when (type) {
            AnnotationType.HIGHLIGHT -> 0xFFFFD600L
            AnnotationType.UNDERLINE -> 0xFF008A45L
            AnnotationType.STRIKETHROUGH -> 0xFFE61919L
            else -> rs.activeColorArgb
        }
        viewModelScope.launch {
            try {
                val groupTag = "grp:${System.currentTimeMillis()}"
                lineRects.forEach { box ->
                    val wNorm = (box.rightNorm - box.leftNorm).coerceIn(0.012f, 0.98f)
                    val hNorm = (box.bottomNorm - box.topNorm).coerceIn(0.010f, 0.16f)
                    repository.insertAnnotation(
                        AnnotationEntity(
                            documentId = docId,
                            pageIndex = targetPage,
                            type = type.name,
                            colorArgb = markupColor,
                            xNorm = box.leftNorm.coerceIn(0f, 0.98f),
                            yNorm = box.topNorm.coerceIn(0f, 0.98f),
                            widthNorm = wNorm,
                            heightNorm = hNorm,
                            textContent = box.word,
                            extraPathOrLabel = groupTag
                        )
                    )
                }
                scheduleAutoSaveActivePdf(docId)
            } catch (_: Throwable) {
                emitMessage("Could not apply markup.")
            } finally {
                dismissWordActionMenu()
            }
        }
    }

    private suspend fun findWordBoxNear(pageIndex: Int, xNorm: Float, yNorm: Float): WordBoundingBox? {
        val rs = _readerState.value
        val docId = rs.activeDocId ?: return null
        val targetBmp = rs.pageBitmaps[pageIndex] ?: rs.currentPageBitmap ?: return null
        val cacheKey = docId to pageIndex
        var boxes = wordBoxCache[cacheKey].orEmpty()
        if (boxes.isEmpty()) {
            boxes = PdfCoreEngine.detectWordBoundingBoxes(targetBmp)
            wordBoxCache[cacheKey] = boxes
            _readerState.update { it.copy(pageWordBoxes = boxes) }
        }
        val padX = 0.018f
        val padY = 0.016f
        val exactHit = boxes.firstOrNull { b ->
            xNorm in (b.leftNorm - padX)..(b.rightNorm + padX) &&
                yNorm in (b.topNorm - padY)..(b.bottomNorm + padY)
        }
        return exactHit ?: boxes.minByOrNull { b ->
            val cx = (b.leftNorm + b.rightNorm) / 2f
            val cy = (b.topNorm + b.bottomNorm) / 2f
            val dx = (xNorm - cx) * 0.7f
            val dy = (yNorm - cy) * 1.4f
            dx * dx + dy * dy
        }?.takeIf { b ->
            val cx = (b.leftNorm + b.rightNorm) / 2f
            val cy = (b.topNorm + b.bottomNorm) / 2f
            kotlin.math.abs(xNorm - cx) <= 0.09f && kotlin.math.abs(yNorm - cy) <= 0.038f
        }
    }

    fun dismissWordActionMenu() {
        _readerState.update {
            it.copy(
                showWordActionMenu = false,
                selectedWordBox = null,
                selectedWordPageIndex = null,
                selectedPageWords = emptyList(),
                selectedWordStartIndex = null,
                selectedWordEndIndex = null
            )
        }
    }

    fun defineSelectedWord() {
        val box = _readerState.value.selectedWordBox ?: return
        _readerState.update {
            it.copy(
                showWordActionMenu = false,
                selectedPageWords = emptyList(),
                selectedWordStartIndex = null,
                selectedWordEndIndex = null
            )
        }
        lookupTappedWord(box.word)
    }

    // --- One-Click Whole-View PDF Translation ---

    fun toggleWholeViewTranslation(targetLang: SupportedLanguage = settings.value.language) {
        val rs = _readerState.value
        if (rs.isWholeViewTranslated && rs.wholeViewTranslationLanguage == targetLang) {
            wholeViewTranslationJob?.cancel()
            _readerState.update {
                it.copy(
                    isWholeViewTranslated = false,
                    isTranslatingWholeView = false,
                    translationProgressLabel = ""
                )
            }
            return
        }
        changeWholeViewTranslationLanguage(targetLang)
    }

    fun changeWholeViewTranslationLanguage(targetLang: SupportedLanguage) {
        wholeViewTranslationJob?.cancel()
        wholeViewTranslationJob = viewModelScope.launch {
            val docId = _readerState.value.activeDocId ?: return@launch
            val doc = repository.getDocumentById(docId) ?: return@launch
            val pageIdx = doc.currentPage.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
            val existingTextMap = docTranslationCache[docId to targetLang.code]?.toMap().orEmpty()
            val existingOverlayMap = docOverlayTranslationCache[docId to targetLang.code]?.toMap().orEmpty()
            _readerState.update {
                it.copy(
                    isWholeViewTranslated = true,
                    wholeViewTranslationLanguage = targetLang,
                    translatedPages = existingTextMap,
                    translatedOverlayBlocks = existingOverlayMap,
                    translationProgressLabel = ""
                )
            }
            val alreadyCached = if (doc.format == DocFormat.PDF.name) {
                existingOverlayMap.containsKey(pageIdx)
            } else {
                existingTextMap.containsKey(pageIdx)
            }
            if (!alreadyCached) {
                val key = Triple(docId, targetLang.code, pageIdx)
                if (translatingPageKeys.add(key)) {
                    try {
                        translateSinglePageInWholeView(doc, pageIdx, targetLang)
                    } finally {
                        translatingPageKeys.remove(key)
                    }
                }
            }
            // Pre-warm the next page so scrolling forward shows translated text right away
            if (pageIdx + 1 < doc.pageCount && _readerState.value.isWholeViewTranslated) {
                ensurePageTranslated(pageIdx + 1)
            }
        }
    }

    private suspend fun translateSinglePageInWholeView(
        doc: DocumentEntity,
        pageIndex: Int,
        targetLang: SupportedLanguage
    ) {
        _readerState.update {
            it.copy(
                isTranslatingWholeView = true,
                translationProgressLabel = "Translating page ${pageIndex + 1} to ${targetLang.displayName}…"
            )
        }
        try {
            val pageBmp = _readerState.value.pageBitmaps[pageIndex]
                ?: if (doc.format == DocFormat.PDF.name) {
                    renderPageWithSettings(PdfCoreEngine.getCleanSourcePdfFile(appContext, doc), pageIndex, targetWidthPx = 1040)
                } else null

            // For PDFs: preserve exact original PDF formatting by translating line-level blocks
            // and drawing opaque paper-matched translated overlays directly on top of each line!
            if (doc.format == DocFormat.PDF.name && pageBmp != null) {
                val detectedBlocks = PdfCoreEngine.detectTextLineBlocks(pageBmp)
                if (detectedBlocks.isNotEmpty()) {
                    val blockPairs = detectedBlocks.map { it.id to it.originalText }
                    _readerState.update {
                        it.copy(
                            isTranslatingWholeView = true,
                            translationProgressLabel = "Translating page ${pageIndex + 1} to ${targetLang.displayName}…"
                        )
                    }
                    val translationMap = try {
                        OnDeviceTranslator.translateBlocks(blockPairs, targetLang)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "On-device block translation failed", e)
                        emptyMap()
                    }
                    // Only accept & cache block overlay if we actually translated lines (never cache untranslated text!)
                    val translatedCount = detectedBlocks.count { block ->
                        val tr = translationMap[block.id]?.trim()
                        !tr.isNullOrBlank() && !tr.equals(block.originalText.trim(), ignoreCase = true)
                    }
                    if (translationMap.isNotEmpty() && (translatedCount > 0 || targetLang == SupportedLanguage.ENGLISH)) {
                        val overlaid = detectedBlocks.map { block ->
                            block.copy(translatedText = translationMap[block.id]?.takeIf { it.isNotBlank() } ?: block.originalText)
                        }
                        val overlayBucket = docOverlayTranslationCache.getOrPut(doc.id to targetLang.code) { mutableMapOf() }
                        overlayBucket[pageIndex] = overlaid
                        if (_readerState.value.activeDocId == doc.id && _readerState.value.wholeViewTranslationLanguage == targetLang) {
                            val othersPending = translatingPageKeys.any {
                                it.first == doc.id && it.second == targetLang.code && it.third != pageIndex
                            }
                            _readerState.update { rs ->
                                rs.copy(
                                    pageBitmaps = rs.pageBitmaps + (pageIndex to pageBmp),
                                    translatedOverlayBlocks = rs.translatedOverlayBlocks + (pageIndex to overlaid),
                                    isTranslatingWholeView = othersPending,
                                    translationProgressLabel = if (othersPending) rs.translationProgressLabel else ""
                                )
                            }
                        }
                        return
                    }
                }
            }

            // Fallback for non-PDF text documents (DOCX/EPUB/TXT) or pages with no detected Latin line boxes
            var pageText = extractTextForSpecificPage(doc.extractedTextCache, pageIndex)
            if (pageText.trim().length < 20 && pageBmp != null) {
                val ocrText = PdfCoreEngine.runOnDeviceOcr(pageBmp)
                if (ocrText.isNotBlank()) {
                    pageText = ocrText
                }
            }

            val translated = OnDeviceTranslator.translateText(pageText, targetLang)

            if (translated.isNotBlank()) {
                val bucket = docTranslationCache.getOrPut(doc.id to targetLang.code) { mutableMapOf() }
                bucket[pageIndex] = translated
                if (doc.format == DocFormat.PDF.name) {
                    // Also wrap as a clean full-page readable overlay block if ML Kit didn't find line boxes
                    val fullOverlay = listOf(
                        TranslatedTextBlock(
                            id = 0,
                            originalText = pageText,
                            translatedText = translated,
                            leftNorm = 0.04f,
                            topNorm = 0.04f,
                            rightNorm = 0.96f,
                            bottomNorm = 0.96f
                        )
                    )
                    val overlayBucket = docOverlayTranslationCache.getOrPut(doc.id to targetLang.code) { mutableMapOf() }
                    overlayBucket[pageIndex] = fullOverlay
                    if (_readerState.value.activeDocId == doc.id && _readerState.value.wholeViewTranslationLanguage == targetLang) {
                        val othersPending = translatingPageKeys.any {
                            it.first == doc.id && it.second == targetLang.code && it.third != pageIndex
                        }
                        _readerState.update { rs ->
                            rs.copy(
                                translatedPages = rs.translatedPages + (pageIndex to translated),
                                translatedOverlayBlocks = rs.translatedOverlayBlocks + (pageIndex to fullOverlay),
                                isTranslatingWholeView = othersPending,
                                translationProgressLabel = if (othersPending) rs.translationProgressLabel else ""
                            )
                        }
                    }
                } else if (_readerState.value.activeDocId == doc.id && _readerState.value.wholeViewTranslationLanguage == targetLang) {
                    val othersPending = translatingPageKeys.any {
                        it.first == doc.id && it.second == targetLang.code && it.third != pageIndex
                    }
                    _readerState.update { rs ->
                        rs.copy(
                            translatedPages = rs.translatedPages + (pageIndex to translated),
                            isTranslatingWholeView = othersPending,
                            translationProgressLabel = if (othersPending) rs.translationProgressLabel else ""
                        )
                    }
                }
            } else {
                _readerState.update { it.copy(isTranslatingWholeView = false, translationProgressLabel = "") }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Whole-view PDF translation failed", e)
            _readerState.update { it.copy(isTranslatingWholeView = false, translationProgressLabel = "") }
            emitMessage("Translation failed: ${e.localizedMessage ?: "Please try again."}")
        }
    }

    private fun extractTextForSpecificPage(fullCache: String, pageIndex: Int): String {
        if (fullCache.isBlank()) return ""
        val marker = "--- Page ${pageIndex + 1} ---"
        val start = fullCache.indexOf(marker)
        if (start >= 0) {
            val bodyStart = start + marker.length
            val nextMarker = fullCache.indexOf("--- Page ", bodyStart)
            return if (nextMarker > bodyStart) {
                fullCache.substring(bodyStart, nextMarker).trim()
            } else {
                fullCache.substring(bodyStart).trim()
            }
        }
        return fullCache
    }

    fun toggleDoublePageView() {
        val next = if (settings.value.pdfScrollMode == PdfScrollMode.BOOK_SPREAD) {
            PdfScrollMode.VERTICAL_CONTINUOUS
        } else {
            PdfScrollMode.BOOK_SPREAD
        }
        setPdfScrollMode(next)
    }

    fun toggleReflowMode() {
        val enteringReflow = !_readerState.value.isReflowMode
        _readerState.update {
            it.copy(
                isReflowMode = enteringReflow,
                isWholeViewTranslated = if (enteringReflow) false else it.isWholeViewTranslated,
                activeTool = if (enteringReflow) EditorToolMode.NONE else it.activeTool
            )
        }
        if (enteringReflow) {
            val docId = _readerState.value.activeDocId ?: return
            val doc = allDocuments.value.firstOrNull { it.id == docId } ?: return
            val pageIdx = doc.currentPage.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
            ensurePageReflowText(pageIdx)
            if (pageIdx + 1 < doc.pageCount) ensurePageReflowText(pageIdx + 1)
        }
    }

    fun ensurePageReflowText(pageIndex: Int) {
        val rs = _readerState.value
        val docId = rs.activeDocId ?: return
        val doc = allDocuments.value.firstOrNull { it.id == docId } ?: return
        val safePageCount = doc.pageCount.coerceAtLeast(1)
        if (pageIndex !in 0 until safePageCount) return

        // Fast-path: in-memory cache
        val cached = reflowPageCache[docId]?.get(pageIndex)
        if (cached != null) {
            if (!rs.reflowPages.containsKey(pageIndex)) {
                _readerState.update { state ->
                    state.copy(reflowPages = state.reflowPages + (pageIndex to cached))
                }
            }
            return
        }

        // Fast-path: non-PDF text documents already have parsedTextPages
        if (doc.format != DocFormat.PDF.name) {
            val raw = rs.parsedTextPages.getOrNull(pageIndex)
                ?: extractTextForSpecificPage(doc.extractedTextCache, pageIndex)
            val blocks = reconstructReflowBlocksFromPlainText(raw)
            reflowPageCache.getOrPut(docId) { mutableMapOf() }[pageIndex] = blocks
            _readerState.update { state ->
                state.copy(reflowPages = state.reflowPages + (pageIndex to blocks))
            }
            return
        }

        val key = docId to pageIndex
        if (!extractingReflowKeys.add(key)) return

        _readerState.update { state ->
            state.copy(reflowExtractingPages = state.reflowExtractingPages + pageIndex)
        }

        viewModelScope.launch {
            try {
                val freshDoc = repository.getDocumentById(docId) ?: doc
                val marker = "--- Page ${pageIndex + 1} ---"
                val hasMarkerInCache = freshDoc.extractedTextCache.contains(marker)
                val cachedPagePlain = if (hasMarkerInCache) {
                    extractTextForSpecificPage(freshDoc.extractedTextCache, pageIndex)
                } else ""

                val pdfFile = PdfCoreEngine.getCleanSourcePdfFile(appContext, freshDoc)
                var bmp = _readerState.value.pageBitmaps[pageIndex]
                if (bmp == null) {
                    bmp = PdfCoreEngine.renderPdfPage(pdfFile, pageIndex, targetWidthPx = 1280)
                }

                var detectedLines = if (bmp != null) {
                    PdfCoreEngine.detectTextLineBlocks(bmp)
                } else emptyList()

                if (detectedLines.isEmpty() && pdfFile.exists()) {
                    val boosted = PdfCoreEngine.renderPdfPage(
                        file = pdfFile,
                        pageIndex = pageIndex,
                        targetWidthPx = 1440,
                        contrastBooster = true
                    )
                    if (boosted != null) {
                        detectedLines = PdfCoreEngine.detectTextLineBlocks(boosted)
                    }
                }

                val blocks = if (detectedLines.isNotEmpty()) {
                    reconstructReflowBlocksFromLines(detectedLines)
                } else if (cachedPagePlain.isNotBlank()) {
                    reconstructReflowBlocksFromPlainText(cachedPagePlain)
                } else {
                    emptyList()
                }

                // Persist extracted text back into Room cache for instant search & Read Aloud
                if (blocks.isNotEmpty() && !hasMarkerInCache) {
                    val joinedText = blocks.joinToString("\n\n") { it.text }
                    val updatedCache = (freshDoc.extractedTextCache + "\n\n$marker\n$joinedText").trim()
                    repository.updateExtractedText(docId, updatedCache)
                }

                reflowPageCache.getOrPut(docId) { mutableMapOf() }[pageIndex] = blocks
                if (_readerState.value.activeDocId == docId) {
                    val joinedForCurrent = if (pageIndex == freshDoc.currentPage && blocks.isNotEmpty()) {
                        blocks.joinToString("\n\n") { it.text }
                    } else null
                    _readerState.update { state ->
                        state.copy(
                            reflowPages = state.reflowPages + (pageIndex to blocks),
                            reflowExtractingPages = state.reflowExtractingPages - pageIndex,
                            currentPageText = joinedForCurrent ?: state.currentPageText
                        )
                    }
                }
            } finally {
                extractingReflowKeys.remove(key)
                _readerState.update { state ->
                    state.copy(reflowExtractingPages = state.reflowExtractingPages - pageIndex)
                }
            }
        }
    }

    private fun reconstructReflowBlocksFromLines(lines: List<TranslatedTextBlock>): List<ReflowParagraphBlock> {
        val cleaned = lines
            .map { it.copy(originalText = it.originalText.replace(Regex("\\s+"), " ").trim()) }
            .filter { it.originalText.isNotBlank() }
        if (cleaned.isEmpty()) return emptyList()

        val sorted = cleaned.sortedWith(compareBy<TranslatedTextBlock>({ it.topNorm }, { it.leftNorm }))
        val heights = sorted.map { (it.bottomNorm - it.topNorm).coerceAtLeast(0.008f) }.sorted()
        val medianHeight = heights[heights.size / 2]

        val result = mutableListOf<ReflowParagraphBlock>()
        val paraBuilder = StringBuilder()
        var currentIsHeading = false
        var prevLine: TranslatedTextBlock? = null

        fun flushParagraph() {
            val text = paraBuilder.toString().replace(Regex("\\s+"), " ").trim()
            if (text.isNotBlank()) {
                result.add(ReflowParagraphBlock(text = text, isHeading = currentIsHeading))
            }
            paraBuilder.clear()
            currentIsHeading = false
        }

        val bulletRegex = Regex("^([•●▪◦\\-*]|\\d+[.)]|[a-zA-Z][.)])\\s+")

        for (line in sorted) {
            val lineHeight = (line.bottomNorm - line.topNorm).coerceAtLeast(0.008f)
            val text = line.originalText
            val looksLikeHeading = (lineHeight >= medianHeight * 1.24f && text.length <= 120) ||
                (text.length in 3..68 &&
                    text == text.uppercase() &&
                    text.any { it.isLetter() } &&
                    !text.endsWith("."))
            val looksLikeBullet = bulletRegex.containsMatchIn(text)

            val prev = prevLine
            if (prev == null) {
                paraBuilder.append(text)
                currentIsHeading = looksLikeHeading
            } else {
                val verticalGap = line.topNorm - prev.bottomNorm
                val prevWidth = (prev.rightNorm - prev.leftNorm).coerceAtLeast(0.01f)
                val prevEndedSentence = prev.originalText.endsWith(".") ||
                    prev.originalText.endsWith("?") ||
                    prev.originalText.endsWith("!") ||
                    prev.originalText.endsWith(":") ||
                    prev.originalText.endsWith("।")
                val significantGap = verticalGap > medianHeight * 0.95f
                val indentedStart = (line.leftNorm - prev.leftNorm) > 0.035f && prevEndedSentence
                val shortPrevLineBreak = prevWidth < 0.56f && prevEndedSentence && verticalGap > medianHeight * 0.25f

                val startNewPara = significantGap ||
                    looksLikeHeading ||
                    currentIsHeading ||
                    looksLikeBullet ||
                    indentedStart ||
                    shortPrevLineBreak

                if (startNewPara) {
                    flushParagraph()
                    paraBuilder.append(text)
                    currentIsHeading = looksLikeHeading
                } else {
                    val curStr = paraBuilder.toString()
                    if (curStr.endsWith("-") && curStr.length >= 2 && curStr[curStr.length - 2].isLetter() &&
                        text.firstOrNull()?.isLowerCase() == true
                    ) {
                        // De-hyphenate wrapped English word across PDF line breaks
                        paraBuilder.deleteCharAt(paraBuilder.length - 1)
                        paraBuilder.append(text)
                    } else {
                        paraBuilder.append(' ')
                        paraBuilder.append(text)
                    }
                }
            }
            prevLine = line
        }
        flushParagraph()
        return result
    }

    private fun reconstructReflowBlocksFromPlainText(raw: String): List<ReflowParagraphBlock> {
        if (raw.isBlank()) return emptyList()
        return raw.split(Regex("\\n\\s*\\n+"))
            .map { chunk ->
                chunk.lines()
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .fold(StringBuilder()) { sb, line ->
                        if (sb.isEmpty()) {
                            sb.append(line)
                        } else if (sb.endsWith("-") && sb.length >= 2 && sb[sb.length - 2].isLetter() &&
                            line.firstOrNull()?.isLowerCase() == true
                        ) {
                            sb.deleteCharAt(sb.length - 1)
                            sb.append(line)
                        } else {
                            sb.append(' ').append(line)
                        }
                        sb
                    }.toString().trim()
            }
            .filter { it.isNotBlank() }
            .map { text ->
                val isHeading = text.length in 3..72 &&
                    !text.endsWith(".") &&
                    !text.endsWith(",") &&
                    (text == text.uppercase() || text.startsWith("Chapter ", ignoreCase = true))
                ReflowParagraphBlock(text = text, isHeading = isHeading)
            }
    }

    private var documentSearchJob: Job? = null

    fun clearDocumentSearch() {
        documentSearchJob?.cancel()
        _readerState.update {
            it.copy(
                searchQuery = "",
                searchMatches = emptyList(),
                currentSearchMatchIndex = 0,
                isSearchingDocument = false
            )
        }
    }

    fun stepDocumentSearchMatch(delta: Int): Int? {
        val matches = _readerState.value.searchMatches
        if (matches.isEmpty()) return null
        val cur = _readerState.value.currentSearchMatchIndex.coerceIn(0, matches.lastIndex)
        val next = ((cur + delta) % matches.size + matches.size) % matches.size
        _readerState.update { it.copy(currentSearchMatchIndex = next) }
        val targetPage = matches[next].pageIndex
        goToPage(targetPage)
        return targetPage
    }

    fun searchInActiveDocument(rawQuery: String) {
        val query = rawQuery.trim()
        documentSearchJob?.cancel()
        if (query.isBlank()) {
            _readerState.update {
                it.copy(
                    searchQuery = rawQuery,
                    searchMatches = emptyList(),
                    currentSearchMatchIndex = 0,
                    isSearchingDocument = false
                )
            }
            return
        }

        _readerState.update {
            it.copy(
                searchQuery = rawQuery,
                searchMatches = emptyList(),
                currentSearchMatchIndex = 0,
                isSearchingDocument = true
            )
        }

        documentSearchJob = viewModelScope.launch {
            kotlinx.coroutines.delay(180L)
            val docId = _readerState.value.activeDocId ?: run {
                _readerState.update { it.copy(isSearchingDocument = false) }
                return@launch
            }
            val doc = repository.getDocumentById(docId) ?: run {
                _readerState.update { it.copy(isSearchingDocument = false) }
                return@launch
            }
            val totalPages = doc.pageCount.coerceAtLeast(1)
            val startPage = doc.currentPage.coerceIn(0, totalPages - 1)
            val isPdf = doc.format == DocFormat.PDF.name
            val pdfFile = if (isPdf) PdfCoreEngine.getCleanSourcePdfFile(appContext, doc) else null
            val queryTokens = query.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
            if (queryTokens.isEmpty()) {
                _readerState.update { it.copy(isSearchingDocument = false) }
                return@launch
            }

            // Scan active page first for instant highlighting, then scan all other pages in order
            val scanOrder = buildList {
                add(startPage)
                for (p in 0 until totalPages) {
                    if (p != startPage) add(p)
                }
            }

            val foundMatches = mutableListOf<PdfSearchMatch>()
            var jumpedToFirst = false

            for (pageIdx in scanOrder) {
                if (_readerState.value.activeDocId != docId || _readerState.value.searchQuery.trim() != query) {
                    return@launch
                }

                val pageMatches = withContext(Dispatchers.IO) {
                    if (isPdf && pdfFile != null) {
                        val cacheKey = docId to pageIdx
                        var boxes = wordBoxCache[cacheKey]
                        if (boxes == null) {
                            val existingBmp = _readerState.value.pageBitmaps[pageIdx]
                                ?: if (pageIdx == startPage) _readerState.value.currentPageBitmap else null
                            val bmp = existingBmp ?: PdfCoreEngine.renderPdfPage(
                                file = pdfFile,
                                pageIndex = pageIdx,
                                targetWidthPx = 960
                            )
                            boxes = if (bmp != null) PdfCoreEngine.detectWordBoundingBoxes(bmp) else emptyList()
                            wordBoxCache[cacheKey] = boxes
                            if (boxes.isNotEmpty()) {
                                _readerState.update { rs ->
                                    if (rs.activeDocId == docId) {
                                        rs.copy(pageWordBoxesByPage = rs.pageWordBoxesByPage + (pageIdx to boxes))
                                    } else rs
                                }
                            }
                        }
                        findWordBoxMatchesOnPage(pageIdx, boxes, queryTokens)
                    } else {
                        val pageText = extractTextForSpecificPage(doc.extractedTextCache, pageIdx)
                            .ifBlank { _readerState.value.parsedTextPages.getOrNull(pageIdx).orEmpty() }
                        if (pageText.contains(query, ignoreCase = true)) {
                            listOf(PdfSearchMatch(pageIndex = pageIdx, box = null, matchedText = query))
                        } else emptyList()
                    }
                }

                if (pageMatches.isNotEmpty()) {
                    foundMatches.addAll(pageMatches)
                    val sorted = foundMatches.sortedWith(
                        compareBy<PdfSearchMatch>(
                            { it.pageIndex },
                            { it.box?.topNorm ?: 0f },
                            { it.box?.leftNorm ?: 0f }
                        )
                    )
                    val preferredIdx = if (!jumpedToFirst) {
                        val onStart = sorted.indexOfFirst { it.pageIndex == startPage }
                        if (onStart >= 0) onStart else 0
                    } else {
                        _readerState.value.currentSearchMatchIndex.coerceIn(0, sorted.lastIndex)
                    }
                    _readerState.update {
                        it.copy(
                            searchMatches = sorted,
                            currentSearchMatchIndex = preferredIdx
                        )
                    }
                    if (!jumpedToFirst) {
                        jumpedToFirst = true
                        val firstPage = sorted[preferredIdx].pageIndex
                        if (firstPage != startPage) {
                            goToPage(firstPage)
                        }
                    }
                }
            }

            _readerState.update { it.copy(isSearchingDocument = false) }
        }
    }

    private fun findWordBoxMatchesOnPage(
        pageIndex: Int,
        rawBoxes: List<WordBoundingBox>,
        queryTokens: List<String>
    ): List<PdfSearchMatch> {
        if (rawBoxes.isEmpty() || queryTokens.isEmpty()) return emptyList()
        val ordered = rawBoxes.sortedWith(
            compareBy<WordBoundingBox>(
                { ((it.topNorm + it.bottomNorm) * 0.5f * 45f).toInt() },
                { it.leftNorm }
            )
        )
        val out = mutableListOf<PdfSearchMatch>()
        if (queryTokens.size == 1) {
            val needle = queryTokens.first()
            val cleanNeedle = needle.replace(Regex("[^\\p{L}\\p{N}]"), "")
            ordered.forEach { wb ->
                val rawLower = wb.word.lowercase()
                val cleanWord = rawLower.replace(Regex("[^\\p{L}\\p{N}]"), "")
                val matched = rawLower.contains(needle) ||
                    (cleanNeedle.isNotEmpty() && cleanWord.contains(cleanNeedle))
                if (matched) {
                    out.add(PdfSearchMatch(pageIndex = pageIndex, box = wb, matchedText = wb.word))
                }
            }
        } else {
            val cleanNeedles = queryTokens.map { it.replace(Regex("[^\\p{L}\\p{N}]"), "") }
            val n = queryTokens.size
            for (i in 0..(ordered.size - n)) {
                var allMatch = true
                for (k in 0 until n) {
                    val wb = ordered[i + k]
                    val rawLower = wb.word.lowercase()
                    val cleanWord = rawLower.replace(Regex("[^\\p{L}\\p{N}]"), "")
                    val needle = queryTokens[k]
                    val cleanNeedle = cleanNeedles[k]
                    val ok = rawLower.contains(needle) ||
                        (cleanNeedle.isNotEmpty() && cleanWord.contains(cleanNeedle))
                    if (!ok) {
                        allMatch = false
                        break
                    }
                }
                if (allMatch) {
                    val slice = ordered.subList(i, i + n)
                    val unionBox = WordBoundingBox(
                        word = slice.joinToString(" ") { it.word },
                        leftNorm = slice.minOf { it.leftNorm },
                        topNorm = slice.minOf { it.topNorm },
                        rightNorm = slice.maxOf { it.rightNorm },
                        bottomNorm = slice.maxOf { it.bottomNorm }
                    )
                    out.add(PdfSearchMatch(pageIndex = pageIndex, box = unionBox, matchedText = unionBox.word))
                }
            }
        }
        return out
    }

    fun toggleAutoScroll() {
        _readerState.update { it.copy(isAutoScrolling = !it.isAutoScrolling) }
    }

    fun toggleFullScreenReader() {
        _readerState.update { it.copy(isFullScreenReader = !it.isFullScreenReader) }
    }

    fun toggleFullScreenAmoledNight() {
        viewModelScope.launch {
            val currentlyActive = settings.value.amoledNightPdf && _readerState.value.isFullScreenReader
            if (currentlyActive) {
                settingsRepo.setAmoledNightPdf(false)
                _readerState.update { it.copy(isFullScreenReader = false) }
            } else {
                settingsRepo.setAmoledNightPdf(true)
                _readerState.update { it.copy(isFullScreenReader = true) }
            }
        }
    }

    fun openToolSection(section: ReaderToolSection) {
        val defaultTool = when (section) {
            ReaderToolSection.NONE -> EditorToolMode.NONE
            ReaderToolSection.EDIT_PDF -> EditorToolMode.EDIT_TEXT
            ReaderToolSection.COMMENT -> EditorToolMode.STICKY_NOTE
            ReaderToolSection.HIGHLIGHT -> EditorToolMode.HIGHLIGHT
            ReaderToolSection.DRAW -> EditorToolMode.FREEHAND
            ReaderToolSection.FILL_SIGN -> EditorToolMode.FORM_FIELD
        }
        val defaultColor = when (section) {
            ReaderToolSection.HIGHLIGHT -> 0xFFFFD600L
            ReaderToolSection.DRAW -> 0xFFE61919L
            ReaderToolSection.FILL_SIGN -> 0xFF18181BL
            ReaderToolSection.EDIT_PDF -> 0xFF18181BL
            ReaderToolSection.COMMENT -> 0xFFF59E0BL
            ReaderToolSection.NONE -> _readerState.value.activeColorArgb
        }
        _readerState.update { cur ->
            cur.copy(
                activeToolSection = section,
                activeTool = defaultTool,
                activeColorArgb = defaultColor,
                selectedWordBox = null,
                selectedWordPageIndex = null,
                selectedPageWords = emptyList(),
                selectedWordStartIndex = null,
                selectedWordEndIndex = null,
                showWordActionMenu = false
            )
        }
        if (section != ReaderToolSection.NONE) {
            _wordLookup.value = null
        }
        if (section == ReaderToolSection.HIGHLIGHT) {
            editingSessionSnapshot = null
            editingSessionDocId = null
            val activeDocId = _readerState.value.activeDocId
            val currentPage = allDocuments.value.firstOrNull { it.id == activeDocId }?.currentPage ?: 0
            ensurePageWordBoxes(currentPage)
            ensurePageWordBoxes(currentPage + 1)
        } else if (section != ReaderToolSection.NONE) {
            val activeDocId = _readerState.value.activeDocId
            if (activeDocId != null) {
                viewModelScope.launch {
                    editingSessionDocId = activeDocId
                    editingSessionSnapshot = repository.getAnnotationsSnapshot(activeDocId)
                }
            }
        }
    }

    /**
     * Called when tapping Done or Back from an active tool mode:
     * - Highlight / Underline / Strikethrough auto-save directly into the PDF with zero prompt.
     * - All other editing modes (Edit PDF, Draw, Fill & Sign, Comment) ask to save if edits were made!
     */
    fun requestCloseToolSection() {
        val rs = _readerState.value
        val section = rs.activeToolSection
        if (section == ReaderToolSection.NONE || section == ReaderToolSection.HIGHLIGHT) {
            closeToolSection()
            return
        }
        val docId = rs.activeDocId
        val snapshot = editingSessionSnapshot
        if (docId == null || snapshot == null || editingSessionDocId != docId) {
            closeToolSection()
            return
        }
        viewModelScope.launch {
            val current = repository.getAnnotationsSnapshot(docId)
            val hasChanges = annotationsDiffer(snapshot, current)
            if (hasChanges) {
                _readerState.update { it.copy(showSaveEditPrompt = true) }
            } else {
                closeToolSection()
            }
        }
    }

    fun dismissSaveEditPrompt() {
        _readerState.update { it.copy(showSaveEditPrompt = false) }
    }

    fun confirmSaveEditsToPdf(closeAfter: Boolean = true) {
        viewModelScope.launch {
            val docId = _readerState.value.activeDocId ?: run {
                if (closeAfter) closeToolSection()
                return@launch
            }
            val doc = repository.getDocumentById(docId) ?: run {
                if (closeAfter) closeToolSection()
                return@launch
            }
            autoSavePdfJob?.cancel()
            _readerState.update { it.copy(showSaveEditPrompt = false, isSavingPdfChanges = true) }
            try {
                val anns = repository.getAnnotationsSnapshot(docId)
                var savedLocally = false
                if (doc.format == DocFormat.PDF.name) {
                    val newLen = PdfCoreEngine.saveAnnotationsIntoPdfFile(appContext, doc, anns)
                    if (newLen != null) {
                        repository.updateDocument(doc.copy(fileSizeBytes = newLen))
                        savedLocally = true
                    }
                }
                editingSessionDocId = docId
                editingSessionSnapshot = anns
                if (savedLocally && doc.driveFileId.isNotBlank()) {
                    uploadSavedDocumentToDrive(docId, showSuccessToast = true)
                } else {
                    emitMessage("Saved changes to PDF")
                }
            } finally {
                _readerState.update { it.copy(isSavingPdfChanges = false) }
                if (closeAfter) closeToolSection()
            }
        }
    }

    fun discardUnsavedEditsAndClose() {
        viewModelScope.launch {
            val docId = _readerState.value.activeDocId
            val snapshot = editingSessionSnapshot
            _readerState.update { it.copy(showSaveEditPrompt = false) }
            if (docId != null && snapshot != null && editingSessionDocId == docId) {
                val current = repository.getAnnotationsSnapshot(docId)
                val snapById = snapshot.associateBy { it.id }
                val curById = current.associateBy { it.id }
                // Delete annotations added during this editing session
                current.forEach { ann ->
                    if (!snapById.containsKey(ann.id)) {
                        repository.deleteAnnotationById(ann.id)
                    }
                }
                // Restore modified or deleted annotations from session snapshot
                snapshot.forEach { orig ->
                    val now = curById[orig.id]
                    if (now == null) {
                        repository.insertAnnotation(orig)
                    } else if (now != orig) {
                        repository.updateAnnotation(orig)
                    }
                }
            }
            closeToolSection()
        }
    }

    fun closeToolSection() {
        editingSessionSnapshot = null
        editingSessionDocId = null
        _readerState.update {
            it.copy(
                activeToolSection = ReaderToolSection.NONE,
                activeTool = EditorToolMode.NONE,
                showSaveEditPrompt = false
            )
        }
    }

    private fun annotationsDiffer(a: List<AnnotationEntity>, b: List<AnnotationEntity>): Boolean {
        if (a.size != b.size) return true
        val mapA = a.associateBy { it.id }
        return b.any { item -> mapA[item.id] != item }
    }

    private fun annotationSyncUid(ann: AnnotationEntity): String =
        "${ann.createdAt}_${(ann.xNorm * 10000).toInt()}_${(ann.yNorm * 10000).toInt()}_${ann.pageIndex}_${ann.type}"

    private fun scheduleAutoSaveActivePdf(docId: Long) {
        // 1. INSTANT LIVE SYNC (~120ms debounce): sends ~2KB highlight JSON to Google Drive
        // so Device 2 displays the 1st stroke automatically within ~1-2 seconds!
        fastSidecarPushJob?.cancel()
        fastSidecarPushJob = viewModelScope.launch {
            kotlinx.coroutines.delay(120L)
            pushFastSidecarForDoc(docId)
        }

        // 2. BACKGROUND PDF FILE BAKE (~2.8s debounce after pausing strokes):
        // burns highlights permanently into the actual PDF file & updates Google Drive PDF
        autoSavePdfJob?.cancel()
        autoSavePdfJob = viewModelScope.launch {
            kotlinx.coroutines.delay(2800L)
            val doc = repository.getDocumentById(docId) ?: return@launch
            if (doc.format != DocFormat.PDF.name) return@launch
            val anns = repository.getAnnotationsSnapshot(docId)
            val newLen = PdfCoreEngine.saveAnnotationsIntoPdfFile(appContext, doc, anns)
            if (newLen != null) {
                repository.updateDocument(doc.copy(fileSizeBytes = newLen))
                if (doc.driveFileId.isNotBlank()) {
                    uploadSavedDocumentToDrive(docId, showSuccessToast = false)
                }
            }
        }
    }

    private suspend fun pushFastSidecarForDoc(docId: Long) {
        val doc = repository.getDocumentById(docId) ?: return
        if (doc.driveFileId.isBlank() || doc.format != DocFormat.PDF.name) return
        val token = driveAccessToken
        if (token.isNullOrBlank()) {
            pendingFastSyncDocIds.add(docId)
            return
        }
        if (_readerState.value.activeDocId == docId) {
            _readerState.update { it.copy(driveSyncBadgeText = "Syncing…") }
        }
        val anns = repository.getAnnotationsSnapshot(docId)
        val rev = System.currentTimeMillis()
        val bakedMeta = bakedPdfMetaByDriveId[doc.driveFileId]
        val payload = DriveAnnotationSyncPayload(
            revision = rev,
            senderDeviceId = syncDeviceId,
            bakedPdfModifiedTime = bakedMeta?.first ?: doc.driveModifiedTime,
            bakedUids = bakedMeta?.second ?: emptySet(),
            annotations = anns.map { ann ->
                DriveSyncedAnnotation(
                    uid = annotationSyncUid(ann),
                    pageIndex = ann.pageIndex,
                    type = ann.type,
                    colorArgb = ann.colorArgb,
                    xNorm = ann.xNorm,
                    yNorm = ann.yNorm,
                    widthNorm = ann.widthNorm,
                    heightNorm = ann.heightNorm,
                    strokePointsJson = ann.strokePointsJson,
                    textContent = ann.textContent,
                    extraPathOrLabel = ann.extraPathOrLabel,
                    createdAt = ann.createdAt
                )
            }
        )
        val res = GoogleDriveEngine.pushAnnotationSyncJson(token, doc.driveFileId, payload)
        res.onSuccess { newSidecarModTime ->
            pendingFastSyncDocIds.remove(docId)
            if (newSidecarModTime.isNotBlank()) {
                lastSeenSidecarModTime[doc.driveFileId] = newSidecarModTime
            }
            lastAppliedSyncRevision[doc.driveFileId] = rev
            if (_readerState.value.activeDocId == docId) {
                _readerState.update { it.copy(driveSyncBadgeText = "Synced") }
            }
        }.onFailure { err ->
            pendingFastSyncDocIds.add(docId)
            val msg = err.localizedMessage.orEmpty()
            if (msg.contains("expired", ignoreCase = true) || msg.contains("Reconnect", ignoreCase = true)) {
                driveAccessToken = null
                _driveState.update { it.copy(isConnected = false, errorMessage = msg) }
                if (_readerState.value.activeDocId == docId) {
                    _readerState.update { it.copy(driveSyncBadgeText = "Reconnect Drive") }
                }
            }
        }
    }

    private fun startDriveLiveSyncPollingIfNeeded(docId: Long) {
        driveLivePollJob?.cancel()
        driveLivePollJob = viewModelScope.launch {
            while (_currentDestination.value == MainDestination.READER && _readerState.value.activeDocId == docId) {
                kotlinx.coroutines.delay(1500L)
                if (_currentDestination.value != MainDestination.READER || _readerState.value.activeDocId != docId) break
                pullLatestSidecarNow(docId, forceCheck = false)
            }
        }
    }

    private fun stopDriveLiveSyncPolling() {
        driveLivePollJob?.cancel()
        driveLivePollJob = null
    }

    private suspend fun pullLatestSidecarNow(docId: Long, forceCheck: Boolean) {
        val doc = repository.getDocumentById(docId) ?: return
        if (doc.driveFileId.isBlank() || doc.format != DocFormat.PDF.name) return
        val token = driveAccessToken ?: return
        // Never overwrite un-pushed local strokes on this device
        if (docId in pendingFastSyncDocIds) {
            pushFastSidecarForDoc(docId)
            return
        }

        val metaRes = GoogleDriveEngine.checkSyncSidecarMeta(token, doc.driveFileId)
        val (sidecarId, remoteModTime) = metaRes.getOrElse { err ->
            if (err.localizedMessage?.contains("expired", ignoreCase = true) == true) {
                driveAccessToken = null
                _driveState.update { it.copy(isConnected = false) }
            }
            return
        } ?: return

        val prevModTime = lastSeenSidecarModTime[doc.driveFileId]
        if (!forceCheck && remoteModTime.isNotBlank() && remoteModTime == prevModTime) return

        val payload = GoogleDriveEngine.fetchAnnotationSyncJson(token, sidecarId).getOrNull() ?: return
        if (remoteModTime.isNotBlank()) {
            lastSeenSidecarModTime[doc.driveFileId] = remoteModTime
        }
        if (payload.senderDeviceId == syncDeviceId) return
        val lastRev = lastAppliedSyncRevision[doc.driveFileId] ?: 0L
        if (!forceCheck && payload.revision <= lastRev) return
        lastAppliedSyncRevision[doc.driveFileId] = payload.revision
        bakedPdfMetaByDriveId[doc.driveFileId] = payload.bakedPdfModifiedTime to payload.bakedUids

        // Filter out annotations already permanently baked into this device's downloaded PDF version
        val localPdfHasBaked = payload.bakedPdfModifiedTime.isNotBlank() &&
            doc.driveModifiedTime.isNotBlank() &&
            doc.driveModifiedTime >= payload.bakedPdfModifiedTime
        val desiredRemote = payload.annotations.filterNot { localPdfHasBaked && it.uid in payload.bakedUids }

        val currentLocal = repository.getAnnotationsSnapshot(docId)
        val currentByUid = currentLocal.associateBy { annotationSyncUid(it) }
        val desiredUids = desiredRemote.map { it.uid }.toSet()

        // Remove annotations deleted on the other device
        currentLocal.forEach { localAnn ->
            if (annotationSyncUid(localAnn) !in desiredUids) {
                repository.deleteAnnotationById(localAnn.id)
            }
        }
        // Insert new highlight/annotation strokes from the other device immediately!
        var addedAny = false
        desiredRemote.forEach { remoteAnn ->
            if (!currentByUid.containsKey(remoteAnn.uid)) {
                repository.insertAnnotation(
                    AnnotationEntity(
                        documentId = docId,
                        pageIndex = remoteAnn.pageIndex,
                        type = remoteAnn.type,
                        colorArgb = remoteAnn.colorArgb,
                        xNorm = remoteAnn.xNorm,
                        yNorm = remoteAnn.yNorm,
                        widthNorm = remoteAnn.widthNorm,
                        heightNorm = remoteAnn.heightNorm,
                        strokePointsJson = remoteAnn.strokePointsJson,
                        textContent = remoteAnn.textContent,
                        extraPathOrLabel = remoteAnn.extraPathOrLabel,
                        createdAt = remoteAnn.createdAt
                    )
                )
                addedAny = true
            }
        }
        if (_readerState.value.activeDocId == docId && addedAny) {
            _readerState.update { it.copy(driveSyncBadgeText = "Live synced") }
        }
    }

    private suspend fun uploadSavedDocumentToDrive(docId: Long, showSuccessToast: Boolean) {
        val doc = repository.getDocumentById(docId) ?: return
        if (doc.driveFileId.isBlank() || doc.format != DocFormat.PDF.name) return
        val localFile = File(doc.filePath)
        if (!localFile.exists() || localFile.length() == 0L) return

        val token = driveAccessToken
        if (token.isNullOrBlank()) {
            pendingDriveUploadDocIds.add(docId)
            if (showSuccessToast) {
                emitMessage("Saved locally — reconnect Google Drive to sync across devices")
            }
            return
        }

        val uploadRes = GoogleDriveEngine.uploadPdfUpdateToDrive(
            accessToken = token,
            driveFileId = doc.driveFileId,
            localPdfFile = localFile
        )
        uploadRes.onSuccess { newModifiedTime ->
            pendingDriveUploadDocIds.remove(docId)
            val resolvedModTime = newModifiedTime.ifBlank { doc.driveModifiedTime }
            repository.updateDriveSyncMeta(
                docId = docId,
                driveFileId = doc.driveFileId,
                modifiedTime = resolvedModTime,
                fileSizeBytes = localFile.length()
            )
            // Record which annotation UIDs are now baked into the Drive PDF binary
            val bakedUids = repository.getAnnotationsSnapshot(docId).map { annotationSyncUid(it) }.toSet()
            bakedPdfMetaByDriveId[doc.driveFileId] = resolvedModTime to bakedUids
            pushFastSidecarForDoc(docId)
            _docThumbnails.update { it - docId }
            if (_readerState.value.activeDocId == docId) {
                _readerState.update { it.copy(driveSyncBadgeText = "Synced") }
            }
            if (showSuccessToast) {
                emitMessage("Saved & synced to Google Drive")
            }
        }.onFailure { err ->
            pendingDriveUploadDocIds.add(docId)
            val msg = err.localizedMessage.orEmpty()
            if (msg.contains("expired", ignoreCase = true) || msg.contains("Reconnect", ignoreCase = true)) {
                driveAccessToken = null
                _driveState.update { it.copy(isConnected = false, errorMessage = msg) }
                if (showSuccessToast) emitMessage(msg)
            } else if (showSuccessToast) {
                emitMessage("Saved locally — will sync to Google Drive when online")
            }
        }
    }

    private suspend fun pullLatestFromDriveIfNewer(
        docId: Long,
        knownRemoteModifiedTime: String? = null
    ): Boolean {
        val doc = repository.getDocumentById(docId) ?: return false
        if (doc.driveFileId.isBlank() || doc.format != DocFormat.PDF.name) return false
        val token = driveAccessToken ?: return false

        // If this device has pending local edits waiting for upload, push them instead of overwriting
        if (docId in pendingDriveUploadDocIds) {
            uploadSavedDocumentToDrive(docId, showSuccessToast = true)
            return false
        }

        val remoteModTime = if (!knownRemoteModifiedTime.isNullOrBlank()) {
            knownRemoteModifiedTime
        } else {
            GoogleDriveEngine.fetchDriveFileModifiedTime(token, doc.driveFileId).getOrElse { err ->
                val msg = err.localizedMessage.orEmpty()
                if (msg.contains("expired", ignoreCase = true)) {
                    driveAccessToken = null
                    _driveState.update { it.copy(isConnected = false) }
                }
                return false
            }
        }

        if (remoteModTime.isBlank()) return false
        val isRemoteNewer = remoteModTime != doc.driveModifiedTime &&
            (doc.driveModifiedTime.isBlank() || remoteModTime > doc.driveModifiedTime)
        if (!isRemoteNewer) return false

        val localFile = File(doc.filePath)
        val pullRes = GoogleDriveEngine.downloadDriveFileOverwrite(token, doc.driveFileId, localFile)
        if (pullRes.isFailure) return false

        // Newly pulled Drive PDF already contains baked highlights/edits from the other device:
        // remove old original backup and clear stale local overlays so nothing is double-drawn.
        runCatching { PdfCoreEngine.getOriginalBackupFile(appContext, doc.id).delete() }
        repository.clearAnnotationsForDocument(doc.id)
        wordBoxCache.keys.removeAll { it.first == doc.id }
        markupWordBoxCache.keys.removeAll { it.first == doc.id }
        _docThumbnails.update { it - doc.id }

        val newPageCount = kotlin.math.max(1, PdfCoreEngine.getPdfPageCount(localFile))
        repository.updateDrivePulledDocument(
            docId = doc.id,
            driveFileId = doc.driveFileId,
            modifiedTime = remoteModTime,
            fileSizeBytes = localFile.length(),
            pageCount = newPageCount
        )

        if (_readerState.value.activeDocId == doc.id) {
            val refreshed = repository.getDocumentById(doc.id)
            if (refreshed != null) {
                val safePage = refreshed.currentPage.coerceIn(0, (newPageCount - 1).coerceAtLeast(0))
                loadPageForActiveDocument(refreshed, safePage, clearCache = true)
                emitMessage("Synced latest highlights from Google Drive")
            }
        }
        return true
    }

    fun setEditorTool(tool: EditorToolMode) {
        _readerState.update { cur ->
            val currentAlpha = (cur.activeColorArgb ushr 24) and 0xFFL
            val smartColor = when (tool) {
                EditorToolMode.HIGHLIGHT -> {
                    if (currentAlpha == 0xFFL && cur.activeColorArgb != 0xFFFFD600L) 0xFFFFD600L else cur.activeColorArgb
                }
                EditorToolMode.UNDERLINE -> {
                    if (cur.activeColorArgb == 0xFFFFD600L || cur.activeColorArgb == 0xCCFFCA00L || cur.activeColorArgb == 0x88FDE047L) 0xFF008A45L else cur.activeColorArgb
                }
                EditorToolMode.STRIKETHROUGH -> {
                    if (cur.activeColorArgb == 0xFFFFD600L || cur.activeColorArgb == 0xCCFFCA00L || cur.activeColorArgb == 0x88FDE047L) 0xFFE61919L else cur.activeColorArgb
                }
                EditorToolMode.FREEHAND, EditorToolMode.SHAPE_BOX, EditorToolMode.SHAPE_CIRCLE, EditorToolMode.SHAPE_ARROW -> {
                    if (currentAlpha < 0xC0L) 0xFFE61919L else cur.activeColorArgb
                }
                else -> cur.activeColorArgb
            }
            cur.copy(
                activeTool = tool,
                activeColorArgb = smartColor,
                selectedWordBox = if (tool != EditorToolMode.NONE) null else cur.selectedWordBox,
                selectedWordPageIndex = if (tool != EditorToolMode.NONE) null else cur.selectedWordPageIndex,
                selectedPageWords = if (tool != EditorToolMode.NONE) emptyList() else cur.selectedPageWords,
                selectedWordStartIndex = if (tool != EditorToolMode.NONE) null else cur.selectedWordStartIndex,
                selectedWordEndIndex = if (tool != EditorToolMode.NONE) null else cur.selectedWordEndIndex,
                showWordActionMenu = if (tool != EditorToolMode.NONE) false else cur.showWordActionMenu
            )
        }
        if (tool != EditorToolMode.NONE) {
            _wordLookup.value = null
        }
    }

    fun setEditorColor(colorArgb: Long) {
        _readerState.update { it.copy(activeColorArgb = colorArgb) }
    }

    fun setStrokeWidth(widthPx: Float) {
        _readerState.update { it.copy(activeStrokeWidth = widthPx.coerceIn(2f, 22f)) }
    }

    fun toggleSnapToShape() {
        _readerState.update { it.copy(snapToShapeEnabled = !it.snapToShapeEnabled) }
    }

    // --- Annotations & Bookmarks ---

    fun addAnnotation(
        type: AnnotationType,
        xNorm: Float,
        yNorm: Float,
        widthNorm: Float,
        heightNorm: Float,
        strokePointsJson: String = "",
        textContent: String = "",
        extraPathOrLabel: String = "",
        pageIndex: Int = -1,
        overrideColorArgb: Long? = null
    ) {
        viewModelScope.launch {
            try {
                val docId = _readerState.value.activeDocId ?: return@launch
                val doc = repository.getDocumentById(docId) ?: return@launch
                val targetPage = if (pageIndex >= 0) pageIndex else doc.currentPage
                repository.insertAnnotation(
                    AnnotationEntity(
                        documentId = docId,
                        pageIndex = targetPage,
                        type = type.name,
                        colorArgb = overrideColorArgb ?: _readerState.value.activeColorArgb,
                        xNorm = xNorm.coerceIn(0f, 0.96f),
                        yNorm = yNorm.coerceIn(0f, 0.96f),
                        widthNorm = widthNorm.coerceIn(0.03f, 0.96f),
                        heightNorm = heightNorm.coerceIn(0.018f, 0.92f),
                        strokePointsJson = strokePointsJson,
                        textContent = textContent,
                        extraPathOrLabel = extraPathOrLabel
                    )
                )
                if (type in setOf(AnnotationType.HIGHLIGHT, AnnotationType.UNDERLINE, AnnotationType.STRIKETHROUGH, AnnotationType.STICKY_NOTE)) {
                    scheduleAutoSaveActivePdf(docId)
                }
            } catch (_: Throwable) {
                emitMessage("Could not save annotation.")
            }
        }
    }

    fun updateAnnotation(annotation: AnnotationEntity) {
        viewModelScope.launch {
            try {
                repository.updateAnnotation(
                    annotation.copy(
                        xNorm = annotation.xNorm.coerceIn(0f, 0.96f),
                        yNorm = annotation.yNorm.coerceIn(0f, 0.96f),
                        widthNorm = annotation.widthNorm.coerceIn(0.03f, 0.96f),
                        heightNorm = annotation.heightNorm.coerceIn(0.018f, 0.92f)
                    )
                )
            } catch (_: Throwable) {
                // Ignore transient DB update failure
            }
        }
    }

    fun ensurePageWordBoxes(pageIndex: Int) {
        if (pageIndex < 0) return
        val docId = _readerState.value.activeDocId ?: return
        val key = docId to pageIndex
        val cached = markupWordBoxCache[key]
        if (cached != null) {
            if (_readerState.value.pageWordBoxesByPage[pageIndex] == null) {
                _readerState.update { it.copy(pageWordBoxesByPage = it.pageWordBoxesByPage + (pageIndex to cached)) }
            }
            return
        }
        if (!detectingMarkupWordsKeys.add(key)) return
        viewModelScope.launch {
            try {
                val doc = repository.getDocumentById(docId) ?: return@launch
                if (pageIndex >= doc.pageCount) return@launch
                val existingBmp = _readerState.value.pageBitmaps[pageIndex]
                    ?: if (pageIndex == doc.currentPage) _readerState.value.currentPageBitmap else null
                val bmp = existingBmp ?: PdfCoreEngine.renderPdfPage(
                    file = PdfCoreEngine.getCleanSourcePdfFile(appContext, doc),
                    pageIndex = pageIndex,
                    targetWidthPx = 1100
                ) ?: return@launch
                val boxes = PdfCoreEngine.detectWordBoundingBoxes(bmp, includeAllTokens = true)
                markupWordBoxCache[key] = boxes
                if (_readerState.value.activeDocId == docId) {
                    _readerState.update { rs ->
                        rs.copy(pageWordBoxesByPage = rs.pageWordBoxesByPage + (pageIndex to boxes))
                    }
                }
            } finally {
                detectingMarkupWordsKeys.remove(key)
            }
        }
    }

    /**
     * Automatically snaps Highlight / Underline / Strikethrough gestures to exact text words & lines
     * using on-device OCR — works seamlessly on BOTH digital PDFs AND non-OCR scanned PDFs!
     */
    fun addTextMarkupFromGesture(
        type: AnnotationType,
        pageIndex: Int,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        isSingleTap: Boolean
    ) {
        viewModelScope.launch {
            val docId = _readerState.value.activeDocId ?: return@launch
            val doc = repository.getDocumentById(docId) ?: return@launch
            val targetPage = if (pageIndex >= 0) pageIndex else doc.currentPage
            val key = docId to targetPage

            var words = markupWordBoxCache[key]
            if (words.isNullOrEmpty()) {
                val bmp = _readerState.value.pageBitmaps[targetPage]
                    ?: if (targetPage == doc.currentPage) _readerState.value.currentPageBitmap else null
                    ?: PdfCoreEngine.renderPdfPage(PdfCoreEngine.getCleanSourcePdfFile(appContext, doc), targetPage, targetWidthPx = 1100)
                if (bmp != null) {
                    words = PdfCoreEngine.detectWordBoundingBoxes(bmp, includeAllTokens = true)
                    markupWordBoxCache[key] = words
                    if (_readerState.value.activeDocId == docId) {
                        _readerState.update { rs ->
                            rs.copy(pageWordBoxesByPage = rs.pageWordBoxesByPage + (targetPage to words))
                        }
                    }
                }
            }

            val lineRects = PdfCoreEngine.resolveTextMarkupLineRects(
                words = words.orEmpty(),
                startX = startX,
                startY = startY,
                endX = endX,
                endY = endY,
                isSingleTap = isSingleTap
            )
            if (lineRects.isEmpty()) return@launch
            val color = _readerState.value.activeColorArgb
            val groupTag = "grp:${System.currentTimeMillis()}"
            lineRects.forEach { box ->
                val wNorm = (box.rightNorm - box.leftNorm).coerceIn(0.012f, 0.98f)
                val hNorm = (box.bottomNorm - box.topNorm).coerceIn(0.010f, 0.16f)
                repository.insertAnnotation(
                    AnnotationEntity(
                        documentId = docId,
                        pageIndex = targetPage,
                        type = type.name,
                        colorArgb = color,
                        xNorm = box.leftNorm.coerceIn(0f, 0.98f),
                        yNorm = box.topNorm.coerceIn(0f, 0.98f),
                        widthNorm = wNorm,
                        heightNorm = hNorm,
                        textContent = box.word,
                        extraPathOrLabel = groupTag
                    )
                )
            }
            // Highlight, Underline, and Strikethrough auto-save directly into the PDF file!
            scheduleAutoSaveActivePdf(docId)
        }
    }

    /**
     * Direct inline PDF text edit: auto-recognizes the exact PDF line, embedded font, size, paper bg,
     * and ink color, creates the editable block directly on the PDF page (zero layout shift, zero dialog),
     * and returns its ID so the user types directly on the PDF.
     */
    fun createInlineTextEditAt(
        pageIndex: Int,
        xNorm: Float,
        yNorm: Float,
        targetType: AnnotationType,
        onCreated: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val docId = _readerState.value.activeDocId ?: return@launch
            val doc = repository.getDocumentById(docId) ?: return@launch
            val targetPage = if (pageIndex >= 0) pageIndex else doc.currentPage
            val bmp = _readerState.value.pageBitmaps[targetPage]
                ?: if (targetPage == doc.currentPage) _readerState.value.currentPageBitmap else null
            val pdfFile = File(doc.filePath)
            val isEdit = targetType == AnnotationType.EDIT_TEXT

            val sampled = if (bmp != null) {
                kotlinx.coroutines.withTimeoutOrNull(2200L) {
                    PdfCoreEngine.samplePdfTextTarget(
                        bitmap = bmp,
                        xNorm = xNorm,
                        yNorm = yNorm,
                        context = appContext,
                        pdfFile = pdfFile
                    )
                }
            } else null

            val recognized = sampled?.recognizedFont
            val matchedFontId = recognized?.matchedSpec?.id ?: "SERIF"
            val detectedLabel = recognized?.rawPdfFontName.orEmpty()
            val styleMeta = PdfTextStyleMeta(
                fontFamily = matchedFontId,
                fontSizeSp = if (targetType == AnnotationType.FORM_FIELD) {
                    (8.5f + _readerState.value.activeStrokeWidth * 1.15f).coerceIn(10f, 22f)
                } else {
                    sampled?.estimatedFontSizeSp ?: 12f
                },
                isBold = recognized?.isBold ?: false,
                isItalic = recognized?.isItalic ?: false,
                coverBackground = isEdit && (sampled?.matchedExistingLine == true),
                bgColorArgb = sampled?.bgColorArgb ?: android.graphics.Color.WHITE,
                detectedFontName = detectedLabel
            )
            val x = if (isEdit && sampled != null) sampled.xNorm else xNorm.coerceIn(0.02f, 0.72f)
            val y = if (isEdit && sampled != null) sampled.yNorm else (yNorm - 0.014f).coerceIn(0.02f, 0.93f)
            val w = if (isEdit && sampled != null) sampled.widthNorm.coerceIn(0.16f, 0.94f) else 0.44f
            val h = if (isEdit && sampled != null) sampled.heightNorm.coerceIn(0.024f, 0.16f) else 0.038f
            val inkColor = when {
                targetType == AnnotationType.FORM_FIELD ->
                    (_readerState.value.activeColorArgb or 0xFF000000L)
                sampled != null ->
                    sampled.inkColorArgb.toLong() or 0xFF000000L
                else -> 0xFF18181BL
            }

            val newId = repository.insertAnnotation(
                AnnotationEntity(
                    documentId = docId,
                    pageIndex = targetPage,
                    type = targetType.name,
                    colorArgb = inkColor,
                    xNorm = x.coerceIn(0f, 0.96f),
                    yNorm = y.coerceIn(0f, 0.96f),
                    widthNorm = w.coerceIn(0.06f, 0.96f),
                    heightNorm = h.coerceIn(0.020f, 0.50f),
                    textContent = if (isEdit) sampled?.existingText.orEmpty() else "",
                    extraPathOrLabel = styleMeta.toJson()
                )
            )
            onCreated(newId)
        }
    }

    fun downloadPdfFont(fontId: String) {
        viewModelScope.launch {
            val result = PdfFontManager.downloadFont(appContext, fontId)
            result.onSuccess { spec ->
                emitMessage("${spec.displayName} downloaded and ready.")
            }.onFailure { err ->
                emitMessage("Could not download font: ${err.localizedMessage ?: "check internet"}")
            }
        }
    }

    fun sampleTextEditTarget(
        pageIndex: Int,
        xNorm: Float,
        yNorm: Float,
        detectExistingText: Boolean = true,
        onResult: (SampledPdfEditTarget) -> Unit
    ) {
        viewModelScope.launch {
            val rs = _readerState.value
            val doc = rs.activeDocId?.let { repository.getDocumentById(it) }
            val bmp = rs.pageBitmaps[pageIndex] ?: rs.currentPageBitmap
            val fallback = SampledPdfEditTarget(
                xNorm = xNorm.coerceIn(0.02f, 0.72f),
                yNorm = (yNorm - 0.015f).coerceIn(0.02f, 0.92f),
                widthNorm = 0.44f,
                heightNorm = 0.04f,
                existingText = "",
                estimatedFontSizeSp = 12f,
                bgColorArgb = android.graphics.Color.WHITE,
                inkColorArgb = android.graphics.Color.parseColor("#18181B"),
                matchedExistingLine = false
            )
            if (bmp != null && detectExistingText) {
                val sampled = kotlinx.coroutines.withTimeoutOrNull(2200L) {
                    PdfCoreEngine.samplePdfTextTarget(
                        bitmap = bmp,
                        xNorm = xNorm,
                        yNorm = yNorm,
                        context = appContext,
                        pdfFile = doc?.filePath?.let { File(it) }
                    )
                } ?: fallback
                onResult(sampled)
            } else {
                onResult(fallback)
            }
        }
    }

    fun insertImageAnnotationFromUri(
        uri: Uri,
        pageIndex: Int = -1,
        xNorm: Float = 0.22f,
        yNorm: Float = 0.28f
    ) {
        viewModelScope.launch {
            val savedFile = withContext(Dispatchers.IO) {
                val dest = File(appContext.filesDir, "img_ann_${System.currentTimeMillis()}.jpg")
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                dest
            }
            val wNorm = 0.42f
            val hNorm = 0.24f
            addAnnotation(
                type = AnnotationType.IMAGE,
                xNorm = (xNorm - wNorm / 2f).coerceIn(0.03f, 1f - wNorm - 0.02f),
                yNorm = (yNorm - hNorm / 2f).coerceIn(0.03f, 1f - hNorm - 0.02f),
                widthNorm = wNorm,
                heightNorm = hNorm,
                extraPathOrLabel = savedFile.absolutePath,
                pageIndex = pageIndex
            )
            emitMessage("Photo added — tap it to drag, resize, or delete.")
        }
    }

    fun insertSignatureImageFromUri(
        uri: Uri,
        pageIndex: Int = -1,
        xNorm: Float = 0.35f,
        yNorm: Float = 0.65f
    ) {
        viewModelScope.launch {
            _isToolBusy.value = true
            try {
                val pngFile = PdfCoreEngine.createTransparentSignaturePng(appContext, uri)
                if (pngFile != null) {
                    val wNorm = 0.36f
                    val hNorm = 0.13f
                    addAnnotation(
                        type = AnnotationType.SIGNATURE,
                        xNorm = (xNorm - wNorm / 2f).coerceIn(0.03f, 1f - wNorm - 0.02f),
                        yNorm = (yNorm - hNorm / 2f).coerceIn(0.03f, 1f - hNorm - 0.02f),
                        widthNorm = wNorm,
                        heightNorm = hNorm,
                        textContent = "Image Signature",
                        extraPathOrLabel = pngFile.absolutePath,
                        pageIndex = pageIndex
                    )
                    emitMessage("Transparent signature placed — drag or resize anytime!")
                } else {
                    emitMessage("Could not read signature image.")
                }
            } finally {
                _isToolBusy.value = false
            }
        }
    }

    fun deleteAnnotation(id: Long) {
        viewModelScope.launch {
            val target = activeAnnotations.value.firstOrNull { it.id == id }
            repository.deleteAnnotationById(id)
            val docId = _readerState.value.activeDocId
            if (docId != null && target != null && target.type in setOf(
                    AnnotationType.HIGHLIGHT.name,
                    AnnotationType.UNDERLINE.name,
                    AnnotationType.STRIKETHROUGH.name
                )
            ) {
                scheduleAutoSaveActivePdf(docId)
            }
        }
    }

    fun undoLastAnnotation() {
        viewModelScope.launch {
            val all = activeAnnotations.value
            val last = all.maxByOrNull { it.createdAt } ?: return@launch
            if (last.extraPathOrLabel.startsWith("grp:")) {
                val grp = last.extraPathOrLabel
                all.filter { it.extraPathOrLabel == grp }.forEach {
                    repository.deleteAnnotationById(it.id)
                }
            } else {
                repository.deleteAnnotationById(last.id)
            }
            val docId = _readerState.value.activeDocId
            if (docId != null && (_readerState.value.activeToolSection == ReaderToolSection.HIGHLIGHT ||
                    last.type in setOf(AnnotationType.HIGHLIGHT.name, AnnotationType.UNDERLINE.name, AnnotationType.STRIKETHROUGH.name))
            ) {
                scheduleAutoSaveActivePdf(docId)
            }
        }
    }

    fun eraseNearPoint(xNorm: Float, yNorm: Float, pageIndex: Int = -1) {
        viewModelScope.launch {
            val docId = _readerState.value.activeDocId ?: return@launch
            val doc = repository.getDocumentById(docId) ?: return@launch
            val targetPage = if (pageIndex >= 0) pageIndex else doc.currentPage
            val pageAnns = activeAnnotations.value.filter { it.pageIndex == targetPage }
            val hit = pageAnns.lastOrNull { ann ->
                xNorm in (ann.xNorm - 0.05f)..(ann.xNorm + ann.widthNorm + 0.05f) &&
                    yNorm in (ann.yNorm - 0.05f)..(ann.yNorm + ann.heightNorm + 0.05f)
            }
            if (hit != null) {
                repository.deleteAnnotationById(hit.id)
                if (hit.type in setOf(
                        AnnotationType.HIGHLIGHT.name,
                        AnnotationType.UNDERLINE.name,
                        AnnotationType.STRIKETHROUGH.name
                    )
                ) {
                    scheduleAutoSaveActivePdf(docId)
                }
                emitMessage("Erased ${hit.type.lowercase().replace('_', ' ')}")
            }
        }
    }

    fun runSmartRedactOnActivePage(customKeyword: String = "") {
        viewModelScope.launch {
            val docId = _readerState.value.activeDocId ?: return@launch
            val doc = repository.getDocumentById(docId) ?: return@launch
            val pageIdx = doc.currentPage
            val bmp = _readerState.value.pageBitmaps[pageIdx]
                ?: _readerState.value.currentPageBitmap
                ?: renderPageWithSettings(PdfCoreEngine.getCleanSourcePdfFile(appContext, doc), pageIdx, 1080)
            if (bmp == null) {
                emitMessage("No PDF page loaded for Smart Redact.")
                return@launch
            }
            _isToolBusy.value = true
            try {
                val hits = PdfCoreEngine.detectSensitivePiiBoxes(bmp, customKeyword)
                if (hits.isEmpty()) {
                    emitMessage("Smart Redact found no emails, phones, IDs, or matching terms on page ${pageIdx + 1}.")
                } else {
                    hits.forEach { box ->
                        repository.insertAnnotation(
                            AnnotationEntity(
                                documentId = docId,
                                pageIndex = pageIdx,
                                type = AnnotationType.REDACTION.name,
                                colorArgb = 0xFF000000L,
                                xNorm = (box.leftNorm - 0.005f).coerceIn(0f, 0.96f),
                                yNorm = (box.topNorm - 0.003f).coerceIn(0f, 0.96f),
                                widthNorm = (box.rightNorm - box.leftNorm + 0.01f).coerceIn(0.03f, 0.96f),
                                heightNorm = (box.bottomNorm - box.topNorm + 0.006f).coerceIn(0.018f, 0.2f),
                                textContent = "Smart Redacted"
                            )
                        )
                    }
                    emitMessage("Smart Redact masked ${hits.size} sensitive item(s) on page ${pageIdx + 1}. Tap Save PDF to burn permanently.")
                }
            } finally {
                _isToolBusy.value = false
            }
        }
    }

    fun addBookmark(label: String) {
        viewModelScope.launch {
            val docId = _readerState.value.activeDocId ?: return@launch
            val doc = repository.getDocumentById(docId) ?: return@launch
            repository.insertBookmark(
                BookmarkEntity(
                    documentId = docId,
                    pageIndex = doc.currentPage,
                    label = label.ifBlank { "Page ${doc.currentPage + 1}" }
                )
            )
            emitMessage("Bookmark saved for Page ${doc.currentPage + 1}")
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { repository.deleteBookmark(id) }
    }

    // --- Voice Notes on Pages ---

    fun toggleVoiceNoteRecording() {
        val rs = _readerState.value
        val docId = rs.activeDocId ?: return
        if (rs.isRecordingVoiceNote) {
            val recorded = voiceNoteRecorder.stopRecording()
            _readerState.update { it.copy(isRecordingVoiceNote = false) }
            if (recorded != null) {
                val (file, durSec) = recorded
                viewModelScope.launch {
                    val doc = repository.getDocumentById(docId) ?: return@launch
                    repository.insertVoiceNote(
                        VoiceNoteEntity(
                            documentId = docId,
                            pageIndex = doc.currentPage,
                            title = "Voice Note p.${doc.currentPage + 1}",
                            audioFilePath = file.absolutePath,
                            durationSec = durSec
                        )
                    )
                    emitMessage("Voice note saved (${durSec}s)")
                }
            }
        } else {
            val file = File(PdfCoreEngine.getVoiceNotesDir(appContext), "vn_${docId}_${System.currentTimeMillis()}.m4a")
            val started = voiceNoteRecorder.startRecording(file)
            if (started) {
                _readerState.update { it.copy(isRecordingVoiceNote = true) }
                emitMessage("Recording voice note… Tap again to save.")
            } else {
                emitMessage("Unable to start microphone recording.")
            }
        }
    }

    fun playOrStopVoiceNote(note: VoiceNoteEntity) {
        if (_readerState.value.playingVoiceNoteId == note.id) {
            voiceNoteRecorder.stopPlayback()
            _readerState.update { it.copy(playingVoiceNoteId = null) }
        } else {
            _readerState.update { it.copy(playingVoiceNoteId = note.id) }
            voiceNoteRecorder.playAudio(note.audioFilePath) {
                _readerState.update { it.copy(playingVoiceNoteId = null) }
            }
        }
    }

    fun deleteVoiceNote(note: VoiceNoteEntity) {
        viewModelScope.launch {
            File(note.audioFilePath).delete()
            repository.deleteVoiceNote(note.id)
        }
    }

    // --- Dictionary & Vocabulary (Optional Auto-Add via Settings + 1-Tap Save) ---

    fun lookupTappedWord(rawWord: String) {
        val cleaned = rawWord.trim().replace(Regex("[^a-zA-Z'-]"), "").trim('\'', '-')
        if (cleaned.length < 2) return
        val lang = settings.value.language
        val autoAdd = settings.value.autoAddVocabOnTap
        val alreadyExists = allVocabWords.value.any { it.normalizedWord.equals(cleaned, ignoreCase = true) }
        val offline = OfflineDictionary.lookup(cleaned)
        val displayWord = offline?.word ?: cleaned.replaceFirstChar { it.uppercase() }

        if (offline != null) {
            val translated = offline.meaningFor(lang)
            _wordLookup.value = WordLookupState(
                word = offline.word,
                partOfSpeech = offline.partOfSpeech,
                englishMeaning = offline.englishMeaning,
                translatedMeaning = translated,
                isSavedInVocabulary = alreadyExists || autoAdd,
                isLoading = false
            )
            if (autoAdd) {
                viewModelScope.launch {
                    val inserted = repository.saveVocabWordUnique(
                        VocabWordEntity(
                            word = offline.word,
                            normalizedWord = offline.word.lowercase(),
                            partOfSpeech = offline.partOfSpeech,
                            englishMeaning = offline.englishMeaning,
                            translatedMeaning = translated,
                            languageCode = lang.code,
                            exampleSentence = "",
                            topicTag = "",
                            sourceDocumentTitle = ""
                        )
                    )
                    if (inserted) WordOfTheDayWidgetReceiver.triggerUpdate(appContext)
                    _wordLookup.update { cur ->
                        if (cur?.word.equals(offline.word, ignoreCase = true)) {
                            cur?.copy(isSavedInVocabulary = true)
                        } else cur
                    }
                }
            }
            return
        }

        _wordLookup.value = WordLookupState(
            word = displayWord,
            partOfSpeech = "Word",
            englishMeaning = "Looking up online…",
            translatedMeaning = "…",
            isSavedInVocabulary = alreadyExists,
            isLoading = true
        )
        viewModelScope.launch {
            val contextSnippet = _readerState.value.currentPageText.take(350)
            val resolved = resolveWordMeaningOnline(cleaned, contextSnippet, lang)
            if (resolved != null) {
                var saved = allVocabWords.value.any { it.normalizedWord.equals(resolved.word, ignoreCase = true) }
                if (autoAdd) {
                    val inserted = repository.saveVocabWordUnique(
                        VocabWordEntity(
                            word = resolved.word,
                            normalizedWord = resolved.word.lowercase(),
                            partOfSpeech = resolved.partOfSpeech,
                            englishMeaning = resolved.englishMeaning,
                            translatedMeaning = resolved.translatedMeaning,
                            languageCode = lang.code,
                            exampleSentence = resolved.exampleSentence,
                            topicTag = "",
                            sourceDocumentTitle = ""
                        )
                    )
                    if (inserted) WordOfTheDayWidgetReceiver.triggerUpdate(appContext)
                    saved = true
                }
                _wordLookup.value = resolved.copy(isSavedInVocabulary = saved, isLoading = false)
            } else {
                _wordLookup.value = WordLookupState(
                    word = displayWord,
                    partOfSpeech = "Word",
                    englishMeaning = "Connect to the internet and tap again to look up.",
                    translatedMeaning = "—",
                    isSavedInVocabulary = alreadyExists,
                    isLoading = false
                )
            }
        }
    }

    private suspend fun resolveWordMeaningOnline(
        cleanedWord: String,
        @Suppress("UNUSED_PARAMETER") contextSnippet: String,
        lang: SupportedLanguage
    ): WordLookupState? {
        val displayWord = cleanedWord.replaceFirstChar { it.uppercase() }
        // 1. Fast real internet dictionary API (Free Dictionary + Google Dictionary translation)
        val internetRes = try {
            OnlineDictionaryEngine.lookupOnline(cleanedWord, lang)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

        val finalEnglish = internetRes?.englishMeaning?.takeIf { it.isNotBlank() } ?: ""
        var finalTranslated = internetRes?.translatedMeaning?.takeIf {
            it.isNotBlank() && !it.equals(cleanedWord, ignoreCase = true)
        } ?: ""

        // 2. Fallback to Google ML Kit on-device translator for target language meaning (strictly validated)
        if (finalTranslated.isBlank() && lang != SupportedLanguage.ENGLISH) {
            val offlineRaw = try {
                OnDeviceTranslator.translateText(cleanedWord, lang)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ""
            }
            if (OnlineDictionaryEngine.isCleanTargetTranslation(offlineRaw, cleanedWord, lang)) {
                finalTranslated = offlineRaw.trim()
            }
        }

        if (finalEnglish.isBlank() && finalTranslated.isBlank()) {
            return null
        }

        val pos = internetRes?.partOfSpeech?.takeIf { it.isNotBlank() } ?: "Word"

        return WordLookupState(
            word = internetRes?.word ?: displayWord,
            partOfSpeech = pos,
            englishMeaning = finalEnglish.ifBlank { finalTranslated },
            translatedMeaning = finalTranslated.ifBlank { finalEnglish },
            exampleSentence = internetRes?.exampleSentence.orEmpty()
        )
    }

    fun lookupWordOnlineForVocab(rawQuery: String) {
        val cleaned = rawQuery.trim().replace(Regex("[^a-zA-Z'-]"), "").trim('\'', '-')
        if (cleaned.length < 2) return
        val lang = settings.value.language
        val displayWord = cleaned.replaceFirstChar { it.uppercase() }
        val alreadyExists = allVocabWords.value.any { it.normalizedWord.equals(cleaned, ignoreCase = true) }
        _vocabOnlineLookup.value = WordLookupState(
            word = displayWord,
            partOfSpeech = "Word",
            englishMeaning = "Looking up online…",
            translatedMeaning = "…",
            isSavedInVocabulary = alreadyExists,
            isLoading = true
        )
        viewModelScope.launch {
            val resolved = resolveWordMeaningOnline(cleaned, "", lang)
            if (resolved != null) {
                val exists = allVocabWords.value.any { it.normalizedWord.equals(resolved.word, ignoreCase = true) }
                _vocabOnlineLookup.value = resolved.copy(isSavedInVocabulary = exists, isLoading = false)
            } else {
                _vocabOnlineLookup.value = WordLookupState(
                    word = displayWord,
                    partOfSpeech = "Word",
                    englishMeaning = "Could not find online meaning. Check internet connection.",
                    translatedMeaning = "—",
                    isSavedInVocabulary = alreadyExists,
                    isLoading = false
                )
            }
        }
    }

    fun clearVocabOnlineLookup() {
        _vocabOnlineLookup.value = null
    }

    fun refreshVocabWordOnline(word: VocabWordEntity) {
        viewModelScope.launch {
            val lang = SupportedLanguage.fromCode(word.languageCode)
            val resolved = resolveWordMeaningOnline(word.word, "", lang)
            if (resolved != null) {
                repository.updateVocabWord(
                    word.copy(
                        partOfSpeech = resolved.partOfSpeech,
                        englishMeaning = resolved.englishMeaning,
                        translatedMeaning = resolved.translatedMeaning,
                        exampleSentence = resolved.exampleSentence.ifBlank { word.exampleSentence }
                    )
                )
                WordOfTheDayWidgetReceiver.triggerUpdate(appContext)
                emitMessage("Updated \"${word.word}\" online")
            } else {
                emitMessage("Internet lookup unavailable right now.")
            }
        }
    }

    fun saveCurrentWordLookup() {
        val lookup = _wordLookup.value ?: return
        viewModelScope.launch {
            val inserted = repository.saveVocabWordUnique(
                VocabWordEntity(
                    word = lookup.word.trim(),
                    normalizedWord = lookup.word.trim().lowercase(),
                    partOfSpeech = lookup.partOfSpeech,
                    englishMeaning = lookup.englishMeaning,
                    translatedMeaning = lookup.translatedMeaning,
                    languageCode = settings.value.language.code,
                    exampleSentence = "",
                    topicTag = "",
                    sourceDocumentTitle = ""
                )
            )
            if (inserted) {
                WordOfTheDayWidgetReceiver.triggerUpdate(appContext)
                emitMessage("Saved \"${lookup.word}\" to Vocabulary")
            }
            _wordLookup.update { cur ->
                if (cur?.word.equals(lookup.word, ignoreCase = true)) {
                    cur?.copy(isSavedInVocabulary = true)
                } else cur
            }
        }
    }

    fun dismissWordLookup() {
        _wordLookup.value = null
        _readerState.update {
            it.copy(
                selectedWordBox = null,
                selectedWordPageIndex = null,
                selectedPageWords = emptyList(),
                selectedWordStartIndex = null,
                selectedWordEndIndex = null,
                showWordActionMenu = false
            )
        }
    }

    fun saveWordToVault(
        word: String,
        partOfSpeech: String,
        englishMeaning: String,
        translatedMeaning: String,
        topicTag: String,
        exampleSentence: String = ""
    ) {
        viewModelScope.launch {
            val docId = _readerState.value.activeDocId
            val docTitle = docId?.let { repository.getDocumentById(it)?.title } ?: "Library"
            val inserted = repository.saveVocabWordUnique(
                VocabWordEntity(
                    word = word.trim(),
                    normalizedWord = word.trim().lowercase(),
                    partOfSpeech = partOfSpeech,
                    englishMeaning = englishMeaning,
                    translatedMeaning = translatedMeaning,
                    languageCode = settings.value.language.code,
                    exampleSentence = exampleSentence,
                    topicTag = topicTag.ifBlank { "General" },
                    sourceDocumentId = docId,
                    sourceDocumentTitle = docTitle
                )
            )
            if (inserted) {
                WordOfTheDayWidgetReceiver.triggerUpdate(appContext)
                emitMessage("Saved \"$word\" to Vocabulary!")
            } else {
                emitMessage("\"$word\" is already in your Vocabulary (duplicate prevented).")
            }
        }
    }

    fun reviewVocabSpacedRepetition(word: VocabWordEntity, quality: Int) {
        // SM-2 style interval progression: 0 = Again (10 min), 1 = Good (1–3 days), 2 = Easy (5–14 days)
        viewModelScope.launch {
            val newLevel = when (quality) {
                0 -> 0
                1 -> (word.masteryLevel + 1).coerceAtMost(5)
                else -> (word.masteryLevel + 2).coerceAtMost(6)
            }
            val delayHours = when (newLevel) {
                0 -> 0L
                1 -> 24L
                2 -> 72L
                3 -> 168L
                4 -> 336L
                else -> 720L
            }
            repository.updateVocabWord(
                word.copy(
                    masteryLevel = newLevel,
                    nextReviewAt = System.currentTimeMillis() + delayHours * 3_600_000L
                )
            )
        }
    }

    fun deleteVocabWord(id: Long) {
        viewModelScope.launch {
            repository.deleteVocabWord(id)
            WordOfTheDayWidgetReceiver.triggerUpdate(appContext)
        }
    }

    fun ensureActiveDocumentSelected(): Boolean {
        if (_readerState.value.activeDocId != null) return true
        val firstDoc = allDocuments.value.firstOrNull { !it.isPasswordLocked } ?: return false
        _activeDocIdFlow.value = firstDoc.id
        _readerState.update { rs ->
            val tabs = if (firstDoc.id in rs.openTabIds) rs.openTabIds else rs.openTabIds + firstDoc.id
            rs.copy(openTabIds = tabs, activeDocId = firstDoc.id)
        }
        return true
    }

    // --- Audiobook & TTS ---

    fun startAudiobookForActivePage() {
        viewModelScope.launch {
            val docId = _readerState.value.activeDocId ?: return@launch
            val doc = repository.getDocumentById(docId) ?: return@launch
            val pageIdx = doc.currentPage.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
            val isPdf = doc.format == DocFormat.PDF.name
            val pdfFile = if (isPdf) PdfCoreEngine.getCleanSourcePdfFile(appContext, doc) else null

            var bmp = _readerState.value.pageBitmaps[pageIdx] ?: _readerState.value.currentPageBitmap
            if (bmp == null && pdfFile != null) {
                bmp = PdfCoreEngine.renderPdfPage(pdfFile, pageIdx, targetWidthPx = 1120)
            }

            var lineBlocks = if (bmp != null) {
                var detected = PdfCoreEngine.detectTextLineBlocks(bmp)
                if (detected.isEmpty() && pdfFile != null) {
                    val boosted = PdfCoreEngine.renderPdfPage(
                        file = pdfFile,
                        pageIndex = pageIdx,
                        targetWidthPx = 1280,
                        contrastBooster = true
                    )
                    if (boosted != null) {
                        detected = PdfCoreEngine.detectTextLineBlocks(boosted)
                    }
                }
                detected
            } else emptyList()

            val ocrText = if (lineBlocks.isNotEmpty()) {
                lineBlocks.joinToString("\n") { it.originalText }
            } else ""

            if (ocrText.isNotBlank()) {
                val marker = "--- Page ${pageIdx + 1} ---"
                if (!doc.extractedTextCache.contains(marker)) {
                    val updated = (doc.extractedTextCache + "\n\n$marker\n$ocrText").trim()
                    repository.updateExtractedText(docId, updated)
                }
                _readerState.update { it.copy(currentPageText = ocrText) }
            }

            val text = ocrText.ifBlank {
                extractTextForSpecificPage(doc.extractedTextCache, pageIdx).ifBlank { _readerState.value.currentPageText }
            }
            if (text.isBlank()) {
                if (settings.value.autoPageTurnOnAudio && pageIdx + 1 < doc.pageCount) {
                    goToPage(pageIdx + 1)
                    kotlinx.coroutines.delay(450L)
                    startAudiobookForActivePage()
                } else {
                    emitMessage("No readable text detected on page ${pageIdx + 1}.")
                }
                return@launch
            }
            val wordBoxes = if (bmp != null) {
                val cacheKey = docId to pageIdx
                markupWordBoxCache[cacheKey] ?: PdfCoreEngine.detectWordBoundingBoxes(bmp, includeAllTokens = true).also { detectedWords ->
                    markupWordBoxCache[cacheKey] = detectedWords
                    if (detectedWords.isNotEmpty()) {
                        _readerState.update { rs ->
                            if (rs.activeDocId == docId) {
                                rs.copy(pageWordBoxesByPage = rs.pageWordBoxesByPage + (pageIdx to detectedWords))
                            } else rs
                        }
                    }
                }
            } else emptyList()

            val s = settings.value
            val coverArtwork = _readerState.value.pageBitmaps[0] ?: bmp
            audiobookController.startDocumentReading(
                title = "${doc.title} • p.${pageIdx + 1}",
                rawText = text,
                smartClean = s.smartAudioTextCleaning,
                rate = s.ttsSpeed,
                docId = docId,
                pageIndex = pageIdx,
                pageLineBlocks = lineBlocks,
                pageWordBoxes = wordBoxes,
                coverBitmap = coverArtwork
            ) {
                if (settings.value.autoPageTurnOnAudio && pageIdx + 1 < doc.pageCount) {
                    goToPage(pageIdx + 1)
                    viewModelScope.launch {
                        kotlinx.coroutines.delay(550L)
                        startAudiobookForActivePage()
                    }
                } else {
                    audiobookController.stop()
                }
            }
        }
    }

    /**
     * Starts Read Aloud directly from the selected/tapped word on the PDF page
     * (continuing smoothly through the rest of that page and subsequent pages).
     */
    fun startAudiobookFromSelectedWord(
        explicitPageIndex: Int? = null,
        explicitWordBox: WordBoundingBox? = null,
        fallbackWord: String? = null
    ) {
        val rs = _readerState.value
        val wordBox = explicitWordBox ?: rs.selectedWordBox
        val targetPage = explicitPageIndex ?: rs.selectedWordPageIndex
        val wordQuery = (wordBox?.word ?: fallbackWord ?: _wordLookup.value?.word).orEmpty().trim()

        _wordLookup.value = null
        _readerState.update {
            it.copy(
                showWordActionMenu = false,
                selectedWordBox = null,
                selectedWordPageIndex = null,
                selectedPageWords = emptyList(),
                selectedWordStartIndex = null,
                selectedWordEndIndex = null
            )
        }

        viewModelScope.launch {
            val docId = _readerState.value.activeDocId ?: return@launch
            val doc = repository.getDocumentById(docId) ?: return@launch
            val pageIdx = (targetPage ?: doc.currentPage).coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
            val isPdf = doc.format == DocFormat.PDF.name
            val pdfFile = if (isPdf) PdfCoreEngine.getCleanSourcePdfFile(appContext, doc) else null

            var bmp = _readerState.value.pageBitmaps[pageIdx] ?: _readerState.value.currentPageBitmap
            if (bmp == null && pdfFile != null) {
                bmp = PdfCoreEngine.renderPdfPage(pdfFile, pageIdx, targetWidthPx = 1120)
            }

            val lineBlocks = if (bmp != null) {
                var detected = PdfCoreEngine.detectTextLineBlocks(bmp)
                if (detected.isEmpty() && pdfFile != null) {
                    val boosted = PdfCoreEngine.renderPdfPage(
                        file = pdfFile,
                        pageIndex = pageIdx,
                        targetWidthPx = 1280,
                        contrastBooster = true
                    )
                    if (boosted != null) {
                        detected = PdfCoreEngine.detectTextLineBlocks(boosted)
                    }
                }
                detected
            } else emptyList()

            val remainingBlocks: List<TranslatedTextBlock>
            val remainingText: String

            if (lineBlocks.isNotEmpty() && wordBox != null) {
                val wordCenterY = (wordBox.topNorm + wordBox.bottomNorm) / 2f
                val wordCenterX = (wordBox.leftNorm + wordBox.rightNorm) / 2f
                val anchorIdx = lineBlocks.indices.minByOrNull { idx ->
                    val b = lineBlocks[idx]
                    val lineCy = (b.topNorm + b.bottomNorm) / 2f
                    val dy = kotlin.math.abs(lineCy - wordCenterY)
                    val xPenalty = when {
                        wordCenterX < b.leftNorm -> (b.leftNorm - wordCenterX) * 0.45f
                        wordCenterX > b.rightNorm -> (wordCenterX - b.rightNorm) * 0.45f
                        else -> 0f
                    }
                    dy * 2.5f + xPenalty
                } ?: 0

                val anchorLine = lineBlocks[anchorIdx]
                val slicedFirstLine = sliceLineStartingFromWord(anchorLine, wordBox)
                remainingBlocks = lineBlocks.drop(anchorIdx)
                remainingText = buildString {
                    append(slicedFirstLine)
                    for (i in (anchorIdx + 1) until lineBlocks.size) {
                        append('\n')
                        append(lineBlocks[i].originalText)
                    }
                }.trim()
            } else {
                val fullText = if (lineBlocks.isNotEmpty()) {
                    lineBlocks.joinToString("\n") { it.originalText }
                } else {
                    extractTextForSpecificPage(doc.extractedTextCache, pageIdx).ifBlank { _readerState.value.currentPageText }
                }
                remainingBlocks = lineBlocks
                remainingText = if (wordQuery.isNotBlank() && fullText.isNotBlank()) {
                    val idx = findWordStartIndex(fullText, wordQuery)
                    if (idx >= 0) fullText.substring(idx).trim() else fullText
                } else {
                    fullText
                }
            }

            if (remainingText.isBlank()) {
                emitMessage("No readable text detected on page ${pageIdx + 1}.")
                return@launch
            }

            val wordBoxes = if (bmp != null) {
                val cacheKey = docId to pageIdx
                markupWordBoxCache[cacheKey] ?: PdfCoreEngine.detectWordBoundingBoxes(bmp, includeAllTokens = true).also { detectedWords ->
                    markupWordBoxCache[cacheKey] = detectedWords
                    if (detectedWords.isNotEmpty()) {
                        _readerState.update { rs ->
                            if (rs.activeDocId == docId) {
                                rs.copy(pageWordBoxesByPage = rs.pageWordBoxesByPage + (pageIdx to detectedWords))
                            } else rs
                        }
                    }
                }
            } else emptyList()

            val s = settings.value
            val coverArtwork = _readerState.value.pageBitmaps[0] ?: bmp
            audiobookController.startDocumentReading(
                title = "${doc.title} • p.${pageIdx + 1}",
                rawText = remainingText,
                smartClean = s.smartAudioTextCleaning,
                rate = s.ttsSpeed,
                docId = docId,
                pageIndex = pageIdx,
                pageLineBlocks = remainingBlocks,
                pageWordBoxes = wordBoxes,
                coverBitmap = coverArtwork
            ) {
                if (settings.value.autoPageTurnOnAudio && pageIdx + 1 < doc.pageCount) {
                    goToPage(pageIdx + 1)
                    viewModelScope.launch {
                        kotlinx.coroutines.delay(550L)
                        startAudiobookForActivePage()
                    }
                } else {
                    audiobookController.stop()
                }
            }
        }
    }

    private fun sliceLineStartingFromWord(
        line: TranslatedTextBlock,
        wordBox: WordBoundingBox
    ): String {
        val text = line.originalText
        val target = wordBox.word.trim()
        if (text.isBlank() || target.isBlank()) return text

        val lineWidth = (line.rightNorm - line.leftNorm).coerceAtLeast(0.01f)
        val expectedFrac = ((wordBox.leftNorm - line.leftNorm) / lineWidth).coerceIn(0f, 1f)

        val candidates = mutableListOf<Int>()
        val cleanTarget = target.trim { !it.isLetterOrDigit() }
        val pattern = Regex("(?i)\\b${Regex.escape(cleanTarget.ifBlank { target })}\\b")
        pattern.findAll(text).forEach { m -> candidates.add(m.range.first) }

        if (candidates.isEmpty()) {
            var searchFrom = 0
            while (searchFrom < text.length) {
                val found = text.indexOf(target, startIndex = searchFrom, ignoreCase = true)
                if (found < 0) break
                candidates.add(found)
                searchFrom = found + target.length.coerceAtLeast(1)
            }
        }
        if (candidates.isEmpty()) return text

        val bestStart = candidates.minByOrNull { pos ->
            val posFrac = pos.toFloat() / text.length.coerceAtLeast(1).toFloat()
            kotlin.math.abs(posFrac - expectedFrac)
        } ?: candidates.first()

        return text.substring(bestStart).trim()
    }

    private fun findWordStartIndex(text: String, word: String): Int {
        val clean = word.trim { !it.isLetterOrDigit() }.ifBlank { word.trim() }
        val m = Regex("(?i)\\b${Regex.escape(clean)}\\b").find(text)
        return m?.range?.first ?: text.indexOf(clean, ignoreCase = true)
    }

    fun startVoiceVocabRevision() {
        val words = allVocabWords.value
        if (words.isEmpty()) {
            emitMessage("Tap a word in any PDF to auto-add it to Vocabulary first.")
            return
        }
        audiobookController.startVocabRevision(words, settings.value.ttsSpeed)
        emitMessage("Started Voice Vocabulary Revision (${words.size} words)")
    }

    // --- Import, Create, Utility Tools, Security & Backup ---

    fun importDocuments(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isToolBusy.value = true
            var count = 0
            try {
                for (uri in uris) {
                    val imported = AllDocumentParser.importDocumentFromUri(appContext, uri)
                    if (imported != null) {
                        val id = repository.insertDocument(imported)
                        count++
                        if (uris.size == 1) openDocumentInReader(id)
                    }
                }
                emitMessage(if (count == 1) "Imported 1 document." else "Imported $count documents.")
            } finally {
                _isToolBusy.value = false
            }
        }
    }

    // --- Local Device Directory Folder Import (Zero-Permission SAF OpenDocumentTree) ---

    fun importFolderFromTreeUri(treeUri: Uri, addAsTab: Boolean = false) {
        viewModelScope.launch {
            _isToolBusy.value = true
            try {
                try {
                    appContext.contentResolver.takePersistableUriPermission(
                        treeUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {
                }

                val (folderName, childUris) = withContext(Dispatchers.IO) {
                    val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
                    val derivedName = treeDocId.substringAfterLast(':').substringAfterLast('/').ifBlank { "Device Folder" }
                    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
                    val projection = arrayOf(
                        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                        DocumentsContract.Document.COLUMN_MIME_TYPE
                    )
                    val found = mutableListOf<Uri>()
                    val supportedExts = setOf("pdf", "docx", "xlsx", "pptx", "epub", "txt")
                    appContext.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                        val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                        val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                        val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                        while (cursor.moveToNext()) {
                            val docId = if (idCol >= 0) cursor.getString(idCol) else continue
                            val name = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                            val mime = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else ""
                            if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue
                            val ext = name.substringAfterLast('.', "").lowercase()
                            if (ext in supportedExts || mime == "application/pdf") {
                                found.add(DocumentsContract.buildDocumentUriUsingTree(treeUri, docId))
                            }
                        }
                    }
                    derivedName to found
                }

                val existingTitles = repository.getAllDocumentsSnapshot()
                    .filter { it.folderName == folderName }
                    .map { it.title.lowercase() }
                    .toMutableSet()

                var importedCount = 0
                for (uri in childUris) {
                    val doc = AllDocumentParser.importDocumentFromUri(appContext, uri, folderName = folderName)
                    if (doc != null && existingTitles.add(doc.title.lowercase())) {
                        repository.insertDocument(doc)
                        importedCount++
                    }
                }
                if (addAsTab) {
                    settingsRepo.addFolderTab(folderName)
                    _activeFolderTab.value = folderName
                    _selectedFolder.value = null
                    _libraryFilter.value = LibraryFilter.CUSTOM_FOLDER_TAB
                    emitMessage(
                        if (importedCount > 0) "Added \"$folderName\" tab ($importedCount files)"
                        else "Added \"$folderName\" folder tab"
                    )
                } else {
                    if (importedCount == 0) {
                        settingsRepo.setFolderPinned(folderName, true)
                    }
                    _libraryFilter.value = LibraryFilter.FOLDERS
                    _selectedFolder.value = folderName
                    emitMessage(
                        if (importedCount > 0) "Added folder \"$folderName\" ($importedCount files)"
                        else "Folder \"$folderName\" linked (no new supported files found)."
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Folder import failed", e)
                emitMessage("Could not import folder: ${e.localizedMessage ?: "unknown error"}")
            } finally {
                _isToolBusy.value = false
            }
        }
    }

    // --- Folder Pin, Folder Star, Custom Folder Tabs & Android Home Screen Folder Shortcut ---

    fun togglePinFolder(folderName: String) {
        viewModelScope.launch {
            val wasPinned = folderName in settings.value.pinnedFolders
            settingsRepo.togglePinnedFolder(folderName)
            emitMessage(if (wasPinned) "Unpinned \"$folderName\"" else "Pinned \"$folderName\"")
        }
    }

    fun toggleStarFolder(folderName: String) {
        viewModelScope.launch {
            val wasStarred = folderName in settings.value.starredFolders
            settingsRepo.toggleStarredFolder(folderName)
            emitMessage(if (wasStarred) "Removed \"$folderName\" from Starred" else "Starred \"$folderName\"")
        }
    }

    fun togglePinDocument(doc: DocumentEntity) {
        viewModelScope.launch {
            val wasPinned = doc.id.toString() in settings.value.pinnedDocumentIds
            settingsRepo.togglePinnedDocument(doc.id)
            emitMessage(if (wasPinned) "Unpinned \"${doc.title}\"" else "Pinned \"${doc.title}\"")
        }
    }

    fun addFolderTab(folderName: String) {
        viewModelScope.launch {
            settingsRepo.addFolderTab(folderName)
            _activeFolderTab.value = folderName
            _selectedFolder.value = null
            _libraryFilter.value = LibraryFilter.CUSTOM_FOLDER_TAB
            emitMessage("Added \"$folderName\" as tab")
        }
    }

    fun removeFolderTab(folderName: String) {
        viewModelScope.launch {
            settingsRepo.removeFolderTab(folderName)
            if (_activeFolderTab.value == folderName) {
                _activeFolderTab.value = null
                _libraryFilter.value = LibraryFilter.FOLDERS
            }
            emitMessage("Removed \"$folderName\" tab")
        }
    }

    fun pinFolderToAndroidHomeScreen(folderName: String) {
        val isDrive = getSyncedDriveFolderId(folderName) != null
        val ok = SecurityBackupEngine.pinFolderShortcutToHomeScreen(appContext, folderName, isDriveFolder = isDrive)
        emitMessage(
            if (ok) "Added \"$folderName\" desktop shortcut"
            else "Launcher does not support pinned folder shortcuts."
        )
    }

    fun removeFolder(folderName: String) {
        viewModelScope.launch {
            val docsInFolder = repository.getAllDocumentsSnapshot().filter { it.folderName == folderName }
            docsInFolder.forEach { doc ->
                closeReaderTab(doc.id)
                settingsRepo.removePinnedDocument(doc.id)
                File(doc.filePath).delete()
                PdfCoreEngine.getOriginalBackupFile(appContext, doc.id).delete()
                repository.deleteDocument(doc.id)
            }
            settingsRepo.removeFolderMetadata(folderName)
            if (_selectedFolder.value == folderName) {
                _selectedFolder.value = null
            }
            if (_activeFolderTab.value == folderName) {
                _activeFolderTab.value = null
                _libraryFilter.value = LibraryFilter.FOLDERS
            }
            emitMessage("Removed folder \"$folderName\"")
        }
    }

    fun openFolderDirectly(folderName: String) {
        _currentDestination.value = MainDestination.LIBRARY
        _libraryFilter.value = LibraryFilter.FOLDERS
        _selectedFolder.value = folderName
    }

    // --- Unlimited Multiple Google Accounts, Drive Browsing & Folder Sync ---

    private val driveTokensByEmail = java.util.concurrent.ConcurrentHashMap<String, String>()

    fun onDriveAccessTokenAcquired(
        accessToken: String,
        accountEmail: String = "",
        displayName: String = "",
        photoUrl: String = "",
        silent: Boolean = false
    ) {
        val prevEmail = _driveState.value.activeAccountEmail
        val normalizedEmail = accountEmail.trim()
        val isSwitchingAccount = normalizedEmail.isNotBlank() &&
            !prevEmail.equals(normalizedEmail, ignoreCase = true)

        if (isSwitchingAccount) {
            GoogleDriveEngine.clearAccountCaches()
        }

        driveAccessToken = accessToken
        if (normalizedEmail.isNotBlank()) {
            driveTokensByEmail[normalizedEmail.lowercase()] = accessToken
            viewModelScope.launch {
                settingsRepo.upsertLinkedGoogleAccount(
                    com.example.data.LinkedGoogleAccount(
                        email = normalizedEmail,
                        displayName = displayName.trim(),
                        photoUrl = photoUrl.trim()
                    ),
                    makeActive = true
                )
            }
        }

        val knownAccount = settings.value.linkedGoogleAccounts.firstOrNull {
            it.email.equals(normalizedEmail, ignoreCase = true)
        }
        val resolvedName = displayName.trim().ifBlank { knownAccount?.displayName.orEmpty() }

        _driveState.update {
            it.copy(
                isConnected = true,
                activeAccountEmail = normalizedEmail.ifBlank { it.activeAccountEmail },
                activeAccountName = resolvedName.ifBlank {
                    if (isSwitchingAccount) "" else it.activeAccountName
                },
                errorMessage = null,
                breadcrumbs = if (silent && !isSwitchingAccount && it.breadcrumbs.isNotEmpty() && it.breadcrumbs.first().id != "root") {
                    it.breadcrumbs
                } else {
                    listOf(DriveBreadcrumb("", GoogleDriveEngine.FOLIO_ROOT_DISPLAY_PATH))
                }
            )
        }

        // Fetch real Google account email, display name, and avatar from Drive About API
        if (normalizedEmail.isBlank() || resolvedName.isBlank()) {
            viewModelScope.launch {
                GoogleDriveEngine.fetchAccountProfile(accessToken).onSuccess { profile ->
                    driveTokensByEmail[profile.email.lowercase()] = accessToken
                    settingsRepo.upsertLinkedGoogleAccount(
                        com.example.data.LinkedGoogleAccount(
                            email = profile.email,
                            displayName = profile.displayName,
                            photoUrl = profile.photoUrl
                        ),
                        makeActive = true
                    )
                    _driveState.update { cur ->
                        cur.copy(
                            activeAccountEmail = profile.email,
                            activeAccountName = profile.displayName
                        )
                    }
                }
            }
        }

        if (!silent && normalizedEmail.isNotBlank()) {
            emitMessage("Signed in as ${resolvedName.ifBlank { normalizedEmail }}")
        }

        // Flush any fast live sidecar strokes queued while offline/unauthenticated
        if (pendingFastSyncDocIds.isNotEmpty()) {
            val fastQueued = pendingFastSyncDocIds.toList()
            viewModelScope.launch {
                fastQueued.forEach { docId -> pushFastSidecarForDoc(docId) }
            }
        }
        // Flush any Drive PDF binary updates queued while offline/unauthenticated
        if (pendingDriveUploadDocIds.isNotEmpty()) {
            val queued = pendingDriveUploadDocIds.toList()
            viewModelScope.launch {
                queued.forEach { docId ->
                    uploadSavedDocumentToDrive(docId, showSuccessToast = !silent)
                }
            }
        }
        // If user clicked "Save to Google Drive" from Reader before signing in, finish it now
        val pendingSaveDoc = pendingSaveToDriveDocId
        if (pendingSaveDoc != null) {
            pendingSaveToDriveDocId = null
            saveDocumentToGoogleDriveInternal(pendingSaveDoc)
        }
        // If a Drive PDF is already open in Reader, start live polling & pull any newer highlights
        val activeOpenDocId = _readerState.value.activeDocId
        if (activeOpenDocId != null && _currentDestination.value == MainDestination.READER) {
            startDriveLiveSyncPollingIfNeeded(activeOpenDocId)
            viewModelScope.launch {
                pullLatestSidecarNow(activeOpenDocId, forceCheck = true)
                pullLatestFromDriveIfNewer(activeOpenDocId)
            }
        }
        val pendingSync = pendingDriveSyncTarget
        if (pendingSync != null) {
            pendingDriveSyncTarget = null
            syncGoogleDriveFolder(pendingSync.first, pendingSync.second)
        } else if (!silent || isSwitchingAccount || _driveState.value.items.isEmpty()) {
            loadDriveFolderInternal(_driveState.value.breadcrumbs.lastOrNull()?.id.orEmpty())
        }
    }

    fun trySwitchToCachedGoogleAccount(email: String): Boolean {
        val clean = email.trim()
        if (clean.isBlank()) return false
        val cached = driveTokensByEmail[clean.lowercase()] ?: return false
        val meta = settings.value.linkedGoogleAccounts.firstOrNull {
            it.email.equals(clean, ignoreCase = true)
        }
        onDriveAccessTokenAcquired(
            accessToken = cached,
            accountEmail = clean,
            displayName = meta?.displayName.orEmpty(),
            photoUrl = meta?.photoUrl.orEmpty(),
            silent = false
        )
        return true
    }

    fun removeLinkedGoogleAccount(email: String, onReconnectNext: (String) -> Unit) {
        val clean = email.trim()
        if (clean.isBlank()) return
        driveTokensByEmail.remove(clean.lowercase())
        val wasActive = _driveState.value.activeAccountEmail.equals(clean, ignoreCase = true)
        viewModelScope.launch {
            val nextEmail = settingsRepo.removeLinkedGoogleAccount(clean)
            if (wasActive) {
                GoogleDriveEngine.clearAccountCaches()
                if (nextEmail.isNotBlank()) {
                    if (!trySwitchToCachedGoogleAccount(nextEmail)) {
                        driveAccessToken = null
                        _driveState.value = GoogleDriveUiState(activeAccountEmail = nextEmail)
                        onReconnectNext(nextEmail)
                    }
                } else {
                    driveAccessToken = null
                    pendingDriveSyncTarget = null
                    _driveState.value = GoogleDriveUiState()
                }
            }
            emitMessage("Removed $clean")
        }
    }

    fun saveCopyOfActiveDocument() {
        viewModelScope.launch {
            val docId = _readerState.value.activeDocId ?: return@launch
            val doc = repository.getDocumentById(docId) ?: return@launch
            _isToolBusy.value = true
            try {
                val anns = repository.getAnnotationsSnapshot(docId)
                if (doc.format == DocFormat.PDF.name && anns.isNotEmpty()) {
                    PdfCoreEngine.saveAnnotationsIntoPdfFile(appContext, doc, anns)
                }
                val srcFile = File(doc.filePath)
                if (!srcFile.exists()) {
                    emitMessage("Document file not found.")
                    return@launch
                }
                val safeTitle = doc.title.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "Document" }
                val ext = DocFormat.entries.firstOrNull { it.name == doc.format }?.extension ?: "pdf"
                val copyFile = withContext(Dispatchers.IO) {
                    val dest = File(PdfCoreEngine.getLibraryDir(appContext), "${safeTitle}_copy_${System.currentTimeMillis()}.$ext")
                    srcFile.copyTo(dest, overwrite = true)
                    dest
                }
                val shareUri = androidx.core.content.FileProvider.getUriForFile(
                    appContext,
                    "${appContext.packageName}.fileprovider",
                    copyFile
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = if (ext == "pdf") "application/pdf" else "*/*"
                    putExtra(Intent.EXTRA_STREAM, shareUri)
                    putExtra(Intent.EXTRA_SUBJECT, "${doc.title} (Copy)")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                appContext.startActivity(
                    Intent.createChooser(shareIntent, "Save a copy").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } finally {
                _isToolBusy.value = false
            }
        }
    }

    fun saveActiveDocumentToGoogleDrive(onRequireGoogleSignIn: () -> Unit) {
        val docId = _readerState.value.activeDocId ?: return
        if (driveAccessToken.isNullOrBlank()) {
            pendingSaveToDriveDocId = docId
            onRequireGoogleSignIn()
        } else {
            saveDocumentToGoogleDriveInternal(docId)
        }
    }

    fun uploadDocumentToBackupDrive(doc: DocumentEntity, onRequireGoogleSignIn: () -> Unit) {
        if (driveAccessToken.isNullOrBlank()) {
            pendingSaveToDriveDocId = doc.id
            onRequireGoogleSignIn()
        } else {
            saveDocumentToGoogleDriveInternal(doc.id, targetFolderId = _driveState.value.breadcrumbs.lastOrNull()?.id?.takeIf { it.isNotBlank() })
        }
    }

    fun uploadDevicePdfUrisToBackupDrive(uris: List<Uri>, onRequireGoogleSignIn: () -> Unit) {
        if (uris.isEmpty()) return
        val token = driveAccessToken
        if (token.isNullOrBlank()) {
            onRequireGoogleSignIn()
            return
        }
        viewModelScope.launch {
            _driveState.update { it.copy(isSyncingFolder = true, syncStatusText = "Uploading to Backup/FolioPDF…") }
            var uploadedCount = 0
            try {
                val targetFolderId = _driveState.value.breadcrumbs.lastOrNull()?.id?.takeIf { it.isNotBlank() }
                    ?: GoogleDriveEngine.ensureFolioBackupRootFolder(token).getOrElse { err ->
                        emitMessage(err.localizedMessage ?: "Could not access Backup/FolioPDF")
                        return@launch
                    }
                for ((idx, uri) in uris.withIndex()) {
                    _driveState.update { it.copy(syncStatusText = "Uploading ${idx + 1}/${uris.size}…") }
                    val imported = AllDocumentParser.importDocumentFromUri(
                        appContext,
                        uri,
                        folderName = "Drive: ${GoogleDriveEngine.FOLIO_ROOT_DISPLAY_PATH}"
                    ) ?: continue
                    val file = File(imported.filePath)
                    val up = GoogleDriveEngine.uploadNewPdfToGoogleDrive(token, file, imported.title, targetFolderId)
                    up.onSuccess { (driveId, modTime) ->
                        repository.insertDocument(
                            imported.copy(
                                driveFileId = driveId,
                                driveModifiedTime = modTime,
                                lastOpenedAt = 0L
                            )
                        )
                        uploadedCount++
                    }
                }
                if (uploadedCount > 0) {
                    emitMessage("Uploaded $uploadedCount file(s) to Backup/FolioPDF")
                    loadDriveFolderInternal(targetFolderId)
                } else {
                    emitMessage("No PDFs were uploaded.")
                }
            } finally {
                _driveState.update { it.copy(isSyncingFolder = false, syncStatusText = "") }
            }
        }
    }

    private fun saveDocumentToGoogleDriveInternal(docId: Long, targetFolderId: String? = null) {
        viewModelScope.launch {
            val token = driveAccessToken ?: return@launch
            val doc = repository.getDocumentById(docId) ?: return@launch
            if (doc.format != DocFormat.PDF.name) {
                emitMessage("Only PDF documents can be uploaded to Backup/FolioPDF.")
                return@launch
            }
            _isToolBusy.value = true
            try {
                val anns = repository.getAnnotationsSnapshot(docId)
                if (anns.isNotEmpty()) {
                    PdfCoreEngine.saveAnnotationsIntoPdfFile(appContext, doc, anns)
                }
                if (doc.driveFileId.isNotBlank()) {
                    pushFastSidecarForDoc(docId)
                    uploadSavedDocumentToDrive(docId, showSuccessToast = true)
                    return@launch
                }
                val file = File(doc.filePath)
                val res = GoogleDriveEngine.uploadNewPdfToGoogleDrive(token, file, doc.title, targetFolderId)
                res.onSuccess { (newDriveId, modTime) ->
                    repository.updateDriveSyncMeta(docId, newDriveId, modTime, file.length())
                    val bakedUids = anns.map { annotationSyncUid(it) }.toSet()
                    bakedPdfMetaByDriveId[newDriveId] = modTime to bakedUids
                    pushFastSidecarForDoc(docId)
                    if (_readerState.value.activeDocId == docId) {
                        startDriveLiveSyncPollingIfNeeded(docId)
                        _readerState.update { it.copy(driveSyncBadgeText = "Synced") }
                    }
                    if (_driveState.value.isConnected) {
                        refreshCurrentDriveFolder()
                    }
                    emitMessage("Uploaded \"${doc.title}\" to Backup/FolioPDF!")
                }.onFailure { err ->
                    val msg = err.localizedMessage ?: "Could not upload to Backup/FolioPDF"
                    if (msg.contains("expired", ignoreCase = true) || msg.contains("Reconnect", ignoreCase = true)) {
                        driveAccessToken = null
                        _driveState.update { it.copy(isConnected = false) }
                    }
                    emitMessage(msg)
                }
            } finally {
                _isToolBusy.value = false
            }
        }
    }

    fun onDriveAuthFailed(message: String) {
        _driveState.update { it.copy(isLoading = false, errorMessage = message) }
        emitMessage(message)
    }

    fun disconnectGoogleDrive() {
        val activeEmail = _driveState.value.activeAccountEmail
        if (activeEmail.isNotBlank()) {
            driveTokensByEmail.remove(activeEmail.lowercase())
        }
        GoogleDriveEngine.clearAccountCaches()
        driveAccessToken = null
        pendingDriveSyncTarget = null
        _driveState.value = GoogleDriveUiState()
        emitMessage("Disconnected Google Drive")
    }

    fun openDriveFolder(folderId: String, folderName: String) {
        _driveState.update { state ->
            state.copy(breadcrumbs = state.breadcrumbs + DriveBreadcrumb(folderId, folderName))
        }
        loadDriveFolderInternal(folderId)
    }

    fun navigateDriveBreadcrumb(index: Int) {
        val current = _driveState.value.breadcrumbs
        if (index !in current.indices) return
        val trimmed = current.take(index + 1)
        _driveState.update { it.copy(breadcrumbs = trimmed) }
        loadDriveFolderInternal(trimmed.last().id)
    }

    fun navigateDriveUp(): Boolean {
        val current = _driveState.value.breadcrumbs
        if (current.size <= 1) return false
        val trimmed = current.dropLast(1)
        _driveState.update { it.copy(breadcrumbs = trimmed) }
        loadDriveFolderInternal(trimmed.last().id)
        return true
    }

    fun refreshCurrentDriveFolder() {
        val currentId = _driveState.value.breadcrumbs.lastOrNull()?.id.orEmpty()
        loadDriveFolderInternal(currentId)
    }

    private fun loadDriveFolderInternal(folderId: String) {
        val token = driveAccessToken
        if (token.isNullOrBlank()) {
            _driveState.update { it.copy(isConnected = false, isLoading = false) }
            return
        }
        viewModelScope.launch {
            _driveState.update { it.copy(isLoading = true, errorMessage = null) }
            val resolvedId = if (folderId.isBlank() || folderId == "root") {
                GoogleDriveEngine.ensureFolioBackupRootFolder(token).getOrElse { err ->
                    val msg = err.localizedMessage ?: "Failed to open Backup/FolioPDF"
                    if (msg.contains("expired", ignoreCase = true)) {
                        driveAccessToken = null
                        _driveState.update { it.copy(isConnected = false, isLoading = false, errorMessage = msg) }
                    } else {
                        _driveState.update { it.copy(isLoading = false, errorMessage = msg) }
                    }
                    return@launch
                }.also { folioRootId ->
                    _driveState.update { cur ->
                        val updatedCrumbs = if (cur.breadcrumbs.isEmpty() || cur.breadcrumbs.first().id.isBlank() || cur.breadcrumbs.first().id == "root") {
                            listOf(DriveBreadcrumb(folioRootId, GoogleDriveEngine.FOLIO_ROOT_DISPLAY_PATH))
                        } else cur.breadcrumbs
                        cur.copy(breadcrumbs = updatedCrumbs)
                    }
                }
            } else {
                folderId
            }

            val result = GoogleDriveEngine.listFolderChildren(token, resolvedId)
            result.onSuccess { items ->
                _driveState.update { it.copy(items = items, isLoading = false, errorMessage = null) }
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Failed to load Backup/FolioPDF"
                if (msg.contains("expired", ignoreCase = true)) {
                    driveAccessToken = null
                    _driveState.update { it.copy(isConnected = false, isLoading = false, errorMessage = msg) }
                } else {
                    _driveState.update { it.copy(isLoading = false, errorMessage = msg) }
                }
            }
        }
    }

    fun openDriveFile(item: DriveItem) {
        val token = driveAccessToken
        if (token.isNullOrBlank()) {
            emitMessage("Sign in to Google Drive first.")
            return
        }
        val currentFolderName = _driveState.value.breadcrumbs.lastOrNull()?.name ?: GoogleDriveEngine.FOLIO_ROOT_DISPLAY_PATH
        val localFolder = "Drive: $currentFolderName"
        viewModelScope.launch {
            _driveState.update { it.copy(isSyncingFolder = true, syncStatusText = "Opening ${item.name}…") }
            try {
                val existing = repository.findByDriveFileId(item.id)
                    ?: repository.getAllDocumentsSnapshot().firstOrNull {
                        it.filePath.contains("gdrive_${item.id.take(12)}_")
                    }
                if (existing != null && File(existing.filePath).exists()) {
                    val syncableId = if (GoogleDriveEngine.isEditableDrivePdf(item)) item.id else existing.driveFileId
                    if (existing.driveFileId.isBlank() && syncableId.isNotBlank()) {
                        repository.updateDriveSyncMeta(
                            docId = existing.id,
                            driveFileId = syncableId,
                            modifiedTime = existing.driveModifiedTime,
                            fileSizeBytes = existing.fileSizeBytes
                        )
                    }
                    if (syncableId.isNotBlank() && item.modifiedTime.isNotBlank()) {
                        _driveState.update { it.copy(syncStatusText = "Checking latest Drive edits…") }
                        pullLatestFromDriveIfNewer(existing.id, knownRemoteModifiedTime = item.modifiedTime)
                    }
                    openDocumentInReader(existing.id)
                    return@launch
                }
                val downloaded = GoogleDriveEngine.downloadDriveItemToDocument(appContext, token, item, localFolder)
                downloaded.onSuccess { doc ->
                    val id = repository.insertDocument(doc)
                    openDocumentInReader(id)
                }.onFailure { err ->
                    emitMessage(err.localizedMessage ?: "Could not download ${item.name}")
                }
            } finally {
                _driveState.update { it.copy(isSyncingFolder = false, syncStatusText = "") }
            }
        }
    }

    /**
     * Syncs an entire Google Drive folder directly into FolioPDF under "Drive: <folderName>",
     * downloads new PDFs/documents, pulls updated versions edited on other devices,
     * saves the Drive folder binding for 1-tap future re-syncs, and pins the folder on Home.
     */
    fun syncGoogleDriveFolder(folderId: String, folderName: String) {
        val token = driveAccessToken
        if (token.isNullOrBlank()) {
            pendingDriveSyncTarget = folderId to folderName
            emitMessage("Connect Google Drive to sync \"$folderName\".")
            return
        }
        val localFolderName = if (folderName.startsWith("Drive: ")) folderName else "Drive: $folderName"
        viewModelScope.launch {
            _driveState.update {
                it.copy(
                    isSyncingFolder = true,
                    syncStatusText = "Syncing \"$folderName\" from Google Drive…"
                )
            }
            try {
                val resolvedFolderId = if (folderId.isBlank() || folderId == "root") {
                    GoogleDriveEngine.ensureFolioBackupRootFolder(token).getOrElse { err ->
                        emitMessage(err.localizedMessage ?: "Could not access Backup/FolioPDF")
                        return@launch
                    }
                } else folderId
                val listRes = GoogleDriveEngine.listFolderChildren(token, resolvedFolderId)
                val children = listRes.getOrElse { err ->
                    val msg = err.localizedMessage ?: "Sync failed"
                    if (msg.contains("expired", ignoreCase = true)) {
                        driveAccessToken = null
                        _driveState.update { it.copy(isConnected = false) }
                    }
                    emitMessage(msg)
                    return@launch
                }
                val docItems = children.filter { !it.isFolder && GoogleDriveEngine.isSupportedDocument(it) }
                val existingDocs = repository.getAllDocumentsSnapshot()
                var addedCount = 0
                var updatedCount = 0
                var skippedCount = 0

                docItems.forEachIndexed { idx, item ->
                    _driveState.update {
                        it.copy(syncStatusText = "Syncing ${idx + 1}/${docItems.size}: ${item.name}")
                    }
                    val existing = existingDocs.firstOrNull {
                        (it.driveFileId.isNotBlank() && it.driveFileId == item.id) ||
                            it.filePath.contains("gdrive_${item.id.take(12)}_")
                    }
                    if (existing != null && File(existing.filePath).exists()) {
                        val syncableId = if (GoogleDriveEngine.isEditableDrivePdf(item)) item.id else existing.driveFileId
                        if (existing.driveFileId.isBlank() && syncableId.isNotBlank()) {
                            repository.updateDriveSyncMeta(
                                docId = existing.id,
                                driveFileId = syncableId,
                                modifiedTime = existing.driveModifiedTime,
                                fileSizeBytes = existing.fileSizeBytes
                            )
                        }
                        val pulled = if (syncableId.isNotBlank() && item.modifiedTime.isNotBlank()) {
                            pullLatestFromDriveIfNewer(existing.id, knownRemoteModifiedTime = item.modifiedTime)
                        } else false
                        if (pulled) updatedCount++ else skippedCount++
                    } else {
                        val dl = GoogleDriveEngine.downloadDriveItemToDocument(appContext, token, item, localFolderName)
                        dl.onSuccess { doc ->
                            repository.insertDocument(doc)
                            addedCount++
                        }
                    }
                }
                settingsRepo.saveSyncedDriveFolder(folderId, localFolderName)
                _libraryFilter.value = LibraryFilter.FOLDERS
                _selectedFolder.value = localFolderName
                val msg = when {
                    addedCount > 0 && updatedCount > 0 -> "Synced $addedCount new & $updatedCount updated in \"$folderName\""
                    addedCount > 0 -> "Synced $addedCount new file(s) from \"$folderName\""
                    updatedCount > 0 -> "Updated $updatedCount file(s) with latest Drive highlights"
                    skippedCount > 0 -> "\"$folderName\" is up to date ($skippedCount files)"
                    else -> "\"$folderName\" synced (no PDF/Office files inside yet)"
                }
                emitMessage(msg)
            } finally {
                _driveState.update { it.copy(isSyncingFolder = false, syncStatusText = "") }
            }
        }
    }

    fun getSyncedDriveFolderId(localFolderName: String): String? {
        return settings.value.syncedDriveFolders.firstNotNullOfOrNull { entry ->
            val sep = entry.indexOf('|')
            if (sep > 0 && entry.substring(sep + 1) == localFolderName) {
                entry.substring(0, sep)
            } else null
        }
    }

    fun resyncLocalDriveFolder(localFolderName: String, onRequireGoogleSignIn: () -> Unit) {
        val folderId = getSyncedDriveFolderId(localFolderName) ?: return
        val cleanName = localFolderName.removePrefix("Drive: ")
        if (driveAccessToken.isNullOrBlank()) {
            pendingDriveSyncTarget = folderId to cleanName
            onRequireGoogleSignIn()
        } else {
            syncGoogleDriveFolder(folderId, cleanName)
        }
    }

    fun createBlankPdf(title: String, pages: Int, template: BlankPageTemplate, notes: String) {
        viewModelScope.launch {
            _isToolBusy.value = true
            try {
                val created = PdfCoreEngine.createBlankPdf(appContext, title, pages, template, notes)
                val id = repository.insertDocument(created)
                emitMessage("Created \"${created.title}\" ($pages pages)")
                openDocumentInReader(id)
            } finally {
                _isToolBusy.value = false
            }
        }
    }

    fun organizeOrSplitDocument(doc: DocumentEntity, items: List<PageOrganizerItem>, outputTitle: String) {
        viewModelScope.launch {
            _isToolBusy.value = true
            try {
                val created = PdfConverterTools.splitOrOrganizePdf(appContext, doc, items, outputTitle)
                if (created != null) {
                    val id = repository.insertDocument(created)
                    emitMessage("Saved \"${created.title}\" (${created.pageCount} pages)")
                    openDocumentInReader(id)
                } else {
                    emitMessage("Could not process pages.")
                }
            } finally {
                _isToolBusy.value = false
            }
        }
    }

    fun compressDocument(doc: DocumentEntity, qualityPercent: Int) {
        viewModelScope.launch {
            _isToolBusy.value = true
            try {
                val compressed = PdfConverterTools.compressPdf(appContext, doc, qualityPercent)
                if (compressed != null) {
                    repository.insertDocument(compressed)
                    val kb = compressed.fileSizeBytes / 1024
                    emitMessage("Compressed PDF saved (${kb} KB)")
                } else {
                    emitMessage("Compression failed.")
                }
            } finally {
                _isToolBusy.value = false
            }
        }
    }

    fun convertImagesToPdf(uris: List<Uri>, title: String) {
        viewModelScope.launch {
            _isToolBusy.value = true
            try {
                val created = PdfConverterTools.imagesToPdf(appContext, uris, title)
                if (created != null) {
                    val id = repository.insertDocument(created)
                    emitMessage("Created PDF from ${uris.size} image(s)")
                    openDocumentInReader(id)
                }
            } finally {
                _isToolBusy.value = false
            }
        }
    }

    fun convertAndSharePdf(doc: DocumentEntity, targetFormat: String) {
        viewModelScope.launch {
            _isToolBusy.value = true
            try {
                when (targetFormat) {
                    "DOCX" -> {
                        val f = PdfConverterTools.convertPdfToDocx(appContext, doc)
                        SecurityBackupEngine.shareFileViaSystemSheet(
                            appContext, f, "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "Export Word DOCX"
                        )
                        emitMessage("Converted to Word: ${f.name}")
                    }
                    "XLSX" -> {
                        val f = PdfConverterTools.convertPdfToXlsx(appContext, doc)
                        SecurityBackupEngine.shareFileViaSystemSheet(
                            appContext, f, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "Export Excel XLSX"
                        )
                        emitMessage("Converted to Excel: ${f.name}")
                    }
                    "PPTX" -> {
                        val f = PdfConverterTools.convertPdfToPptx(appContext, doc)
                        SecurityBackupEngine.shareFileViaSystemSheet(
                            appContext, f, "application/vnd.openxmlformats-officedocument.presentationml.presentation", "Export PowerPoint PPTX"
                        )
                        emitMessage("Converted to PowerPoint: ${f.name}")
                    }
                    "JPG" -> {
                        val imgs = PdfConverterTools.exportPdfToJpg(appContext, doc)
                        if (imgs.isNotEmpty()) {
                            SecurityBackupEngine.shareFileViaSystemSheet(appContext, imgs.first(), "image/jpeg", "Export Page JPG")
                            emitMessage("Exported ${imgs.size} JPG page image(s)")
                        }
                    }
                }
            } catch (e: Exception) {
                emitMessage("Conversion error: ${e.localizedMessage}")
            } finally {
                _isToolBusy.value = false
            }
        }
    }

    fun exportVocabulary(format: String) {
        viewModelScope.launch {
            val words = repository.getAllVocabChronological()
            if (words.isEmpty()) {
                emitMessage("Vocabulary list is empty.")
                return@launch
            }
            _isToolBusy.value = true
            try {
                when (format) {
                    "PDF" -> {
                        val f = PdfConverterTools.exportVocabSerialPdf(appContext, words)
                        SecurityBackupEngine.shareFileViaSystemSheet(appContext, f, "application/pdf", "Export PDF")
                        emitMessage("Exported PDF (${words.size} words)")
                    }
                    "CSV" -> {
                        val f = PdfConverterTools.exportVocabCsv(appContext, words)
                        SecurityBackupEngine.shareFileViaSystemSheet(appContext, f, "text/csv", "Share Vocabulary CSV")
                        emitMessage("Exported CSV (${words.size} words)")
                    }
                    "TXT" -> {
                        val f = PdfConverterTools.exportVocabTxt(appContext, words)
                        SecurityBackupEngine.shareFileViaSystemSheet(appContext, f, "text/plain", "Share Vocabulary TXT")
                        emitMessage("Exported TXT (${words.size} words)")
                    }
                }
            } finally {
                _isToolBusy.value = false
            }
        }
    }

    fun exportActiveHighlights() {
        viewModelScope.launch {
            val docId = _readerState.value.activeDocId ?: return@launch
            val doc = repository.getDocumentById(docId) ?: return@launch
            val anns = repository.getAnnotationsSnapshot(docId)
            val f = PdfConverterTools.exportHighlightsSummary(appContext, doc, anns)
            SecurityBackupEngine.shareFileViaSystemSheet(appContext, f, "text/plain", "Export Highlights")
            emitMessage("Exported ${anns.size} annotation(s)")
        }
    }

    fun lockDocumentWithPassword(doc: DocumentEntity, password: String) {
        if (password.length < 4) {
            emitMessage("Use at least 4 characters for AES-256 lock.")
            return
        }
        viewModelScope.launch {
            _isToolBusy.value = true
            try {
                val enc = SecurityBackupEngine.lockFileAes256(File(doc.filePath), password)
                repository.setPasswordLockState(doc.id, true, enc.absolutePath)
                closeReaderTab(doc.id)
                emitMessage("Locked \"${doc.title}\" with AES-256 encryption.")
            } catch (e: Exception) {
                emitMessage("Lock failed: ${e.localizedMessage}")
            } finally {
                _isToolBusy.value = false
            }
        }
    }

    fun unlockDocumentWithPassword(doc: DocumentEntity, password: String) {
        viewModelScope.launch {
            _isToolBusy.value = true
            try {
                val plain = SecurityBackupEngine.unlockFileAes256(File(doc.filePath), password)
                repository.setPasswordLockState(doc.id, false, plain.absolutePath)
                emitMessage("Unlocked \"${doc.title}\"!")
            } catch (_: Exception) {
                emitMessage("Incorrect password — decryption failed.")
            } finally {
                _isToolBusy.value = false
            }
        }
    }

    fun toggleDocumentFavorite(doc: DocumentEntity) {
        viewModelScope.launch { repository.setFavorite(doc.id, !doc.isFavorite) }
    }

    fun toggleDocumentBiometricLock(doc: DocumentEntity) {
        viewModelScope.launch {
            val next = !doc.isBiometricLocked
            repository.setBiometricLocked(doc.id, next)
            emitMessage(if (next) "Biometric lock enabled for \"${doc.title}\"" else "Biometric lock removed")
        }
    }

    fun removeDocumentFromRecent(doc: DocumentEntity) {
        viewModelScope.launch {
            repository.removeFromRecent(doc.id)
            emitMessage("Removed \"${doc.title}\" from Recent")
        }
    }

    fun deleteDocument(doc: DocumentEntity) {
        viewModelScope.launch {
            closeReaderTab(doc.id)
            settingsRepo.removePinnedDocument(doc.id)
            File(doc.filePath).delete()
            PdfCoreEngine.getOriginalBackupFile(appContext, doc.id).delete()
            repository.deleteDocument(doc.id)
            emitMessage("Deleted \"${doc.title}\"")
        }
    }

    fun printDocument(doc: DocumentEntity) {
        if (doc.format != DocFormat.PDF.name || doc.isPasswordLocked) {
            emitMessage("Direct print is available for unlocked PDF files.")
            return
        }
        val ok = PdfCoreEngine.printPdfDirect(appContext, doc)
        if (!ok) emitMessage("Could not launch Android Print Service.")
    }

    fun pinDocumentToHomeScreen(doc: DocumentEntity) {
        viewModelScope.launch {
            val coverBmp = _docThumbnails.value[doc.id]
                ?: if (doc.format == DocFormat.PDF.name && !doc.isPasswordLocked) {
                    PdfCoreEngine.renderPdfPage(File(doc.filePath), 0, targetWidthPx = 192)
                } else null
            val ok = PdfCoreEngine.pinDocumentToHomeScreen(appContext, doc, coverBmp)
            emitMessage(if (ok) "Added \"${doc.title}\" desktop shortcut" else "Launcher does not support pinned shortcuts.")
        }
    }

    // Settings updates
    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch {
        settingsRepo.setThemeMode(mode)
        reloadCurrentPageRendering()
    }
    fun setLanguage(lang: SupportedLanguage) = viewModelScope.launch { settingsRepo.setLanguage(lang) }
    fun setAutoAddVocabOnTap(enabled: Boolean) = viewModelScope.launch { settingsRepo.setAutoAddVocabOnTap(enabled) }
    fun setPdfScrollMode(mode: PdfScrollMode) = viewModelScope.launch {
        settingsRepo.setPdfScrollMode(mode)
        _readerState.update { it.copy(isDoublePageBookView = mode == PdfScrollMode.BOOK_SPREAD) }
        if (mode == PdfScrollMode.BOOK_SPREAD) {
            reloadCurrentPageRendering()
        }
    }
    fun setPdfColorFilter(mode: PdfColorFilterMode) = viewModelScope.launch { settingsRepo.setPdfColorFilter(mode) }
    fun setAmoledNightPdf(enabled: Boolean) = viewModelScope.launch { settingsRepo.setAmoledNightPdf(enabled) }
    fun setNightWarmth(warmth: Float) = viewModelScope.launch { settingsRepo.setNightWarmth(warmth) }
    fun setKindleMode(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setKindleMode(enabled)
        if (enabled && settings.value.pdfScrollMode == PdfScrollMode.VERTICAL_CONTINUOUS) {
            settingsRepo.setPdfScrollMode(PdfScrollMode.HORIZONTAL_SWIPE)
        }
        reloadCurrentPageRendering()
        emitMessage(
            if (enabled) "Kindle Mode ON: Warm Paper (#F4ECD8), Auto-Crop & Tap-to-Turn (long-press any word for vocabulary)"
            else "Kindle Mode OFF"
        )
    }
    fun setTapToTurn(enabled: Boolean) = viewModelScope.launch { settingsRepo.setTapToTurn(enabled) }
    fun setReflowFontSize(sp: Int) = viewModelScope.launch { settingsRepo.setReflowFontSize(sp) }
    fun setReflowLineSpacing(multiplier: Float) = viewModelScope.launch { settingsRepo.setReflowLineSpacing(multiplier) }
    fun setReflowUseSerif(useSerif: Boolean) = viewModelScope.launch { settingsRepo.setReflowUseSerif(useSerif) }
    fun setAutoCrop(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setAutoCrop(enabled)
        reloadCurrentPageRendering()
    }
    fun setContrastBoost(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setContrastBoost(enabled)
        reloadCurrentPageRendering()
    }
    fun setAutoScrollSpeed(speed: Float) = viewModelScope.launch { settingsRepo.setAutoScrollSpeed(speed) }
    fun setTtsSpeed(speed: Float) = viewModelScope.launch {
        settingsRepo.setTtsSpeed(speed)
        audiobookController.setSpeechRate(speed)
    }
    fun setAutoPageTurn(enabled: Boolean) = viewModelScope.launch { settingsRepo.setAutoPageTurn(enabled) }
    fun setSmartClean(enabled: Boolean) = viewModelScope.launch { settingsRepo.setSmartClean(enabled) }
    fun setBiometricGlobal(enabled: Boolean) = viewModelScope.launch { settingsRepo.setBiometricGlobal(enabled) }
    fun setGridView(enabled: Boolean) = viewModelScope.launch { settingsRepo.setGridView(enabled) }
    fun saveSignaturePreset(presetJson: String, isInitials: Boolean) = viewModelScope.launch {
        if (isInitials) {
            settingsRepo.setSavedInitialsJson(presetJson)
        } else {
            settingsRepo.setSavedSignatureJson(presetJson)
        }
    }
    fun setShowTranslateButton(visible: Boolean) = viewModelScope.launch { settingsRepo.setShowTranslateButton(visible) }
    fun setShowReflowButton(visible: Boolean) = viewModelScope.launch { settingsRepo.setShowReflowButton(visible) }
    fun setShowFullScreenButton(visible: Boolean) = viewModelScope.launch { settingsRepo.setShowFullScreenButton(visible) }
    fun setShowVocabButton(visible: Boolean) = viewModelScope.launch { settingsRepo.setShowVocabButton(visible) }
    fun setShowReadAloudButton(visible: Boolean) = viewModelScope.launch { settingsRepo.setShowReadAloudButton(visible) }
    fun setShowViewSettingsButton(visible: Boolean) = viewModelScope.launch { settingsRepo.setShowViewSettingsButton(visible) }
    fun setShowSearchButton(visible: Boolean) = viewModelScope.launch { settingsRepo.setShowSearchButton(visible) }
    fun setShowBookmarksButton(visible: Boolean) = viewModelScope.launch { settingsRepo.setShowBookmarksButton(visible) }
    fun reorderFolders(orderedFolders: List<String>) = viewModelScope.launch { settingsRepo.setFolderOrder(orderedFolders) }
    fun setDefaultZoom(zoom: Float) = viewModelScope.launch { settingsRepo.setDefaultZoom(zoom) }
    fun setMaxZoom(zoom: Float) = viewModelScope.launch { settingsRepo.setMaxZoom(zoom) }
    fun setShowZoomIndicator(show: Boolean) = viewModelScope.launch { settingsRepo.setShowZoomIndicator(show) }
    fun setCleanFullScreenMode(enabled: Boolean) = viewModelScope.launch { settingsRepo.setCleanFullScreenMode(enabled) }

    override fun onCleared() {
        super.onCleared()
        audiobookController.release()
        voiceNoteRecorder.stopPlayback()
        voiceNoteRecorder.stopRecording()
    }
}
