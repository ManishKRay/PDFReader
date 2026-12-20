package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

data class LinkedGoogleAccount(
    val email: String,
    val displayName: String = "",
    val photoUrl: String = ""
)

private val Context.folioDataStore by preferencesDataStore(name = "foliopdf_settings")

enum class PdfScrollMode(val label: String) {
    VERTICAL_CONTINUOUS("Vertical Scroll"),
    HORIZONTAL_SWIPE("Horizontal Swipe"),
    SINGLE_PAGE("Single Page"),
    BOOK_SPREAD("Double Page");

    companion object {
        fun fromName(name: String?): PdfScrollMode =
            entries.firstOrNull { it.name == name } ?: VERTICAL_CONTINUOUS
    }
}

enum class PdfColorFilterMode(val label: String) {
    NONE("Original"),
    SEPIA("Warm Sepia"),
    AMOLED_NIGHT("AMOLED Night");

    companion object {
        fun fromName(name: String?): PdfColorFilterMode =
            entries.firstOrNull { it.name == name } ?: NONE
    }
}

data class UserSettings(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val language: SupportedLanguage = SupportedLanguage.HINDI,
    val autoAddVocabOnTap: Boolean = false,
    val pdfScrollMode: PdfScrollMode = PdfScrollMode.VERTICAL_CONTINUOUS,
    val pdfColorFilter: PdfColorFilterMode = PdfColorFilterMode.NONE,
    val amoledNightPdf: Boolean = false,
    val nightWarmth: Float = 0.5f,
    val kindleModeEnabled: Boolean = false,
    val tapToTurnEnabled: Boolean = false,
    val reflowFontSizeSp: Int = 18,
    val reflowLineSpacing: Float = 1.55f,
    val reflowUseSerif: Boolean = true,
    val autoCropMargins: Boolean = false,
    val contrastBooster: Boolean = false,
    val autoScrollSpeed: Float = 1.0f,
    val ttsSpeed: Float = 1.0f,
    val ttsVoiceName: String = "",
    val autoPageTurnOnAudio: Boolean = true,
    val smartAudioTextCleaning: Boolean = true,
    val biometricGlobalEnabled: Boolean = false,
    val gridViewEnabled: Boolean = false,
    val pinnedFolders: Set<String> = emptySet(),
    val starredFolders: Set<String> = emptySet(),
    val pinnedDocumentIds: Set<String> = emptySet(),
    val folderTabs: List<String> = emptyList(),
    val folderOrder: List<String> = emptyList(),
    val syncedDriveFolders: Set<String> = emptySet(),
    val savedSignatureJson: String = "",
    val savedInitialsJson: String = "",
    val showTranslateButton: Boolean = true,
    val showReflowButton: Boolean = true,
    val showFullScreenButton: Boolean = true,
    val showVocabButton: Boolean = true,
    val showReadAloudButton: Boolean = true,
    val showViewSettingsButton: Boolean = true,
    val showSearchButton: Boolean = true,
    val showBookmarksButton: Boolean = true,
    val defaultZoom: Float = 1.0f,
    val maxZoom: Float = 8.0f,
    val showZoomIndicator: Boolean = false,
    val cleanFullScreenMode: Boolean = true,
    val linkedGoogleAccounts: List<LinkedGoogleAccount> = emptyList(),
    val activeGoogleAccountEmail: String = ""
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language_code")
        val AUTO_ADD_VOCAB_ON_TAP = booleanPreferencesKey("auto_add_vocab_on_tap")
        val PDF_SCROLL_MODE = stringPreferencesKey("pdf_scroll_mode")
        val PDF_COLOR_FILTER = stringPreferencesKey("pdf_color_filter")
        val AMOLED_NIGHT_PDF = booleanPreferencesKey("amoled_night_pdf")
        val NIGHT_WARMTH = floatPreferencesKey("night_warmth")
        val KINDLE_MODE = booleanPreferencesKey("kindle_mode")
        val TAP_TO_TURN = booleanPreferencesKey("tap_to_turn")
        val REFLOW_FONT_SP = intPreferencesKey("reflow_font_sp")
        val REFLOW_LINE_SPACING = floatPreferencesKey("reflow_line_spacing")
        val REFLOW_USE_SERIF = booleanPreferencesKey("reflow_use_serif")
        val AUTO_CROP = booleanPreferencesKey("auto_crop")
        val CONTRAST_BOOST = booleanPreferencesKey("contrast_boost")
        val AUTO_SCROLL_SPEED = floatPreferencesKey("auto_scroll_speed")
        val TTS_SPEED = floatPreferencesKey("tts_speed")
        val TTS_VOICE = stringPreferencesKey("tts_voice")
        val AUTO_PAGE_TURN = booleanPreferencesKey("auto_page_turn")
        val SMART_CLEAN = booleanPreferencesKey("smart_clean")
        val BIOMETRIC_GLOBAL = booleanPreferencesKey("biometric_global")
        val GRID_VIEW = booleanPreferencesKey("grid_view")
        val PINNED_FOLDERS = stringSetPreferencesKey("pinned_folders")
        val STARRED_FOLDERS = stringSetPreferencesKey("starred_folders")
        val PINNED_DOCUMENT_IDS = stringSetPreferencesKey("pinned_document_ids")
        val FOLDER_TABS = stringPreferencesKey("folder_tabs_json")
        val FOLDER_ORDER = stringPreferencesKey("folder_order_json")
        val SYNCED_DRIVE_FOLDERS = stringSetPreferencesKey("synced_drive_folders")
        val SAVED_SIGNATURE_JSON = stringPreferencesKey("saved_signature_json")
        val SAVED_INITIALS_JSON = stringPreferencesKey("saved_initials_json")
        val SHOW_TRANSLATE_BUTTON = booleanPreferencesKey("show_translate_button")
        val SHOW_REFLOW_BUTTON = booleanPreferencesKey("show_reflow_button")
        val SHOW_FULLSCREEN_BUTTON = booleanPreferencesKey("show_fullscreen_button")
        val SHOW_VOCAB_BUTTON = booleanPreferencesKey("show_vocab_button")
        val SHOW_READ_ALOUD_BUTTON = booleanPreferencesKey("show_read_aloud_button")
        val SHOW_VIEW_SETTINGS_BUTTON = booleanPreferencesKey("show_view_settings_button")
        val SHOW_SEARCH_BUTTON = booleanPreferencesKey("show_search_button")
        val SHOW_BOOKMARKS_BUTTON = booleanPreferencesKey("show_bookmarks_button")
        val DEFAULT_ZOOM = floatPreferencesKey("default_zoom")
        val MAX_ZOOM = floatPreferencesKey("max_zoom")
        val SHOW_ZOOM_INDICATOR = booleanPreferencesKey("show_zoom_indicator")
        val CLEAN_FULLSCREEN_MODE = booleanPreferencesKey("clean_fullscreen_mode")
        val LINKED_GOOGLE_ACCOUNTS = stringPreferencesKey("linked_google_accounts_json")
        val ACTIVE_GOOGLE_ACCOUNT = stringPreferencesKey("active_google_account_email")
    }

    val settingsFlow: Flow<UserSettings> = context.folioDataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: AppThemeMode.DARK.name
        val theme = AppThemeMode.entries.firstOrNull { it.name == themeStr } ?: AppThemeMode.DARK
        UserSettings(
            themeMode = theme,
            language = SupportedLanguage.fromCode(prefs[Keys.LANGUAGE] ?: SupportedLanguage.HINDI.code),
            autoAddVocabOnTap = prefs[Keys.AUTO_ADD_VOCAB_ON_TAP] ?: false,
            pdfScrollMode = PdfScrollMode.fromName(prefs[Keys.PDF_SCROLL_MODE]),
            pdfColorFilter = prefs[Keys.PDF_COLOR_FILTER]?.let { PdfColorFilterMode.fromName(it) }
                ?: if (prefs[Keys.AMOLED_NIGHT_PDF] == true) PdfColorFilterMode.AMOLED_NIGHT else PdfColorFilterMode.NONE,
            amoledNightPdf = prefs[Keys.AMOLED_NIGHT_PDF] ?: false,
            nightWarmth = prefs[Keys.NIGHT_WARMTH] ?: 0.5f,
            kindleModeEnabled = prefs[Keys.KINDLE_MODE] ?: false,
            tapToTurnEnabled = prefs[Keys.TAP_TO_TURN] ?: false,
            reflowFontSizeSp = prefs[Keys.REFLOW_FONT_SP] ?: 18,
            reflowLineSpacing = (prefs[Keys.REFLOW_LINE_SPACING] ?: 1.55f).coerceIn(1.2f, 2.2f),
            reflowUseSerif = prefs[Keys.REFLOW_USE_SERIF] ?: true,
            autoCropMargins = prefs[Keys.AUTO_CROP] ?: false,
            contrastBooster = prefs[Keys.CONTRAST_BOOST] ?: false,
            autoScrollSpeed = prefs[Keys.AUTO_SCROLL_SPEED] ?: 1.0f,
            ttsSpeed = prefs[Keys.TTS_SPEED] ?: 1.0f,
            ttsVoiceName = prefs[Keys.TTS_VOICE] ?: "",
            autoPageTurnOnAudio = prefs[Keys.AUTO_PAGE_TURN] ?: true,
            smartAudioTextCleaning = prefs[Keys.SMART_CLEAN] ?: true,
            biometricGlobalEnabled = prefs[Keys.BIOMETRIC_GLOBAL] ?: false,
            gridViewEnabled = prefs[Keys.GRID_VIEW] ?: false,
            pinnedFolders = prefs[Keys.PINNED_FOLDERS] ?: emptySet(),
            starredFolders = prefs[Keys.STARRED_FOLDERS] ?: emptySet(),
            pinnedDocumentIds = prefs[Keys.PINNED_DOCUMENT_IDS] ?: emptySet(),
            folderTabs = parseStringList(prefs[Keys.FOLDER_TABS]),
            folderOrder = parseStringList(prefs[Keys.FOLDER_ORDER]),
            syncedDriveFolders = prefs[Keys.SYNCED_DRIVE_FOLDERS] ?: emptySet(),
            savedSignatureJson = prefs[Keys.SAVED_SIGNATURE_JSON] ?: "",
            savedInitialsJson = prefs[Keys.SAVED_INITIALS_JSON] ?: "",
            showTranslateButton = prefs[Keys.SHOW_TRANSLATE_BUTTON] ?: true,
            showReflowButton = prefs[Keys.SHOW_REFLOW_BUTTON] ?: true,
            showFullScreenButton = prefs[Keys.SHOW_FULLSCREEN_BUTTON] ?: true,
            showVocabButton = prefs[Keys.SHOW_VOCAB_BUTTON] ?: true,
            showReadAloudButton = prefs[Keys.SHOW_READ_ALOUD_BUTTON] ?: true,
            showViewSettingsButton = prefs[Keys.SHOW_VIEW_SETTINGS_BUTTON] ?: true,
            showSearchButton = prefs[Keys.SHOW_SEARCH_BUTTON] ?: true,
            showBookmarksButton = prefs[Keys.SHOW_BOOKMARKS_BUTTON] ?: true,
            defaultZoom = (prefs[Keys.DEFAULT_ZOOM] ?: 1.0f).coerceIn(1.0f, 2.5f),
            maxZoom = (prefs[Keys.MAX_ZOOM] ?: 8.0f).coerceIn(2.5f, 10.0f),
            showZoomIndicator = prefs[Keys.SHOW_ZOOM_INDICATOR] ?: false,
            cleanFullScreenMode = prefs[Keys.CLEAN_FULLSCREEN_MODE] ?: true,
            linkedGoogleAccounts = parseLinkedAccounts(prefs[Keys.LINKED_GOOGLE_ACCOUNTS]),
            activeGoogleAccountEmail = prefs[Keys.ACTIVE_GOOGLE_ACCOUNT] ?: ""
        )
    }

    private fun parseStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val value = arr.optString(i, "").trim()
                    if (value.isNotEmpty() && value !in this) add(value)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeStringList(items: List<String>): String {
        val arr = JSONArray()
        items.distinct().forEach { arr.put(it) }
        return arr.toString()
    }

    private fun parseLinkedAccounts(raw: String?): List<LinkedGoogleAccount> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val email = obj.optString("email", "").trim()
                    if (email.isNotBlank()) {
                        add(
                            LinkedGoogleAccount(
                                email = email,
                                displayName = obj.optString("name", "").trim(),
                                photoUrl = obj.optString("photo", "").trim()
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeLinkedAccounts(list: List<LinkedGoogleAccount>): String {
        val arr = JSONArray()
        list.forEach { acc ->
            arr.put(
                JSONObject().apply {
                    put("email", acc.email)
                    put("name", acc.displayName)
                    put("photo", acc.photoUrl)
                }
            )
        }
        return arr.toString()
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.folioDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: SupportedLanguage) {
        context.folioDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setAutoAddVocabOnTap(enabled: Boolean) {
        context.folioDataStore.edit { it[Keys.AUTO_ADD_VOCAB_ON_TAP] = enabled }
    }

    suspend fun setPdfScrollMode(mode: PdfScrollMode) {
        context.folioDataStore.edit { it[Keys.PDF_SCROLL_MODE] = mode.name }
    }

    suspend fun setPdfColorFilter(mode: PdfColorFilterMode) {
        context.folioDataStore.edit {
            it[Keys.PDF_COLOR_FILTER] = mode.name
            it[Keys.AMOLED_NIGHT_PDF] = (mode == PdfColorFilterMode.AMOLED_NIGHT)
        }
    }

    suspend fun setAmoledNightPdf(enabled: Boolean) {
        context.folioDataStore.edit {
            it[Keys.AMOLED_NIGHT_PDF] = enabled
            it[Keys.PDF_COLOR_FILTER] = if (enabled) PdfColorFilterMode.AMOLED_NIGHT.name else PdfColorFilterMode.NONE.name
        }
    }

    suspend fun setNightWarmth(warmth: Float) {
        context.folioDataStore.edit { it[Keys.NIGHT_WARMTH] = warmth.coerceIn(0f, 1f) }
    }

    suspend fun setKindleMode(enabled: Boolean) {
        context.folioDataStore.edit {
            it[Keys.KINDLE_MODE] = enabled
            it[Keys.TAP_TO_TURN] = enabled
            it[Keys.AUTO_CROP] = enabled
            if (enabled) {
                it[Keys.PDF_COLOR_FILTER] = PdfColorFilterMode.SEPIA.name
                it[Keys.AMOLED_NIGHT_PDF] = false
                it[Keys.NIGHT_WARMTH] = 0.5f
            } else if (it[Keys.PDF_COLOR_FILTER] == PdfColorFilterMode.SEPIA.name) {
                it[Keys.PDF_COLOR_FILTER] = PdfColorFilterMode.NONE.name
            }
        }
    }

    suspend fun setTapToTurn(enabled: Boolean) {
        context.folioDataStore.edit { it[Keys.TAP_TO_TURN] = enabled }
    }

    suspend fun setReflowFontSize(sizeSp: Int) {
        context.folioDataStore.edit { it[Keys.REFLOW_FONT_SP] = sizeSp.coerceIn(13, 30) }
    }

    suspend fun setReflowLineSpacing(multiplier: Float) {
        context.folioDataStore.edit { it[Keys.REFLOW_LINE_SPACING] = multiplier.coerceIn(1.2f, 2.2f) }
    }

    suspend fun setReflowUseSerif(useSerif: Boolean) {
        context.folioDataStore.edit { it[Keys.REFLOW_USE_SERIF] = useSerif }
    }

    suspend fun setAutoCrop(enabled: Boolean) {
        context.folioDataStore.edit { it[Keys.AUTO_CROP] = enabled }
    }

    suspend fun setContrastBoost(enabled: Boolean) {
        context.folioDataStore.edit { it[Keys.CONTRAST_BOOST] = enabled }
    }

    suspend fun setAutoScrollSpeed(speed: Float) {
        context.folioDataStore.edit { it[Keys.AUTO_SCROLL_SPEED] = speed.coerceIn(0.4f, 3.0f) }
    }

    suspend fun setTtsSpeed(speed: Float) {
        context.folioDataStore.edit { it[Keys.TTS_SPEED] = speed.coerceIn(0.5f, 2.5f) }
    }

    suspend fun setTtsVoice(name: String) {
        context.folioDataStore.edit { it[Keys.TTS_VOICE] = name }
    }

    suspend fun setAutoPageTurn(enabled: Boolean) {
        context.folioDataStore.edit { it[Keys.AUTO_PAGE_TURN] = enabled }
    }

    suspend fun setSmartClean(enabled: Boolean) {
        context.folioDataStore.edit { it[Keys.SMART_CLEAN] = enabled }
    }

    suspend fun setBiometricGlobal(enabled: Boolean) {
        context.folioDataStore.edit { it[Keys.BIOMETRIC_GLOBAL] = enabled }
    }

    suspend fun setGridView(enabled: Boolean) {
        context.folioDataStore.edit { it[Keys.GRID_VIEW] = enabled }
    }

    suspend fun togglePinnedFolder(folderName: String) {
        context.folioDataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_FOLDERS] ?: emptySet()
            prefs[Keys.PINNED_FOLDERS] = if (folderName in current) current - folderName else current + folderName
        }
    }

    suspend fun setFolderPinned(folderName: String, pinned: Boolean) {
        context.folioDataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_FOLDERS] ?: emptySet()
            prefs[Keys.PINNED_FOLDERS] = if (pinned) current + folderName else current - folderName
        }
    }

    suspend fun saveSyncedDriveFolder(driveFolderId: String, localFolderName: String) {
        val encoded = "$driveFolderId|$localFolderName"
        context.folioDataStore.edit { prefs ->
            val current = prefs[Keys.SYNCED_DRIVE_FOLDERS] ?: emptySet()
            val filtered = current.filterNot { it.startsWith("$driveFolderId|") }.toSet()
            prefs[Keys.SYNCED_DRIVE_FOLDERS] = filtered + encoded
            val pinned = prefs[Keys.PINNED_FOLDERS] ?: emptySet()
            prefs[Keys.PINNED_FOLDERS] = pinned + localFolderName
        }
    }

    suspend fun toggleStarredFolder(folderName: String) {
        context.folioDataStore.edit { prefs ->
            val current = prefs[Keys.STARRED_FOLDERS] ?: emptySet()
            prefs[Keys.STARRED_FOLDERS] = if (folderName in current) current - folderName else current + folderName
        }
    }

    suspend fun togglePinnedDocument(docId: Long) {
        val key = docId.toString()
        context.folioDataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_DOCUMENT_IDS] ?: emptySet()
            prefs[Keys.PINNED_DOCUMENT_IDS] = if (key in current) current - key else current + key
        }
    }

    suspend fun removePinnedDocument(docId: Long) {
        val key = docId.toString()
        context.folioDataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_DOCUMENT_IDS] ?: emptySet()
            if (key in current) prefs[Keys.PINNED_DOCUMENT_IDS] = current - key
        }
    }

    suspend fun addFolderTab(folderName: String) {
        val trimmed = folderName.trim()
        if (trimmed.isEmpty()) return
        context.folioDataStore.edit { prefs ->
            val current = parseStringList(prefs[Keys.FOLDER_TABS])
            if (trimmed !in current) {
                prefs[Keys.FOLDER_TABS] = encodeStringList(current + trimmed)
            }
        }
    }

    suspend fun removeFolderTab(folderName: String) {
        context.folioDataStore.edit { prefs ->
            val current = parseStringList(prefs[Keys.FOLDER_TABS])
            prefs[Keys.FOLDER_TABS] = encodeStringList(current.filterNot { it == folderName })
        }
    }

    suspend fun setFolderOrder(orderedFolders: List<String>) {
        val cleaned = orderedFolders.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        context.folioDataStore.edit { prefs ->
            prefs[Keys.FOLDER_ORDER] = encodeStringList(cleaned)
        }
    }

    suspend fun removeFolderMetadata(localFolderName: String) {
        context.folioDataStore.edit { prefs ->
            val currentPinned = prefs[Keys.PINNED_FOLDERS] ?: emptySet()
            prefs[Keys.PINNED_FOLDERS] = currentPinned - localFolderName
            val currentStarred = prefs[Keys.STARRED_FOLDERS] ?: emptySet()
            prefs[Keys.STARRED_FOLDERS] = currentStarred - localFolderName
            val currentTabs = parseStringList(prefs[Keys.FOLDER_TABS])
            prefs[Keys.FOLDER_TABS] = encodeStringList(currentTabs.filterNot { it == localFolderName })
            val currentOrder = parseStringList(prefs[Keys.FOLDER_ORDER])
            prefs[Keys.FOLDER_ORDER] = encodeStringList(currentOrder.filterNot { it == localFolderName })
            val currentSynced = prefs[Keys.SYNCED_DRIVE_FOLDERS] ?: emptySet()
            prefs[Keys.SYNCED_DRIVE_FOLDERS] = currentSynced.filterNot {
                it.substringAfter('|', "") == localFolderName
            }.toSet()
        }
    }

    suspend fun setSavedSignatureJson(json: String) {
        context.folioDataStore.edit { it[Keys.SAVED_SIGNATURE_JSON] = json }
    }

    suspend fun setSavedInitialsJson(json: String) {
        context.folioDataStore.edit { it[Keys.SAVED_INITIALS_JSON] = json }
    }

    suspend fun setShowTranslateButton(visible: Boolean) {
        context.folioDataStore.edit { it[Keys.SHOW_TRANSLATE_BUTTON] = visible }
    }

    suspend fun setShowReflowButton(visible: Boolean) {
        context.folioDataStore.edit { it[Keys.SHOW_REFLOW_BUTTON] = visible }
    }

    suspend fun setShowFullScreenButton(visible: Boolean) {
        context.folioDataStore.edit { it[Keys.SHOW_FULLSCREEN_BUTTON] = visible }
    }

    suspend fun setShowVocabButton(visible: Boolean) {
        context.folioDataStore.edit { it[Keys.SHOW_VOCAB_BUTTON] = visible }
    }

    suspend fun setShowReadAloudButton(visible: Boolean) {
        context.folioDataStore.edit { it[Keys.SHOW_READ_ALOUD_BUTTON] = visible }
    }

    suspend fun setShowViewSettingsButton(visible: Boolean) {
        context.folioDataStore.edit { it[Keys.SHOW_VIEW_SETTINGS_BUTTON] = visible }
    }

    suspend fun setShowSearchButton(visible: Boolean) {
        context.folioDataStore.edit { it[Keys.SHOW_SEARCH_BUTTON] = visible }
    }

    suspend fun setShowBookmarksButton(visible: Boolean) {
        context.folioDataStore.edit { it[Keys.SHOW_BOOKMARKS_BUTTON] = visible }
    }

    suspend fun setDefaultZoom(zoom: Float) {
        context.folioDataStore.edit { it[Keys.DEFAULT_ZOOM] = zoom.coerceIn(1.0f, 2.5f) }
    }

    suspend fun setMaxZoom(zoom: Float) {
        context.folioDataStore.edit { it[Keys.MAX_ZOOM] = zoom.coerceIn(2.5f, 10.0f) }
    }

    suspend fun setShowZoomIndicator(show: Boolean) {
        context.folioDataStore.edit { it[Keys.SHOW_ZOOM_INDICATOR] = show }
    }

    suspend fun setCleanFullScreenMode(enabled: Boolean) {
        context.folioDataStore.edit { it[Keys.CLEAN_FULLSCREEN_MODE] = enabled }
    }

    suspend fun upsertLinkedGoogleAccount(account: LinkedGoogleAccount, makeActive: Boolean = true) {
        val cleanEmail = account.email.trim()
        if (cleanEmail.isBlank()) return
        context.folioDataStore.edit { prefs ->
            val current = parseLinkedAccounts(prefs[Keys.LINKED_GOOGLE_ACCOUNTS]).toMutableList()
            val idx = current.indexOfFirst { it.email.equals(cleanEmail, ignoreCase = true) }
            val merged = if (idx >= 0) {
                val existing = current[idx]
                LinkedGoogleAccount(
                    email = cleanEmail,
                    displayName = account.displayName.ifBlank { existing.displayName },
                    photoUrl = account.photoUrl.ifBlank { existing.photoUrl }
                )
            } else {
                account.copy(email = cleanEmail)
            }
            if (idx >= 0) current[idx] = merged else current.add(merged)
            prefs[Keys.LINKED_GOOGLE_ACCOUNTS] = serializeLinkedAccounts(current)
            if (makeActive) {
                prefs[Keys.ACTIVE_GOOGLE_ACCOUNT] = cleanEmail
            }
        }
    }

    suspend fun setActiveGoogleAccountEmail(email: String) {
        context.folioDataStore.edit { it[Keys.ACTIVE_GOOGLE_ACCOUNT] = email.trim() }
    }

    suspend fun removeLinkedGoogleAccount(email: String): String {
        var nextActive = ""
        context.folioDataStore.edit { prefs ->
            val remaining = parseLinkedAccounts(prefs[Keys.LINKED_GOOGLE_ACCOUNTS])
                .filterNot { it.email.equals(email.trim(), ignoreCase = true) }
            prefs[Keys.LINKED_GOOGLE_ACCOUNTS] = serializeLinkedAccounts(remaining)
            val currentActive = prefs[Keys.ACTIVE_GOOGLE_ACCOUNT] ?: ""
            nextActive = if (currentActive.equals(email.trim(), ignoreCase = true)) {
                remaining.firstOrNull()?.email ?: ""
            } else {
                currentActive
            }
            prefs[Keys.ACTIVE_GOOGLE_ACCOUNT] = nextActive
        }
        return nextActive
    }
}
