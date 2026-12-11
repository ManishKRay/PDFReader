package com.example

import android.Manifest
import android.app.Activity
import android.app.ActivityManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Abc
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.data.DocumentEntity
import com.example.engine.GoogleDriveEngine
import com.example.engine.SecurityBackupEngine
import com.example.ui.AiAssistantBottomSheet
import com.example.ui.AudiobookBottomSheet
import com.example.ui.HomeLibraryScreen
import com.example.ui.ReaderWorkspaceScreen
import com.example.ui.SettingsScreen
import androidx.compose.material3.MaterialTheme
import com.example.ui.ToolsHubScreen
import com.example.ui.VocabVaultScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.FolioPdfTheme
import com.example.viewmodel.FolioViewModel
import com.example.viewmodel.LibraryFilter
import com.example.viewmodel.MainDestination
import java.io.File

class MainActivity : FragmentActivity() {

    private var pendingLaunchIntentState = mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        pendingLaunchIntentState.value = intent
        enableEdgeToEdge()

        setContent {
            val vm: FolioViewModel = viewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()
            val incomingIntent by pendingLaunchIntentState

            LaunchedEffect(incomingIntent) {
                incomingIntent?.let {
                    handleIncomingIntent(it, vm)
                    pendingLaunchIntentState.value = null
                }
            }

            FolioPdfTheme(themeMode = settings.themeMode) {
                FolioAppShell(
                    activity = this,
                    viewModel = vm
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingLaunchIntentState.value = intent
    }

    private fun handleIncomingIntent(intent: Intent?, vm: FolioViewModel) {
        if (intent == null) return
        val folderExtra = intent.getStringExtra("open_folder")
        if (!folderExtra.isNullOrBlank()) {
            vm.openFolderDirectly(folderExtra)
            return
        }
        if (intent.getStringExtra("open_tab") == "vault") {
            vm.navigateTo(MainDestination.VAULT)
            return
        }
        val docId = intent.getLongExtra("doc_id", -1L)
        if (docId > 0L) {
            vm.openDocumentInReader(docId)
            return
        }
        if (intent.action == Intent.ACTION_VIEW) {
            intent.data?.let { uri -> vm.importDocuments(listOf(uri)) }
        }
    }

    internal fun launchDocumentInNewWindow(docId: Long) {
        val winIntent = Intent(this, MainActivity::class.java).apply {
            action = "com.example.ACTION_OPEN_DOCUMENT"
            data = Uri.parse("foliopdf://document/$docId")
            putExtra("doc_id", docId)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_DOCUMENT or
                    Intent.FLAG_ACTIVITY_MULTIPLE_TASK or
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT
            )
        }
        startActivity(winIntent)
    }

    internal fun launchNewAppWindow() {
        val winIntent = Intent(this, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            data = Uri.parse("foliopdf://window/${System.currentTimeMillis()}")
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_DOCUMENT or
                    Intent.FLAG_ACTIVITY_MULTIPLE_TASK or
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT
            )
        }
        startActivity(winIntent)
    }
}

