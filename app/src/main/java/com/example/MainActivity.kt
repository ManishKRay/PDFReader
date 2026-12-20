package com.example

import android.Manifest
import android.app.Activity
import android.app.ActivityManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.UserRecoverableAuthException
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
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
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.DocumentEntity
import com.example.engine.GoogleDriveEngine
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

class MainActivity : FragmentActivity() {

    private var pendingLaunchIntentState = mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
    val activeFolderTab by viewModel.activeFolderTab.collectAsStateWithLifecycle()
    val multiSelectIds by viewModel.multiSelectIds.collectAsStateWithLifecycle()
    val readerState by viewModel.readerState.collectAsStateWithLifecycle()
    val annotations by viewModel.activeAnnotations.collectAsStateWithLifecycle()
    val bookmarks by viewModel.activeBookmarks.collectAsStateWithLifecycle()
    val voiceNotes by viewModel.activeVoiceNotes.collectAsStateWithLifecycle()
    val wordLookup by viewModel.wordLookup.collectAsStateWithLifecycle()
    val vocabWords by viewModel.allVocabWords.collectAsStateWithLifecycle()
    val audioState by viewModel.audiobookState.collectAsStateWithLifecycle()
    val isToolBusy by viewModel.isToolBusy.collectAsStateWithLifecycle()
    val docThumbnails by viewModel.docThumbnails.collectAsStateWithLifecycle()
    val savedScrollOffsets by viewModel.savedScrollOffsets.collectAsStateWithLifecycle()
    val returnToReaderFromVocab by viewModel.returnToReaderFromVocab.collectAsStateWithLifecycle()
    val downloadedFontIds by viewModel.downloadedFontIds.collectAsStateWithLifecycle()
    val downloadingFontId by viewModel.downloadingFontId.collectAsStateWithLifecycle()
    val driveState by viewModel.driveState.collectAsStateWithLifecycle()
    val vocabOnlineLookup by viewModel.vocabOnlineLookup.collectAsStateWithLifecycle()

    var showAudiobookSheet by remember { mutableStateOf(false) }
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
    BackHandler(enabled = destination != MainDestination.LIBRARY || canHandleLibraryBack) {
        viewModel.navigateBackFromDestination()
    }

