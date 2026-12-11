# FolioPDF

**FolioPDF** is an Android PDF reader, inline PDF editor, translator, vocabulary vault, and Google Drive-synced document library built with **Kotlin**, **Jetpack Compose**, and **Material 3**.

---

## Key Features

### PDF Reader & Viewing Modes
- **Multiple Reading Layouts**: Continuous vertical scroll, single page, horizontal swipe, double-page book spread, smooth 1x–4x pinch-to-zoom with panning, and Reading (Reflow) mode.
- **Eye-Comfort Themes**: Original paper, Warm Sepia, AMOLED Night Mode with warmth slider, Kindle Mode, and Tap-to-Turn pages.
- **Fast Navigation**: Draggable right-edge page scrollbar thumb, Go-to-Page dialog, visual **Pages** thumbnail grid, Bookmarks & Table of Contents, and in-PDF search with voice search.
- **Multi-Window & Responsive UI**: Adaptive phone and tablet layouts (Navigation Rail, docked outline panel, and multi-window document support).

### Real-Time Google Drive Sync & Multi-Device Highlights
- **Direct Google Drive Browser**: Browse My Drive folders, open PDFs directly, and sync entire Google Drive folders into your library with one tap.
- **Instant 1-Stroke Multi-Device Highlight Sync**: Every highlight, underline, or strikethrough stroke syncs live to your other signed-in devices within seconds via a lightweight Google Drive sync file, while automatically saving permanently into the PDF on Google Drive in the background.
- **Save to Google Drive**: Upload any local PDF straight from the Reader menu to enable instant multi-device sync.

### Inline PDF Editor & Annotations
- **Text Markup**: Highlight, Underline, and Strikethrough that snap cleanly to text lines on both digital and scanned PDFs.
- **Editing & Signing**: Inline PDF text editing, freehand pen drawing, shapes, sticky notes, voice notes, stamps, photo insertion, transparent handwritten/image signatures, and Smart Redact.
- **Comment List & Export**: View all highlights and comments by page and export notes.

### Whole-PDF In-Place Translation
- **In-Place Page Translation**: Translate PDF pages directly in-place while preserving layout, powered by automatic Google ML Kit on-device neural translation (with cloud fallback when configured) across 12 languages.

### Vocabulary Vault & Audiobook Read Aloud
- **Tap-to-Lookup**: Tap any word inside a PDF for instant definitions, multilingual translations, pronunciation audio, and one-tap saving to your Vocabulary Vault.
- **Online Dictionary & Spaced Repetition**: Search words online directly from the Vocabulary tab, refresh definitions, review flashcards, and export your word list.
- **Audiobook Reader**: Read PDFs aloud with adjustable speed, pitch, voice selection, sentence controls, and sleep timer.

### Library Organization & PDF Toolkit
- **Smart Library**: Recent, Starred, Folders, and Google Drive views, plus Pinned Folders, Remove from Recent, Remove Folder, and custom Android home-screen desktop shortcuts for both folders and PDFs.
- **Focused PDF Tools**: Edit PDF, Organize / Split pages, Compress PDF, Export as Word (`.docx`) / Text (`.txt`) / Highlights, Images to PDF, AES-256 Password Protection, Save a Copy, Print, and Set as Default Viewer.

---

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose, Material 3, Edge-to-Edge, Adaptive Window Size Classes
- **Architecture**: MVVM (`ViewModel`, `StateFlow`, `Flow`, Repository pattern)
- **Local Persistence**: Room Database (KSP) with non-destructive migrations & Jetpack DataStore Preferences
- **Cloud Sync**: Google Drive REST API v3 + Google Play Services Identity Authorization
- **On-Device ML**: Google ML Kit On-Device Translation & Text Detection
- **Media & Images**: Coil Compose, Android `PdfRenderer` & `PdfDocument`, Android Text-to-Speech

---

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt              # App shell, navigation, OAuth, SAF & shortcut intent handling
├── ai/                          # Firebase AI Logic & App Check integration
├── audio/                       # Audiobook TTS controller & voice note recorder
├── data/                        # Room entities, DAOs, AppDatabase, SettingsDataStore, OfflineDictionary
├── engine/                      # PdfCoreEngine, GoogleDriveEngine, OnlineDictionaryEngine, PdfConverterTools
├── ui/                          # Compose screens & sheets (Home, Reader, Editor, Vocab, Tools, Settings)
├── viewmodel/                   # FolioViewModel state management & live Drive sync engine
└── widget/                      # Word of the Day home screen widget
```

---

## Building the Project

### Requirements
- Android Studio (Ladybug or newer)
- JDK 11+
- Android SDK 36 (`minSdk = 24`, `targetSdk = 36`)

### Setup & Build
1. Clone the repository:
   ```bash
   git clone <your-repository-url>
   cd FolioPDF
   ```
2. Add your Firebase `google-services.json` under `app/` and configure Google Drive OAuth credentials for your project.
3. Build a debug APK:
   ```bash
   ./gradlew :app:assembleDebug
   ```
4. Build a release APK (with your signing environment variables configured):
   ```bash
   ./gradlew :app:assembleRelease
   ```

### GitHub Actions Automated APK Builds
The workflow in `.github/workflows/build-apk.yml` automatically signs debug builds with `debug.keystore.base64` (matching Google Drive OAuth SHA-1). To enable cloud Firebase AI features in GitHub Releases as well, add your `app/google-services.json` contents (raw or base64) as a repository secret named `GOOGLE_SERVICES_JSON`.
