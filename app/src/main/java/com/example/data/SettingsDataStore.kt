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
    val syncedDriveFolders: Set<String> = emptySet()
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
        val SYNCED_DRIVE_FOLDERS = stringSetPreferencesKey("synced_drive_folders")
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
            syncedDriveFolders = prefs[Keys.SYNCED_DRIVE_FOLDERS] ?: emptySet()
        )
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

    suspend fun removeFolderMetadata(localFolderName: String) {
        context.folioDataStore.edit { prefs ->
            val currentPinned = prefs[Keys.PINNED_FOLDERS] ?: emptySet()
            prefs[Keys.PINNED_FOLDERS] = currentPinned - localFolderName
            val currentSynced = prefs[Keys.SYNCED_DRIVE_FOLDERS] ?: emptySet()
            prefs[Keys.SYNCED_DRIVE_FOLDERS] = currentSynced.filterNot {
                it.substringAfter('|', "") == localFolderName
            }.toSet()
        }
    }
}