    // Zero-Permission Storage Access Framework picker for PDF, DOCX, XLSX, PPTX, EPUB, TXT
    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.importDocuments(uris)
    }

    // Zero-Permission SAF picker to upload PDF(s) directly to Google Drive Backup/FolioPDF
    var pendingDriveUploadAuthAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val driveUploadPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.uploadDevicePdfUrisToBackupDrive(uris) {
                pendingDriveUploadAuthAction?.invoke()
            }
        }
    }

    // Zero-Permission Storage Access Framework folder tree picker (supports adding folder or adding as top tab)
    var pendingAddAsFolderTab by remember { mutableStateOf(false) }
    val folderTreeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        val asTab = pendingAddAsFolderTab
        pendingAddAsFolderTab = false
        treeUri?.let { uri ->
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            viewModel.importFolderFromTreeUri(uri, addAsTab = asTab)
        }
    }

    // Helper to explain SHA-1 / OAuth Console mismatch cleanly if Play Services rejects the APK signature
    val formatDriveConsoleMismatchError: (Int, String?) -> String = { code, rawMsg ->
        val actualSha1 = getAppSigningSha1(activity)
        val expectedSha1 = "D1:06:A9:FC:61:F6:8B:07:CD:1E:96:61:24:14:E2:BD:94:CB:62:2F"
        val isMismatch = actualSha1.isNotBlank() && !actualSha1.equals(expectedSha1, ignoreCase = true)
        when {
            isMismatch ->
                "APK signing key mismatch (code $code). Installed APK SHA-1:\n$actualSha1\n\nRebuild using the repo's debug.keystore.base64 (or register this SHA-1 for ${activity.packageName} in Google Cloud Console)."
            rawMsg?.contains("UNREGISTERED_ON_API_CONSOLE", ignoreCase = true) == true || code == 10 ->
                "Google Cloud OAuth client not recognized (code $code). Package: ${activity.packageName}\nSHA-1: ${actualSha1.ifBlank { "unknown" }}\nVerify Android OAuth client & Google Drive API in Google Cloud Console."
            code == 7 -> "Network error while signing in to Google Drive."
            code == 16 || code == 12501 -> "Google Drive sign-in cancelled."
            else -> "Google Drive sign-in error (code $code): ${rawMsg ?: "try again"}"
        }
    }

    var pendingLegacyDriveAccount by remember { mutableStateOf<android.accounts.Account?>(null) }
    var pendingLegacyDisplayName by remember { mutableStateOf("") }
    var pendingLegacyPhotoUrl by remember { mutableStateOf("") }
    var pendingAuthAccountEmail by remember { mutableStateOf("") }

    val legacyDriveConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { consentRes ->
        val acct = pendingLegacyDriveAccount
        if (consentRes.resultCode == Activity.RESULT_OK && acct != null) {
            activity.lifecycleScope.launch {
                val tokenResult = withContext(Dispatchers.IO) {
                    runCatching {
                        GoogleAuthUtil.getToken(activity, acct, "oauth2:${GoogleDriveEngine.DRIVE_SCOPE}")
                    }
                }
                val token = tokenResult.getOrNull()
                if (!token.isNullOrBlank()) {
                    viewModel.onDriveAccessTokenAcquired(
                        accessToken = token,
                        accountEmail = acct.name,
                        displayName = pendingLegacyDisplayName,
                        photoUrl = pendingLegacyPhotoUrl
                    )
                } else {
                    val err = tokenResult.exceptionOrNull()
                    viewModel.onDriveAuthFailed(
                        formatDriveConsoleMismatchError(8, err?.localizedMessage)
                    )
                }
            }
        } else {
            viewModel.onDriveAuthFailed("Google Drive sign-in cancelled.")
        }
    }

    @Suppress("DEPRECATION")
    val legacyDriveSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        try {
            val account = GoogleSignIn.getSignedInAccountFromIntent(res.data).getResult(ApiException::class.java)
            val androidAccount = account?.account
            if (androidAccount == null) {
                viewModel.onDriveAuthFailed("Could not read Google account for Drive.")
                return@rememberLauncherForActivityResult
            }
            val acctEmail = account.email?.trim().orEmpty().ifBlank { androidAccount.name }
            val acctName = account.displayName?.trim().orEmpty()
            val acctPhoto = account.photoUrl?.toString().orEmpty()
            pendingLegacyDriveAccount = androidAccount
            pendingLegacyDisplayName = acctName
            pendingLegacyPhotoUrl = acctPhoto
            activity.lifecycleScope.launch {
                val tokenRes = withContext(Dispatchers.IO) {
                    runCatching {
                        GoogleAuthUtil.getToken(activity, androidAccount, "oauth2:${GoogleDriveEngine.DRIVE_SCOPE}")
                    }
                }
                tokenRes.onSuccess { token ->
                    if (token.isNotBlank()) {
                        viewModel.onDriveAccessTokenAcquired(
                            accessToken = token,
                            accountEmail = acctEmail,
                            displayName = acctName,
                            photoUrl = acctPhoto
                        )
                    } else {
                        viewModel.onDriveAuthFailed("No access token returned by Google Drive.")
                    }
                }.onFailure { err ->
                    if (err is UserRecoverableAuthException && err.intent != null) {
                        legacyDriveConsentLauncher.launch(err.intent!!)
                    } else {
                        viewModel.onDriveAuthFailed(formatDriveConsoleMismatchError(8, err.localizedMessage))
                    }
                }
            }
        } catch (e: ApiException) {
            viewModel.onDriveAuthFailed(formatDriveConsoleMismatchError(e.statusCode, e.statusMessage))
        } catch (e: Exception) {
            viewModel.onDriveAuthFailed("Google Drive sign-in failed: ${e.localizedMessage ?: "unknown"}")
        }
    }

    @Suppress("DEPRECATION")
    val launchLegacyGoogleDriveSignIn: (Boolean) -> Unit = { forceAccountPicker ->
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(GoogleDriveEngine.DRIVE_SCOPE))
            .build()
        val client = GoogleSignIn.getClient(activity, gso)
        if (forceAccountPicker) {
            // Clearing the single-slot client session forces Android's full Google Account Picker
            // so the user can pick any account or add unlimited additional Google accounts.
            client.signOut().addOnCompleteListener {
                legacyDriveSignInLauncher.launch(client.signInIntent)
            }
        } else {
            legacyDriveSignInLauncher.launch(client.signInIntent)
        }
    }

    val launchAddGoogleAccount: () -> Unit = {
        launchLegacyGoogleDriveSignIn(true)
    }

    // Google Drive OAuth Authorization launcher (Play Services Identity, with automatic GoogleSignIn fallback)
    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val requestedEmail = pendingAuthAccountEmail
        pendingAuthAccountEmail = ""
        if (result.data != null) {
            try {
                val authResult = Identity.getAuthorizationClient(activity)
                    .getAuthorizationResultFromIntent(result.data)
                val token = authResult.accessToken
                if (!token.isNullOrBlank()) {
                    viewModel.onDriveAccessTokenAcquired(
                        accessToken = token,
                        accountEmail = requestedEmail
                    )
                } else if (result.resultCode == Activity.RESULT_OK) {
                    viewModel.onDriveAuthFailed("Could not obtain Google Drive access token.")
                } else {
                    viewModel.onDriveAuthFailed("Google Drive sign-in cancelled.")
                }
            } catch (e: ApiException) {
                val isConsoleErr = e.statusCode == 8 || e.statusCode == 10 ||
                    e.statusMessage?.contains("UNREGISTERED_ON_API_CONSOLE", ignoreCase = true) == true
                if (isConsoleErr) {
                    launchLegacyGoogleDriveSignIn(true)
                } else {
                    viewModel.onDriveAuthFailed(formatDriveConsoleMismatchError(e.statusCode, e.statusMessage))
                }
            } catch (e: Exception) {
                viewModel.onDriveAuthFailed("Google Drive sign-in failed: ${e.localizedMessage ?: "unknown"}")
            }
        } else {
            viewModel.onDriveAuthFailed("Google Drive sign-in cancelled.")
        }
    }

    val authorizeSpecificGoogleAccount: (String, Boolean) -> Unit = { email, silentOnly ->
        val cleanEmail = email.trim()
        val androidAcct = if (cleanEmail.isNotBlank()) android.accounts.Account(cleanEmail, "com.google") else null
        val fallbackDirectToken: () -> Unit = {
            if (!silentOnly) {
                if (androidAcct == null) {
                    launchLegacyGoogleDriveSignIn(true)
                } else {
                    val known = settings.linkedGoogleAccounts.firstOrNull {
                        it.email.equals(cleanEmail, ignoreCase = true)
                    }
                    pendingLegacyDriveAccount = androidAcct
                    pendingLegacyDisplayName = known?.displayName.orEmpty()
                    pendingLegacyPhotoUrl = known?.photoUrl.orEmpty()
                    activity.lifecycleScope.launch {
                        val tokenRes = withContext(Dispatchers.IO) {
                            runCatching {
                                GoogleAuthUtil.getToken(activity, androidAcct, "oauth2:${GoogleDriveEngine.DRIVE_SCOPE}")
                            }
                        }
                        tokenRes.onSuccess { token ->
                            if (token.isNotBlank()) {
                                viewModel.onDriveAccessTokenAcquired(
                                    accessToken = token,
                                    accountEmail = cleanEmail,
                                    displayName = known?.displayName.orEmpty(),
                                    photoUrl = known?.photoUrl.orEmpty()
                                )
                            } else {
                                launchLegacyGoogleDriveSignIn(true)
                            }
                        }.onFailure { err ->
                            if (err is UserRecoverableAuthException && err.intent != null) {
                                legacyDriveConsentLauncher.launch(err.intent!!)
                            } else {
                                launchLegacyGoogleDriveSignIn(true)
                            }
                        }
                    }
                }
            }
        }

        val reqBuilder = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(GoogleDriveEngine.DRIVE_SCOPE)))
        if (androidAcct != null) {
            reqBuilder.setAccount(androidAcct)
        }
        Identity.getAuthorizationClient(activity)
            .authorize(reqBuilder.build())
            .addOnSuccessListener { authResult ->
                if (authResult.hasResolution()) {
                    if (!silentOnly) {
                        val intentSender = authResult.pendingIntent?.intentSender
                        if (intentSender != null) {
                            pendingAuthAccountEmail = cleanEmail
                            driveAuthLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
                        } else {
                            fallbackDirectToken()
                        }
                    }
                } else {
                    val token = authResult.accessToken
                    if (!token.isNullOrBlank()) {
                        viewModel.onDriveAccessTokenAcquired(
                            accessToken = token,
                            accountEmail = cleanEmail,
                            silent = silentOnly
                        )
                    } else if (!silentOnly) {
                        fallbackDirectToken()
                    }
                }
            }
            .addOnFailureListener {
                if (!silentOnly) {
                    fallbackDirectToken()
                }
            }
    }

    val switchGoogleAccount: (String) -> Unit = { email ->
        if (!viewModel.trySwitchToCachedGoogleAccount(email)) {
            authorizeSpecificGoogleAccount(email, false)
        }
    }

    val removeGoogleAccount: (String) -> Unit = { email ->
        viewModel.removeLinkedGoogleAccount(email) { nextEmail ->
            authorizeSpecificGoogleAccount(nextEmail, false)
        }
    }

    val launchGoogleDriveAuth: () -> Unit = {
        val activeEmail = settings.activeGoogleAccountEmail
        // Always try modern Play Services Identity AuthorizationClient first (even with blank email)
        // and fall back cleanly to GoogleSignIn if needed.
        authorizeSpecificGoogleAccount(activeEmail, false)
    }

    // Silently restore the user's active Google Drive account on launch so Drive PDFs
    // automatically sync highlights across devices without interrupting the user.
    var didRestoreSilentDrive by remember { mutableStateOf(false) }
    LaunchedEffect(settings.activeGoogleAccountEmail) {
        if (didRestoreSilentDrive) return@LaunchedEffect
        didRestoreSilentDrive = true
        try {
            val preferredEmail = settings.activeGoogleAccountEmail
            if (preferredEmail.isNotBlank()) {
                authorizeSpecificGoogleAccount(preferredEmail, true)
            } else {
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

    // Runtime Dangerous Permission Launchers (RECORD_AUDIO, POST_NOTIFICATIONS)
    val audioPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.toggleVoiceNoteRecording() else viewModel.emitMessage("Microphone permission is needed for Voice Notes.")
    }

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.audiobookController.refreshNotificationIfActive()
        showAudiobookSheet = true
    }

    val readAloudNotifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.audiobookController.refreshNotificationIfActive()
    }

    val ensureReadAloudNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            readAloudNotifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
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
    DisposableEffect(isFullScreenActive, isLightSystemBars, readerState.showWordActionMenu, wordLookup != null) {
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
            if (!isFullScreenActive) {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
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
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { snackbarData ->
                    Snackbar(
                        snackbarData = snackbarData,
                        shape = RoundedCornerShape(14.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        actionColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .border(
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                RoundedCornerShape(14.dp)
                            )
                    )
                }
            },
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
                    when (destination) {
                        MainDestination.LIBRARY -> HomeLibraryScreen(
                            documents = filteredDocs,
                            docThumbnails = docThumbnails,
                            searchQuery = searchQuery,
                            activeFilter = libraryFilter,
                            selectedFolder = selectedFolder,
                            activeFolderTab = activeFolderTab,
                            multiSelectIds = multiSelectIds,
                            settings = settings,
                            driveState = driveState,
                            onRequestThumbnail = viewModel::requestDocumentThumbnail,
                            onSearchChange = viewModel::setSearchQuery,
                            onFilterChange = viewModel::setLibraryFilter,
                            onSelectFolder = viewModel::selectFolder,
                            onSelectFolderTab = viewModel::selectFolderTab,
                            onAddFolderTabFromStorage = {
                                pendingAddAsFolderTab = true
                                folderTreeLauncher.launch(null)
                            },
                            onToggleFolderTab = { folder ->
                                if (folder in settings.folderTabs) viewModel.removeFolderTab(folder)
                                else viewModel.addFolderTab(folder)
                            },
                            onRemoveFolderTab = viewModel::removeFolderTab,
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
                            onPickDeviceFolder = {
                                pendingAddAsFolderTab = false
                                folderTreeLauncher.launch(null)
                            },
                            onConnectGoogleDrive = launchGoogleDriveAuth,
                            onAddGoogleAccount = launchAddGoogleAccount,
                            onSwitchGoogleAccount = switchGoogleAccount,
                            onRemoveGoogleAccount = removeGoogleAccount,
                            onDisconnectGoogleDrive = viewModel::disconnectGoogleDrive,
                            onOpenDriveFolder = viewModel::openDriveFolder,
                            onDriveBreadcrumbClick = viewModel::navigateDriveBreadcrumb,
                            onRefreshDriveFolder = viewModel::refreshCurrentDriveFolder,
                            onOpenDriveFile = viewModel::openDriveFile,
                            onSyncDriveFolder = viewModel::syncGoogleDriveFolder,
                            onUploadDocumentToDrive = { doc ->
                                viewModel.uploadDocumentToBackupDrive(doc, launchGoogleDriveAuth)
                            },
                            onUploadDevicePdfToDrive = {
                                pendingDriveUploadAuthAction = launchGoogleDriveAuth
                                driveUploadPickerLauncher.launch(arrayOf("application/pdf"))
                            },
                            onTogglePinFolder = viewModel::togglePinFolder,
                            onToggleStarFolder = viewModel::toggleStarFolder,
                            onReorderFolders = viewModel::reorderFolders,
                            onTogglePinDocument = viewModel::togglePinDocument,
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
                            onDelete = viewModel::deleteDocument,
                            allDocuments = allDocs,
                            onPickImagesToPdf = {
                                imagesToPdfLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            voiceSearchQuery = voiceSearchQuery,
                            onConsumeVoiceSearch = { voiceSearchQuery = "" },
                            onLaunchVoiceSearch = launchVoiceSearch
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
                            onStartReadAloud = {
                                ensureReadAloudNotificationPermission()
                                viewModel.startAudiobookForActivePage()
                            },
                            onToggleAudioPlayPause = { viewModel.audiobookController.togglePlayPause() },
                            onAudioPrevSentence = { viewModel.audiobookController.prevSentence() },
                            onAudioNextSentence = { viewModel.audiobookController.nextSentence() },
                            onAudioSpeedChange = viewModel::setTtsSpeed,
                            onAudioStop = { viewModel.audiobookController.stop() },
                            onRequestPageBitmap = viewModel::requestPageBitmap,
                            onRequestZoomedPageBitmap = viewModel::requestZoomedPageBitmap,
                            onClearZoomedPageBitmap = viewModel::clearZoomedPageBitmap,
                            onRequestZoomedPageTile = viewModel::requestZoomedPageTile,
                            onClearZoomedPageTile = viewModel::clearZoomedPageTile,
                            onSetPdfScrollMode = viewModel::setPdfScrollMode,
                            onSetPdfColorFilter = viewModel::setPdfColorFilter,
                            onToggleWholeViewTranslation = { viewModel.toggleWholeViewTranslation() },
                            onChangeWholeViewTranslationLang = viewModel::changeWholeViewTranslationLanguage,
                            onEnsurePageTranslated = viewModel::ensurePageTranslated,
                            onToggleFullScreenAmoledNight = viewModel::toggleFullScreenAmoledNight,
                            onToggleFullScreenReader = viewModel::toggleFullScreenReader,
                            onSetNightWarmth = viewModel::setNightWarmth,
                            onToggleKindleMode = viewModel::setKindleMode,
                            onToggleTapToTurn = viewModel::setTapToTurn,
                            onOpenNewWindow = { (activity as? MainActivity)?.launchNewAppWindow() },
                            onToggleReflow = viewModel::toggleReflowMode,
                            onEnsurePageReflow = viewModel::ensurePageReflowText,
                            onSetReflowFontSize = viewModel::setReflowFontSize,
                            onSetReflowLineSpacing = viewModel::setReflowLineSpacing,
                            onSetReflowUseSerif = viewModel::setReflowUseSerif,
                            onToggleAutoCrop = viewModel::setAutoCrop,
                            onToggleContrast = viewModel::setContrastBoost,
                            onToggleAutoScroll = viewModel::toggleAutoScroll,
                            onSetAutoScrollSpeed = viewModel::setAutoScrollSpeed,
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
                            onExportHighlights = viewModel::exportActiveHighlights,
                            onSetPasswordActivePdf = viewModel::lockDocumentWithPassword,
                            onSaveCopy = viewModel::saveCopyOfActiveDocument,
                            onSaveToGoogleDrive = { viewModel.saveActiveDocumentToGoogleDrive(launchGoogleDriveAuth) },
                            onPrintActive = viewModel::printDocument,
                            onPdfPageTap = viewModel::onPdfPageTap,
                            onPdfWordLongPress = viewModel::onPdfWordLongPress,
                            onSetWordSelectionRange = viewModel::setWordSelectionRange,
                            onAdjustWordSelection = viewModel::adjustWordSelection,
                            onExpandWordSelectionToSentence = viewModel::expandWordSelectionToSentence,
                            onAddMarkupForSelectedWords = viewModel::addMarkupForSelectedWords,
                            onDismissWordActionMenu = viewModel::dismissWordActionMenu,
                            onDefineSelectedWord = viewModel::defineSelectedWord,
                            onStartReadAloudFromWord = { pageIdx, wordBox, fallbackWord ->
                                ensureReadAloudNotificationPermission()
                                viewModel.startAudiobookFromSelectedWord(pageIdx, wordBox, fallbackWord)
                            },
                            onCopyWordText = { wordText ->
                                val cleanText = wordText.trim()
                                if (cleanText.isNotEmpty()) {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("PDF Text", cleanText))
                                    val preview = if (cleanText.length > 42) cleanText.take(42) + "…" else cleanText
                                    viewModel.emitMessage("Copied \"$preview\"")
                                }
                            },
                            onSearchSelectedTextOnWeb = { selectedText ->
                                val query = selectedText.trim()
                                if (query.isNotEmpty()) {
                                    val encoded = java.net.URLEncoder.encode(query, "UTF-8")
                                    val searchUri = Uri.parse("https://www.google.com/search?q=$encoded")
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, searchUri).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        )
                                    }.onFailure {
                                        viewModel.emitMessage("No web browser app available.")
                                    }
                                }
                            },
                            onToggleTapVocab = viewModel::toggleTapVocabEnabled,
                            onWordTap = viewModel::lookupTappedWord,
                            onSaveWordLookup = viewModel::saveCurrentWordLookup,
                            onDismissWordLookup = viewModel::dismissWordLookup,
                            onOpenVocabularyTab = viewModel::openVocabularyFromReader,
                            onSpeakWord = { viewModel.audiobookController.speakSingleWord(it) },
                            onSaveSignaturePreset = viewModel::saveSignaturePreset,
                            onOpenSettingsTab = { viewModel.navigateTo(MainDestination.SETTINGS) },
                            onSearchDocument = viewModel::searchInActiveDocument,
                            onStepSearchMatch = viewModel::stepDocumentSearchMatch,
                            onClearDocumentSearch = viewModel::clearDocumentSearch,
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
                            onPickImagesToPdf = {
                                imagesToPdfLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onOrganizeOrSplit = viewModel::organizeOrSplitDocument,
                            onConvertPdf = viewModel::convertAndSharePdf,
                            onLockPassword = viewModel::lockDocumentWithPassword,
                            onUnlockPassword = viewModel::unlockDocumentWithPassword,
                            onOpenReaderEdit = {
                                viewModel.ensureActiveDocumentSelected()
                                viewModel.navigateTo(MainDestination.READER)
                            },
                            onOpenReflowReader = {
                                viewModel.ensureActiveDocumentSelected()
                                if (!readerState.isReflowMode) viewModel.toggleReflowMode()
                                viewModel.navigateTo(MainDestination.READER)
                            },
                            onOpenReadAloud = {
                                viewModel.ensureActiveDocumentSelected()
                                showAudiobookSheet = true
                            },
                            onOpenVocabFlashcards = { viewModel.navigateTo(MainDestination.VAULT) }
                        )

                        MainDestination.SETTINGS -> SettingsScreen(
                            settings = settings,
                            activeGoogleEmail = driveState.activeAccountEmail.ifBlank { settings.activeGoogleAccountEmail },
                            isGoogleConnected = driveState.isConnected,
                            onAddGoogleAccount = launchAddGoogleAccount,
                            onSwitchGoogleAccount = switchGoogleAccount,
                            onRemoveGoogleAccount = removeGoogleAccount,
                            onSetTheme = viewModel::setThemeMode,
                            onSetLanguage = viewModel::setLanguage,
                            onSetAutoAddVocab = viewModel::setAutoAddVocabOnTap,
                            onSetShowTranslateButton = viewModel::setShowTranslateButton,
                            onSetShowReflowButton = viewModel::setShowReflowButton,
                            onSetShowFullScreenButton = viewModel::setShowFullScreenButton,
                            onSetShowVocabButton = viewModel::setShowVocabButton,
                            onSetShowReadAloudButton = viewModel::setShowReadAloudButton,
                            onSetShowViewSettingsButton = viewModel::setShowViewSettingsButton,
                            onSetShowSearchButton = viewModel::setShowSearchButton,
                            onSetShowBookmarksButton = viewModel::setShowBookmarksButton,
                            onSetDefaultZoom = viewModel::setDefaultZoom,
                            onSetMaxZoom = viewModel::setMaxZoom,
                            onSetShowZoomIndicator = viewModel::setShowZoomIndicator,
                            onSetCleanFullScreenMode = viewModel::setCleanFullScreenMode
                        )
                    }
                }
            }
        }
    }

    if (showAudiobookSheet) {
        val activeDoc = allDocs.firstOrNull { it.id == readerState.activeDocId }
        val coverBmp = activeDoc?.id?.let { docThumbnails[it] } ?: readerState.currentPageBitmap
        AudiobookBottomSheet(
            audioState = audioState,
            settings = settings,
            documentTitleFallback = activeDoc?.title.orEmpty(),
            coverBitmap = coverBmp,
            onDismiss = { showAudiobookSheet = false },
            onStartPageRead = {
                ensureReadAloudNotificationPermission()
                viewModel.startAudiobookForActivePage()
            },
            onTogglePlayPause = { viewModel.audiobookController.togglePlayPause() },
            onPrevSentence = { viewModel.audiobookController.prevSentence() },
            onNextSentence = { viewModel.audiobookController.nextSentence() },
            onJumpToSentence = { viewModel.audiobookController.jumpToSentence(it) },
            onStop = { viewModel.audiobookController.stop() },
            onSpeedChange = viewModel::setTtsSpeed,
            onPitchChange = { viewModel.audiobookController.setSpeechPitch(it) },
            onResetNaturalTone = { viewModel.audiobookController.resetNaturalTone() },
            onToggleStudioHdVoices = { viewModel.audiobookController.setPreferStudioHdVoices(it) },
            onToggleAutoMatchLanguage = { viewModel.audiobookController.setAutoMatchHindiEnglish(it) },
            onSelectVoiceModule = { viewModel.audiobookController.selectVoiceModule(it) },
            onPreviewVoiceModule = { viewModel.audiobookController.previewVoiceModule(it) },
            onPreviewVoice = { viewModel.audiobookController.previewCurrentVoice() },
            onRefreshVoices = { viewModel.audiobookController.refreshAvailableVoices() },
            onSelectVoice = { viewModel.audiobookController.selectVoice(it) },
            onSleepTimerSelect = { viewModel.audiobookController.setSleepTimerMinutes(it) },
            onToggleAutoPageTurn = viewModel::setAutoPageTurn,
            onToggleSmartClean = viewModel::setSmartClean
        )
    }
}

private fun getAppSigningSha1(context: Context): String {
    return try {
        val pm = context.packageManager
        val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo
            val sigs = if (signingInfo?.hasMultipleSigners() == true) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo?.signingCertificateHistory
            }
            sigs?.firstOrNull()?.toByteArray()
        } else {
            @Suppress("DEPRECATION")
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            @Suppress("DEPRECATION")
            info.signatures?.firstOrNull()?.toByteArray()
        }
        if (certBytes == null) return ""
        val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
        digest.joinToString(":") { b -> "%02X".format(b) }
    } catch (_: Exception) {
        ""
    }
}