@Composable
private fun FolioAppShell(
    activity: FragmentActivity,
    viewModel: FolioViewModel
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val destination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val allDocs by viewModel.allDocuments.collectAsStateWithLifecycle()
    val filteredDocs by viewModel.filteredDocuments.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val libraryFilter by viewModel.libraryFilter.collectAsStateWithLifecycle()
    val selectedFolder by viewModel.selectedFolder.collectAsStateWithLifecycle()
    val multiSelectIds by viewModel.multiSelectIds.collectAsStateWithLifecycle()
    val readerState by viewModel.readerState.collectAsStateWithLifecycle()
    val annotations by viewModel.activeAnnotations.collectAsStateWithLifecycle()
    val bookmarks by viewModel.activeBookmarks.collectAsStateWithLifecycle()
    val voiceNotes by viewModel.activeVoiceNotes.collectAsStateWithLifecycle()
    val chatMessages by viewModel.activeChatMessages.collectAsStateWithLifecycle()
    val aiPanelState by viewModel.aiPanelState.collectAsStateWithLifecycle()
    val wordLookup by viewModel.wordLookup.collectAsStateWithLifecycle()
    val vocabWords by viewModel.allVocabWords.collectAsStateWithLifecycle()
    val audioState by viewModel.audiobookState.collectAsStateWithLifecycle()
    val isToolBusy by viewModel.isToolBusy.collectAsStateWithLifecycle()
    val docThumbnails by viewModel.docThumbnails.collectAsStateWithLifecycle()
    val savedScrollOffsets by viewModel.savedScrollOffsets.collectAsStateWithLifecycle()
    val returnToReaderFromVocab by viewModel.returnToReaderFromVocab.collectAsStateWithLifecycle()
    val compareResult by viewModel.compareResult.collectAsStateWithLifecycle()
    val downloadedFontIds by viewModel.downloadedFontIds.collectAsStateWithLifecycle()
    val downloadingFontId by viewModel.downloadingFontId.collectAsStateWithLifecycle()
    val driveState by viewModel.driveState.collectAsStateWithLifecycle()
    val vocabOnlineLookup by viewModel.vocabOnlineLookup.collectAsStateWithLifecycle()

    var showAiSheet by remember { mutableStateOf(false) }
    var showAudiobookSheet by remember { mutableStateOf(false) }
    var pendingScanBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cameraCaptureFile by remember { mutableStateOf<File?>(null) }
    var pendingImageTarget by remember { mutableStateOf<Triple<Int, Float, Float>>(Triple(-1, 0.5f, 0.45f)) }
    var pendingSigImageTarget by remember { mutableStateOf<Triple<Int, Float, Float>>(Triple(-1, 0.5f, 0.65f)) }
    var voiceSearchQuery by remember { mutableStateOf("") }

    // Collect snackbar messages
    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // BackHandler: cleanly steps back across Reader, Vocabulary, Drive subfolders, Folders, and tabs
    val canHandleLibraryBack = destination == MainDestination.LIBRARY &&
        (selectedFolder != null || (libraryFilter == LibraryFilter.DRIVE && driveState.breadcrumbs.size > 1))
    BackHandler(enabled = destination != MainDestination.LIBRARY || pendingScanBitmap != null || canHandleLibraryBack) {
        if (pendingScanBitmap != null) {
            pendingScanBitmap = null
        } else {
            viewModel.navigateBackFromDestination()
        }
    }

    // Zero-Permission Storage Access Framework picker for PDF, DOCX, XLSX, PPTX, EPUB, TXT
    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.importDocuments(uris)
    }

    // Zero-Permission Storage Access Framework folder tree picker
    val folderTreeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        treeUri?.let { uri ->
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            viewModel.importFolderFromTreeUri(uri)
        }
    }

    // Google Drive OAuth Authorization launcher (Play Services Identity)
    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            try {
                val authResult = Identity.getAuthorizationClient(activity)
                    .getAuthorizationResultFromIntent(result.data)
                val token = authResult.accessToken
                if (!token.isNullOrBlank()) {
                    viewModel.onDriveAccessTokenAcquired(token)
                } else {
                    viewModel.onDriveAuthFailed("Could not obtain Google Drive access token.")
                }
            } catch (e: Exception) {
                viewModel.onDriveAuthFailed("Google Drive sign-in failed: ${e.localizedMessage ?: "unknown"}")
            }
        } else {
            viewModel.onDriveAuthFailed("Google Drive sign-in cancelled.")
        }
    }

    val launchGoogleDriveAuth: () -> Unit = {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(GoogleDriveEngine.DRIVE_SCOPE)))
            .build()
        Identity.getAuthorizationClient(activity)
            .authorize(request)
            .addOnSuccessListener { authResult ->
                if (authResult.hasResolution()) {
                    val intentSender = authResult.pendingIntent?.intentSender
                    if (intentSender != null) {
                        driveAuthLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
                    } else {
                        viewModel.onDriveAuthFailed("Google Drive consent screen unavailable.")
                    }
                } else {
                    val token = authResult.accessToken
                    if (!token.isNullOrBlank()) {
                        viewModel.onDriveAccessTokenAcquired(token)
                    } else {
                        viewModel.onDriveAuthFailed("No access token returned by Google Drive.")
                    }
                }
            }
            .addOnFailureListener { e ->
                viewModel.onDriveAuthFailed("Google Sign-In failed: ${e.localizedMessage ?: "Check Google Play Services"}")
            }
    }

    // Silently restore an already-authorized Google Drive token on launch so Drive PDFs
    // automatically sync highlights across devices without interrupting the user.
    LaunchedEffect(Unit) {
        try {
            val silentRequest = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(GoogleDriveEngine.DRIVE_SCOPE)))
                .build()
            Identity.getAuthorizationClient(activity)
                .authorize(silentRequest)
                .addOnSuccessListener { authResult ->
                    val token = if (!authResult.hasResolution()) authResult.accessToken else null
                    if (!token.isNullOrBlank()) {
                        viewModel.onDriveAccessTokenAcquired(token, silent = true)
                    }
                }
        } catch (_: Exception) {
            // Silent check; user can still connect explicitly from Drive tab anytime
        }
    }

    // Voice Search Launcher for In-PDF Search Bar
    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                voiceSearchQuery = spoken
            }
        }
    }

    val launchVoiceSearch: () -> Unit = {
        val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Find in document")
        }
        try {
            voiceSearchLauncher.launch(speechIntent)
        } catch (_: Exception) {
            viewModel.emitMessage("Voice search is not available on this device.")
        }
    }

    // Zero-Permission Android Photo Picker for Images-to-PDF
    val imagesToPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.convertImagesToPdf(uris, "Photo_Document")
    }

    // Zero-Permission Android Photo Picker for inserting photo into PDF Editor at tapped spot
    val insertEditorImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            val (pIdx, x, y) = pendingImageTarget
            viewModel.insertImageAnnotationFromUri(it, pIdx, x, y)
        }
    }

    // Zero-Permission Android Photo Picker for importing signature photo (auto-transparent background)
    val insertSignatureImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            val (pIdx, x, y) = pendingSigImageTarget
            viewModel.insertSignatureImageFromUri(it, pIdx, x, y)
        }
    }

    // Zero-Permission Photo Picker for Perspective Scan Fix
    val galleryScanLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            context.contentResolver.openInputStream(it)?.use { stream ->
                pendingScanBitmap = BitmapFactory.decodeStream(stream)
                viewModel.navigateTo(MainDestination.TOOLS)
            }
        }
    }

    // Camera capture launcher
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = cameraCaptureFile
        if (success && file != null && file.exists()) {
            pendingScanBitmap = BitmapFactory.decodeFile(file.absolutePath)
            viewModel.navigateTo(MainDestination.TOOLS)
        }
    }

    val launchCameraScan = {
        val outFile = File(context.cacheDir, "scan_${System.currentTimeMillis()}.jpg")
        cameraCaptureFile = outFile
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        takePictureLauncher.launch(uri)
    }

    // Runtime Dangerous Permission Launchers (CAMERA, RECORD_AUDIO, POST_NOTIFICATIONS)
    val cameraPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCameraScan() else viewModel.emitMessage("Camera permission denied. Use Photo Perspective from gallery instead.")
    }

    val audioPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.toggleVoiceNoteRecording() else viewModel.emitMessage("Microphone permission is needed for Voice Notes.")
    }

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        showAudiobookSheet = true
    }

    val requestCameraWithPermission = {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launchCameraScan()
        } else {
            cameraPermLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val requestVoiceRecordWithPermission = {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            viewModel.toggleVoiceNoteRecording()
        } else {
            audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val openDocumentGuarded: (DocumentEntity) -> Unit = { doc ->
        viewModel.openDocumentInReader(doc.id)
    }

    val openDocumentInNewWindowGuarded: (DocumentEntity) -> Unit = { doc ->
        (activity as? MainActivity)?.launchDocumentInNewWindow(doc.id)
    }

    // Label each OS multi-window task with the currently open PDF title so Android Recents / Split-Screen shows each PDF clearly
    val activeDocTitle = remember(allDocs, readerState.activeDocId, destination) {
        if (destination == MainDestination.READER) {
            allDocs.firstOrNull { it.id == readerState.activeDocId }?.title ?: "FolioPDF"
        } else "FolioPDF"
    }
    LaunchedEffect(activeDocTitle) {
        @Suppress("DEPRECATION")
        activity.setTaskDescription(ActivityManager.TaskDescription(activeDocTitle))
    }

    // 4 clean bottom tabs (Reader tab removed; Vocabulary placed right in between Home & Tools)
    val navItems = listOf(
        Triple(MainDestination.LIBRARY, "Home", Icons.Default.Home),
        Triple(MainDestination.VAULT, "Vocabulary", Icons.Default.Abc),
        Triple(MainDestination.TOOLS, "Tools", Icons.Default.Apps),
        Triple(MainDestination.SETTINGS, "Settings", Icons.Default.Settings)
    )

    val isFullScreenActive = destination == MainDestination.READER && readerState.isFullScreenReader
    // Hide the app navigation bar whenever a PDF is open in the Reader
    val hideMainNavBar = destination == MainDestination.READER || isFullScreenActive

    val isLightSystemBars = settings.themeMode == AppThemeMode.LIGHT || settings.themeMode == AppThemeMode.SEPIA
    DisposableEffect(isFullScreenActive, isLightSystemBars) {
        val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.isAppearanceLightStatusBars = isLightSystemBars
        controller.isAppearanceLightNavigationBars = isLightSystemBars
        if (isFullScreenActive) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    if (isFullScreenActive) {
        BackHandler {
            viewModel.toggleFullScreenReader()
        }
    }

    val launchDocumentPicker: () -> Unit = {
        docPickerLauncher.launch(
            arrayOf(
                "application/pdf",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                "application/epub+zip",
                "text/plain"
            )
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = if (isFullScreenActive) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail && !hideMainNavBar) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 0.dp
                    ) {
                        navItems.forEach { (dest, label, icon) ->
                            NavigationBarItem(
                                selected = destination == dest,
                                onClick = { viewModel.navigateTo(dest) },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && !hideMainNavBar) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        navItems.forEach { (dest, label, icon) ->
                            NavigationRailItem(
                                selected = destination == dest,
                                onClick = { viewModel.navigateTo(dest) },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    val launchAiAction: (() -> Unit) -> Unit = { action ->
                        viewModel.ensureActiveDocumentForAi()
                        showAiSheet = true
                        action()
                    }
                    when (destination) {
                        MainDestination.LIBRARY -> HomeLibraryScreen(
                            documents = filteredDocs,
                            docThumbnails = docThumbnails,
                            searchQuery = searchQuery,
                            activeFilter = libraryFilter,
                            selectedFolder = selectedFolder,
                            multiSelectIds = multiSelectIds,
                            settings = settings,
                            driveState = driveState,
                            onRequestThumbnail = viewModel::requestDocumentThumbnail,
                            onSearchChange = viewModel::setSearchQuery,
                            onFilterChange = viewModel::setLibraryFilter,
                            onSelectFolder = viewModel::selectFolder,
                            onToggleGridView = viewModel::setGridView,
                            onOpenDocument = openDocumentGuarded,
                            onOpenDocumentInNewWindow = openDocumentInNewWindowGuarded,
                            onToggleMultiSelect = viewModel::toggleMultiSelect,
                            onClearMultiSelect = viewModel::clearMultiSelect,
                            onOpenSelectedInWindows = {
                                val ids = multiSelectIds.toList()
                                viewModel.clearMultiSelect()
                                if (ids.isNotEmpty()) {
                                    viewModel.openDocumentInReader(ids.first())
                                    ids.drop(1).forEach { docId ->
                                        (activity as? MainActivity)?.launchDocumentInNewWindow(docId)
                                    }
                                }
                            },
                            onImportPicker = launchDocumentPicker,
                            onPickDeviceFolder = { folderTreeLauncher.launch(null) },
                            onConnectGoogleDrive = launchGoogleDriveAuth,
                            onDisconnectGoogleDrive = viewModel::disconnectGoogleDrive,
                            onOpenDriveFolder = viewModel::openDriveFolder,
                            onDriveBreadcrumbClick = viewModel::navigateDriveBreadcrumb,
                            onRefreshDriveFolder = viewModel::refreshCurrentDriveFolder,
                            onOpenDriveFile = viewModel::openDriveFile,
                            onSyncDriveFolder = viewModel::syncGoogleDriveFolder,
                            onTogglePinFolder = viewModel::togglePinFolder,
                            onAddFolderHomeShortcut = viewModel::pinFolderToAndroidHomeScreen,
                            onRemoveFolder = viewModel::removeFolder,
                            onResyncDriveFolder = { folder ->
                                viewModel.resyncLocalDriveFolder(folder, launchGoogleDriveAuth)
                            },
                            isSyncedDriveFolder = { folder ->
                                viewModel.getSyncedDriveFolderId(folder) != null
                            },
                            onToggleFavorite = viewModel::toggleDocumentFavorite,
                            onRemoveFromRecent = viewModel::removeDocumentFromRecent,
                            onLockPassword = viewModel::lockDocumentWithPassword,
                            onUnlockPassword = viewModel::unlockDocumentWithPassword,
                            onPinToHome = viewModel::pinDocumentToHomeScreen,
                            onPrint = viewModel::printDocument,
                            onDelete = viewModel::deleteDocument
                        )

                        MainDestination.READER -> ReaderWorkspaceScreen(
                            allDocuments = allDocs,
                            readerState = readerState,
                            annotations = annotations,
                            bookmarks = bookmarks,
                            voiceNotes = voiceNotes,
                            settings = settings,
                            audioState = audioState,
                            wordLookup = wordLookup,
                            savedScrollOffset = readerState.activeDocId?.let { savedScrollOffsets[it] },
                            voiceSearchQuery = voiceSearchQuery,
                            onConsumeVoiceSearch = { voiceSearchQuery = "" },
                            onLaunchVoiceSearch = launchVoiceSearch,
                            onGoToPage = viewModel::goToPage,
                            onVisiblePageChanged = viewModel::onVisiblePageChanged,
                            onSaveScrollPosition = viewModel::saveReaderScrollPosition,
                            onStartReadAloud = viewModel::startAudiobookForActivePage,
                            onToggleAudioPlayPause = { viewModel.audiobookController.togglePlayPause() },
                            onAudioPrevSentence = { viewModel.audiobookController.prevSentence() },
                            onAudioNextSentence = { viewModel.audiobookController.nextSentence() },
                            onAudioSpeedChange = viewModel::setTtsSpeed,
                            onAudioStop = { viewModel.audiobookController.stop() },
                            onRequestPageBitmap = viewModel::requestPageBitmap,
                            onSetPdfScrollMode = viewModel::setPdfScrollMode,
                            onSetPdfColorFilter = viewModel::setPdfColorFilter,
                            onToggleWholeViewTranslation = { viewModel.toggleWholeViewTranslation() },
                            onChangeWholeViewTranslationLang = viewModel::changeWholeViewTranslationLanguage,
                            onTranslateAllPages = viewModel::translateAllPagesInWholeView,
                            onEnsurePageTranslated = viewModel::ensurePageTranslated,
                            onToggleFullScreenAmoledNight = viewModel::toggleFullScreenAmoledNight,
                            onToggleFullScreenReader = viewModel::toggleFullScreenReader,
                            onSetNightWarmth = viewModel::setNightWarmth,
                            onToggleKindleMode = viewModel::setKindleMode,
                            onToggleTapToTurn = viewModel::setTapToTurn,
                            onOpenNewWindow = { (activity as? MainActivity)?.launchNewAppWindow() },
                            onToggleReflow = viewModel::toggleReflowMode,
                            onToggleAutoCrop = viewModel::setAutoCrop,
                            onToggleContrast = viewModel::setContrastBoost,
                            onToggleAutoScroll = viewModel::toggleAutoScroll,
                            onRunOcr = viewModel::runOcrOnCurrentPage,
                            onOpenAiSheet = { showAiSheet = true },
                            onRunAiSummary = { launchAiAction(viewModel::runAiSummary) },
                            onRunAiStudyGuide = { launchAiAction(viewModel::runAiStudyGuide) },
                            onRunAiMindMap = { launchAiAction(viewModel::runAiMindMap) },
                            onRunAiQuiz = { launchAiAction(viewModel::runAiQuiz) },
                            onRunAiPodcast = { launchAiAction(viewModel::runAiPodcast) },
                            onOpenAudiobookSheet = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    showAudiobookSheet = true
                                }
                            },
                            onToggleFavoriteActive = viewModel::toggleDocumentFavorite,
                            onOpenToolSection = viewModel::openToolSection,
                            onCloseToolSection = viewModel::requestCloseToolSection,
                            onSaveEditsToPdf = { viewModel.confirmSaveEditsToPdf(closeAfter = false) },
                            onConfirmSaveEditsAndClose = { viewModel.confirmSaveEditsToPdf(closeAfter = true) },
                            onDismissSaveEditPrompt = viewModel::dismissSaveEditPrompt,
                            onDiscardUnsavedEdits = viewModel::discardUnsavedEditsAndClose,
                            onSelectEditorTool = viewModel::setEditorTool,
                            onSelectEditorColor = viewModel::setEditorColor,
                            onSelectStrokeWidth = viewModel::setStrokeWidth,
                            onToggleSnapToShape = viewModel::toggleSnapToShape,
                            onUndoAnnotation = viewModel::undoLastAnnotation,
                            onAddAnnotation = viewModel::addAnnotation,
                            onUpdateAnnotation = viewModel::updateAnnotation,
                            onDeleteAnnotation = viewModel::deleteAnnotation,
                            onEraseNear = viewModel::eraseNearPoint,
                            onSampleTextEditTarget = viewModel::sampleTextEditTarget,
                            onCreateInlineTextEditAt = viewModel::createInlineTextEditAt,
                            onEnsurePageWordBoxes = viewModel::ensurePageWordBoxes,
                            onAddTextMarkup = viewModel::addTextMarkupFromGesture,
                            downloadedFontIds = downloadedFontIds,
                            downloadingFontId = downloadingFontId,
                            onDownloadFont = viewModel::downloadPdfFont,
                            onInsertImageAt = { pageIdx, x, y ->
                                pendingImageTarget = Triple(pageIdx, x, y)
                                insertEditorImageLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onPickSignatureImageAt = { pageIdx, x, y ->
                                pendingSigImageTarget = Triple(pageIdx, x, y)
                                insertSignatureImageLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onRunSmartRedact = viewModel::runSmartRedactOnActivePage,
                            onToggleVoiceRecord = requestVoiceRecordWithPermission,
                            onPlayVoiceNote = viewModel::playOrStopVoiceNote,
                            onDeleteVoiceNote = viewModel::deleteVoiceNote,
                            onAddBookmark = viewModel::addBookmark,
                            onDeleteBookmark = viewModel::deleteBookmark,
                            onFlattenPdf = viewModel::flattenActivePdf,
                            onExportHighlights = viewModel::exportActiveHighlights,
                            onExportAs = viewModel::convertAndSharePdf,
                            onCompressActivePdf = { doc -> viewModel.compressDocument(doc, 72) },
                            onCombineFiles = viewModel::mergeDocuments,
                            onSetPasswordActivePdf = viewModel::lockDocumentWithPassword,
                            onSaveCopy = viewModel::saveCopyOfActiveDocument,
                            onSaveToGoogleDrive = { viewModel.saveActiveDocumentToGoogleDrive(launchGoogleDriveAuth) },
                            onPrintActive = viewModel::printDocument,
                            onPdfPageTap = viewModel::onPdfPageTap,
                            onToggleTapVocab = viewModel::toggleTapVocabEnabled,
                            onWordTap = viewModel::lookupTappedWord,
                            onSaveWordLookup = viewModel::saveCurrentWordLookup,
                            onDismissWordLookup = viewModel::dismissWordLookup,
                            onOpenVocabularyTab = viewModel::openVocabularyFromReader,
                            onSpeakWord = { viewModel.audiobookController.speakSingleWord(it) },
                            onBackFromReader = viewModel::navigateBackFromDestination
                        )

                        MainDestination.VAULT -> {
                            val activeReaderDoc = allDocs.firstOrNull { it.id == readerState.activeDocId }
                            val resumeLabel = if (returnToReaderFromVocab && activeReaderDoc != null) {
                                "${activeReaderDoc.title} (Page ${activeReaderDoc.currentPage + 1})"
                            } else null
                            VocabVaultScreen(
                                words = vocabWords,
                                language = settings.language,
                                onlineLookup = vocabOnlineLookup,
                                resumePdfLabel = resumeLabel,
                                onResumePdf = if (resumeLabel != null) {
                                    { viewModel.navigateBackFromDestination() }
                                } else null,
                                onLookupOnline = viewModel::lookupWordOnlineForVocab,
                                onClearOnlineLookup = viewModel::clearVocabOnlineLookup,
                                onRefreshWordOnline = viewModel::refreshVocabWordOnline,
                                onSpeakWord = { viewModel.audiobookController.speakSingleWord(it) },
                                onSaveWord = viewModel::saveWordToVault,
                                onReviewSpacedRep = viewModel::reviewVocabSpacedRepetition,
                                onDeleteWord = viewModel::deleteVocabWord,
                                onExport = viewModel::exportVocabulary
                            )
                        }

                        MainDestination.TOOLS -> ToolsHubScreen(
                            documents = allDocs,
                            isBusy = isToolBusy,
                            pendingScanBitmap = pendingScanBitmap,
                            compareResult = compareResult,
                            onClearCompareResult = viewModel::clearCompareResult,
                            onLaunchCameraScan = requestCameraWithPermission,
                            onPickImageForPerspectiveScan = {
                                galleryScanLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onDismissScanPreview = { pendingScanBitmap = null },
                            onConfirmScanPerspective = { bmp, corners, enhance, title ->
                                pendingScanBitmap = null
                                viewModel.saveScannedPerspectivePdf(bmp, corners, enhance, title)
                            },
                            onPickImagesToPdf = {
                                imagesToPdfLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onMergePdfs = viewModel::mergeDocuments,
                            onOrganizeOrSplit = viewModel::organizeOrSplitDocument,
                            onCompressPdf = viewModel::compressDocument,
                            onConvertPdf = viewModel::convertAndSharePdf,
                            onApplyWatermark = viewModel::applyWatermark,
                            onApplyHeaderFooter = viewModel::applyHeaderFooter,
                            onApplyBatesNumbering = viewModel::applyBatesNumbering,
                            onCompareDocuments = viewModel::compareTwoDocuments,
                            onLockPassword = viewModel::lockDocumentWithPassword,
                            onUnlockPassword = viewModel::unlockDocumentWithPassword,
                            onCreateZipBackup = viewModel::createAndShareZipBackup,
                            onLaunchAiAssistant = { launchAiAction {} },
                            onLaunchAiSummary = { launchAiAction(viewModel::runAiSummary) },
                            onLaunchStudyGuide = { launchAiAction(viewModel::runAiStudyGuide) },
                            onLaunchMindMap = { launchAiAction(viewModel::runAiMindMap) },
                            onLaunchQuiz = { launchAiAction(viewModel::runAiQuiz) },
                            onLaunchPodcast = { launchAiAction(viewModel::runAiPodcast) },
                            onOpenReaderEdit = {
                                viewModel.ensureActiveDocumentForAi()
                                viewModel.navigateTo(MainDestination.READER)
                            },
                            onOpenReflowReader = {
                                viewModel.ensureActiveDocumentForAi()
                                if (!readerState.isReflowMode) viewModel.toggleReflowMode()
                                viewModel.navigateTo(MainDestination.READER)
                            },
                            onOpenReadAloud = {
                                viewModel.ensureActiveDocumentForAi()
                                showAudiobookSheet = true
                            },
                            onOpenVocabFlashcards = { viewModel.navigateTo(MainDestination.VAULT) }
                        )

                        MainDestination.SETTINGS -> SettingsScreen(
                            settings = settings,
                            onSetTheme = viewModel::setThemeMode,
                            onSetLanguage = viewModel::setLanguage,
                            onSetAutoAddVocab = viewModel::setAutoAddVocabOnTap,
                            onSetPdfScrollMode = viewModel::setPdfScrollMode,
                            onSetPdfColorFilter = viewModel::setPdfColorFilter,
                            onSetNightWarmth = viewModel::setNightWarmth,
                            onSetReflowFontSize = viewModel::setReflowFontSize,
                            onSetAutoScrollSpeed = viewModel::setAutoScrollSpeed
                        )
                    }
                }
            }
        }
    }

    if (showAiSheet) {
        val activeTitle = allDocs.firstOrNull { it.id == readerState.activeDocId }?.title ?: "Document"
        AiAssistantBottomSheet(
            documentTitle = activeTitle,
            language = settings.language,
            chatMessages = chatMessages,
            aiState = aiPanelState,
            onDismiss = { showAiSheet = false },
            onSendQuestion = viewModel::sendAiChatQuestion,
            onSummarize = viewModel::runAiSummary,
            onSimplify = viewModel::runAiSimplify,
            onTranslate = viewModel::runAiTranslate,
            onExtractKeyWords = viewModel::runAiExtractKeyWords,
            onStudyGuide = viewModel::runAiStudyGuide,
            onMindMap = viewModel::runAiMindMap,
            onQuiz = viewModel::runAiQuiz,
            onPodcast = viewModel::runAiPodcast,
            onSaveExtractedWord = { kw ->
                viewModel.saveWordToVault(
                    kw.word, kw.partOfSpeech, kw.englishMeaning, kw.translatedMeaning, kw.topicTag, kw.exampleSentence
                )
            },
            onClearChat = viewModel::clearChatHistory,
            onClearResult = viewModel::clearAiPanelState
        )
    }

    if (showAudiobookSheet) {
        val activeDoc = allDocs.firstOrNull { it.id == readerState.activeDocId }
        val coverBmp = activeDoc?.id?.let { docThumbnails[it] } ?: readerState.currentPageBitmap
        AudiobookBottomSheet(
            audioState = audioState,
            settings = settings,
            documentTitleFallback = activeDoc?.title.orEmpty(),
            coverBitmap = coverBmp,
            onOpenAiAssistant = { showAiSheet = true },
            onDismiss = { showAudiobookSheet = false },
            onStartPageRead = viewModel::startAudiobookForActivePage,
            onTogglePlayPause = { viewModel.audiobookController.togglePlayPause() },
            onPrevSentence = { viewModel.audiobookController.prevSentence() },
            onNextSentence = { viewModel.audiobookController.nextSentence() },
            onJumpToSentence = { viewModel.audiobookController.jumpToSentence(it) },
            onStop = { viewModel.audiobookController.stop() },
            onSpeedChange = viewModel::setTtsSpeed,
            onPitchChange = { viewModel.audiobookController.setSpeechPitch(it) },
            onSelectVoiceModule = { viewModel.audiobookController.selectVoiceModule(it) },
            onPreviewVoice = { viewModel.audiobookController.previewCurrentVoice() },
            onSelectVoice = { viewModel.audiobookController.selectVoice(it) },
            onSleepTimerSelect = { viewModel.audiobookController.setSleepTimerMinutes(it) },
            onToggleAutoPageTurn = viewModel::setAutoPageTurn,
            onToggleSmartClean = viewModel::setSmartClean
        )
    }
}
