# FolioPDF

**FolioPDF** is an Android PDF reader, inline PDF editor, live on-scroll translator, vocabulary vault, human-voice audiobook player, and Google Drive-synced document library built with **Kotlin**, **Jetpack Compose**, and **Material 3**.

---

## Key Features

### PDF Reader & Viewing Modes
- **Fast Lag-Free Rendering & Crisp Zoom**: Reuses a thread-safe cached `PdfRenderer` session with 16-page caching, smart adjacent page prefetching (`+1`, `+2`, `-1`), conditional offscreen GPU blending for smooth scrolling, and automatic high-DPI re-rendering when zoomed in so text stays razor sharp.
- **Multiple Reading Layouts**: Continuous vertical scroll, single page, horizontal swipe, double-page book spread, smooth 1x–6x pinch-to-zoom with panning, and Reading (Reflow) mode.
- **True Full-Screen Text Selection**: Long-pressing a word in full screen keeps system bars hidden and displays a compact floating pill bar (with optional expand toggle) instead of exiting the full-screen feel.
- **Word Selection Action Menu**: Long-press any word in a PDF to adjust start/end selection handles and open quick markup icons (Comment, Highlight, Underline, Strikethrough) plus **Edit text**, **Copy text**, **Search on web**, **Read aloud** (starting directly from that word), and **Define**.
- **Eye-Comfort Themes**: Original paper, Warm Sepia, AMOLED Night Mode with warmth slider, Kindle Mode, and Tap-to-Turn pages inside View Settings.
- **Fast Navigation**: Draggable right-edge page scrollbar thumb, Go-to-Page dialog, visual **Pages** thumbnail grid, Bookmarks & Table of Contents, and in-PDF search with voice search.
- **Unified Solid Material 3 Design**: Consistent crisp solid dialog cards, pill action buttons, and adaptive phone/tablet layouts (Navigation Rail, docked outline panel, and multi-window support).

### Human-Voice Read Aloud & Notification Player
- **Verified Original Human Voices**: Cleanly discovers and maps verified Female & Male neural voices across **Indian English**, **Hindi (हिन्दी)**, **US English**, **UK English**, **Australian English**, and installed regional languages with zero mislabeling and natural `1.00x` human tone.
- **Crisp Yellow Word-by-Word Highlight**: Follows the exact spoken word (including codes and numbers) with a solid vivid yellow multiply highlight (`#FFD600`) so black text stays razor sharp—matching the instant yellow tap-to-define word highlight.
- **Studio HD + Offline Fallback**: Streams high-definition Google neural voices online and falls back seamlessly to the exact same speaker offline, with automatic same-gender Hindi/English switching, natural text smoothing, breathing pauses, per-voice sample playback, and a quick link to download additional system voice packs.
- **Notification Controls**: Persistent Read Aloud media notification with working **Previous**, **Play/Pause**, and **Stop** buttons that stays available when paused so you can resume straight from the notification shade.
- **Read From Any Word**: Start continuous page-by-page Read Aloud directly from any long-pressed word in a PDF or from the Dictionary popup card.

### On-Scroll In-Place Translation
- **Translate As You Scroll**: Toggle **Translate** to translate PDF pages directly in-place while preserving page layout—each page translates automatically as you scroll to it using Google ML Kit on-device neural translation across 12 languages.

### Vocabulary Vault & Instant Word Lookup
- **One-Tap ABC Toggle**: Clean `ABC` indicator in the reader toolbar (green when active, grey when off) for instant tap-to-lookup definitions, multilingual translations, pronunciation audio, Read Aloud from word, and one-tap saving to your Vocabulary Vault.
- **Online Dictionary & Flashcards**: Search words online directly from the Vocabulary tab, refresh definitions, review flashcards, and export your word list.

### Inline PDF Editor & Annotations
- **Text Markup**: Highlight, Underline, and Strikethrough that snap cleanly to text lines on both digital and scanned PDFs.
- **Translucent Comic-Book Comments**: Speech-bubble comments with auto-sizing to fit your text, live typing preview, corner drag-resize handle, floating `−`/`+`/Edit/Delete pill, and matching PDF export.
- **Editing & Signing**: Inline PDF text editing, freehand pen drawing, shapes, sticky notes, voice notes, stamps, photo insertion, transparent handwritten/image signatures, and Smart Redact.
- **Comment List & Export**: View all highlights and comments by page and export notes.

### Real-Time Google Drive Sync & Multi-Device Highlights
- **Direct Google Drive Browser**: Browse My Drive folders, open PDFs directly, and sync entire Google Drive folders into your library with one tap.
- **Instant 1-Stroke Multi-Device Highlight Sync**: Every highlight, underline, or strikethrough stroke syncs live across your signed-in devices while automatically saving permanently into the PDF on Google Drive in the background.
- **Save to Google Drive**: Upload any local PDF straight from the Reader menu to enable live multi-device sync.

### Library Organization & Focused PDF Tools
- **Open File & On This Device Screens**: Tapping **Open file** from the `+` button opens a dedicated **Select a file to open** screen with pill/voice search and clean rows for **On this device**, **Recent**, **Photos**, **Google Drive**, and **Browse more files**.
- **Smart Library**: Recent, Starred, Folders (with drag-to-reorder), and Google Drive views, plus Pinned Folders, Remove from Recent, Remove Folder, and Android home-screen shortcuts for folders and PDFs.
- **Focused PDF Tools**: Edit PDF, Organize / Split pages, Compress PDF, Export as Word (`.docx`) / Text (`.txt`) / Highlights, Images to PDF, AES-256 Password Protection, Save a Copy, Print, and Set as Default Viewer.

---

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose, Material 3, Edge-to-Edge, Adaptive Window Size Classes
- **Architecture**: MVVM (`ViewModel`, `StateFlow`, `Flow`, Repository pattern)
- **Local Persistence**: Room Database (KSP) with non-destructive migrations & Jetpack DataStore Preferences
- **Cloud Sync**: Google Drive REST API v3 + Google Play Services Identity Authorization
- **On-Device ML**: Google ML Kit On-Device Translation & Text Detection
- **Media & Speech**: Android `PdfRenderer` & `PdfDocument`, Google Neural Text-to-Speech, Foreground Media Playback Service, Coil Compose

---

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt              # App shell, navigation, OAuth, SAF & shortcut intent handling
├── ai/                          # On-device ML Kit neural translator
├── audio/                       # HumanVoiceCatalog, AudiobookEngine & notification media service
├── data/                        # Room entities, DAOs, AppDatabase, SettingsDataStore, OfflineDictionary
├── engine/                      # PdfCoreEngine, GoogleDriveEngine, OnlineDictionaryEngine, PdfConverterTools
├── ui/                          # Compose screens (Home, OpenFile, Reader, Editor, Vocab, Tools, Settings)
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
2. Build a debug APK:
   ```bash
   ./gradlew :app:assembleDebug
   ```
3. Build a release APK (with your signing environment variables configured):
   ```bash
   ./gradlew :app:assembleRelease
   ```

### GitHub Actions Automated APK Builds
The workflow in `.github/workflows/build-apk.yml` decodes `debug.keystore.base64` (or optional `DEBUG_KEYSTORE_BASE64` repository secret) so debug builds keep a consistent signing SHA-1 for Google Drive OAuth.
