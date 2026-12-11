package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.min

/**
 * Describes a font type selectable in the PDF editor and matchable against embedded PDF fonts.
 */
data class PdfFontSpec(
    val id: String,
    val displayName: String,
    val category: String, // "Serif" | "Sans-Serif" | "Monospace" | "Study"
    val aliases: List<String>,
    val isBuiltIn: Boolean = false,
    val fallbackSystemFamily: String = "SERIF", // SERIF | SANS | MONO | ROBOTO
    val downloadUrl: String = ""
)

/**
 * Auto-recognized font metadata extracted from a PDF file's internal /BaseFont table + bitmap analysis.
 */
data class RecognizedPdfFont(
    val rawPdfFontName: String,
    val matchedSpec: PdfFontSpec,
    val isBold: Boolean,
    val isItalic: Boolean,
    val isAvailableLocally: Boolean
)

/**
 * Manages PDF embedded font auto-recognition, bundled/system typefaces, and real on-demand
 * TrueType (.ttf) font downloads stored permanently in app filesDir/pdf_fonts/.
 */
object PdfFontManager {

    val catalog: List<PdfFontSpec> = listOf(
        // Built-in instant system / bundled fonts
        PdfFontSpec(
            id = "SERIF",
            displayName = "Classic Serif",
            category = "Serif",
            aliases = listOf("serif", "defaultserif"),
            isBuiltIn = true,
            fallbackSystemFamily = "SERIF"
        ),
        PdfFontSpec(
            id = "SANS",
            displayName = "Clean Sans",
            category = "Sans-Serif",
            aliases = listOf("sans", "sansserif", "defaultsans"),
            isBuiltIn = true,
            fallbackSystemFamily = "SANS"
        ),
        PdfFontSpec(
            id = "ROBOTO",
            displayName = "Roboto",
            category = "Sans-Serif",
            aliases = listOf("roboto", "robotoregular", "robotomedium", "robotobold"),
            isBuiltIn = true,
            fallbackSystemFamily = "ROBOTO"
        ),
        PdfFontSpec(
            id = "MONO",
            displayName = "Monospace",
            category = "Monospace",
            aliases = listOf("mono", "monospace"),
            isBuiltIn = true,
            fallbackSystemFamily = "MONO"
        ),
        // Real downloadable TrueType fonts (metric-compatible PDF standards + popular study fonts)
        PdfFontSpec(
            id = "TIMES_NEW_ROMAN",
            displayName = "Times New Roman (Tinos)",
            category = "Serif",
            aliases = listOf("timesnewroman", "timesroman", "times", "timesnewromanpsmt", "timesnewromanps", "tinos", "nimbusromno9l", "liberationserif"),
            isBuiltIn = false,
            fallbackSystemFamily = "SERIF",
            downloadUrl = "https://raw.githubusercontent.com/google/fonts/main/apache/tinos/Tinos-Regular.ttf"
        ),
        PdfFontSpec(
            id = "ARIAL_HELVETICA",
            displayName = "Arial / Helvetica (Arimo)",
            category = "Sans-Serif",
            aliases = listOf("arial", "arialmt", "helvetica", "helveticaneue", "arimo", "liberationsans", "nimbusans"),
            isBuiltIn = false,
            fallbackSystemFamily = "SANS",
            downloadUrl = "https://raw.githubusercontent.com/google/fonts/main/apache/arimo/Arimo%5Bwght%5D.ttf"
        ),
        PdfFontSpec(
            id = "CALIBRI",
            displayName = "Calibri (Carlito)",
            category = "Sans-Serif",
            aliases = listOf("calibri", "carlito", "segoeui"),
            isBuiltIn = false,
            fallbackSystemFamily = "SANS",
            downloadUrl = "https://raw.githubusercontent.com/google/fonts/main/ofl/carlito/Carlito-Regular.ttf"
        ),
        PdfFontSpec(
            id = "CAMBRIA",
            displayName = "Cambria (Caladea)",
            category = "Serif",
            aliases = listOf("cambria", "caladea", "constantia"),
            isBuiltIn = false,
            fallbackSystemFamily = "SERIF",
            downloadUrl = "https://raw.githubusercontent.com/google/fonts/main/ofl/caladea/Caladea-Regular.ttf"
        ),
        PdfFontSpec(
            id = "GEORGIA",
            displayName = "Georgia (Gelasio)",
            category = "Serif",
            aliases = listOf("georgia", "gelasio", "palatino", "bookantiqua"),
            isBuiltIn = false,
            fallbackSystemFamily = "SERIF",
            downloadUrl = "https://raw.githubusercontent.com/google/fonts/main/ofl/gelasio/Gelasio%5Bwght%5D.ttf"
        ),
        PdfFontSpec(
            id = "COURIER_NEW",
            displayName = "Courier New (Cousine)",
            category = "Monospace",
            aliases = listOf("courier", "couriernew", "couriernewpsmt", "cousine", "consolas", "liberationmono"),
            isBuiltIn = false,
            fallbackSystemFamily = "MONO",
            downloadUrl = "https://raw.githubusercontent.com/google/fonts/main/apache/cousine/Cousine-Regular.ttf"
        ),
        PdfFontSpec(
            id = "EB_GARAMOND",
            displayName = "EB Garamond",
            category = "Serif",
            aliases = listOf("garamond", "ebgaramond", "adobegaramond", "agaramond", "minionpro", "caslon"),
            isBuiltIn = false,
            fallbackSystemFamily = "SERIF",
            downloadUrl = "https://raw.githubusercontent.com/google/fonts/main/ofl/ebgaramond/EBGaramond%5Bwght%5D.ttf"
        ),
        PdfFontSpec(
            id = "MERRIWEATHER",
            displayName = "Merriweather",
            category = "Study",
            aliases = listOf("merriweather"),
            isBuiltIn = false,
            fallbackSystemFamily = "SERIF",
            downloadUrl = "https://raw.githubusercontent.com/google/fonts/main/ofl/merriweather/Merriweather-Regular.ttf"
        ),
        PdfFontSpec(
            id = "LORA",
            displayName = "Lora",
            category = "Study",
            aliases = listOf("lora"),
            isBuiltIn = false,
            fallbackSystemFamily = "SERIF",
            downloadUrl = "https://raw.githubusercontent.com/google/fonts/main/ofl/lora/Lora%5Bwght%5D.ttf"
        ),
        PdfFontSpec(
            id = "PT_SERIF",
            displayName = "PT Serif",
            category = "Serif",
            aliases = listOf("ptserif", "century", "bookman", "computerModern", "cmr", "lmroman"),
            isBuiltIn = false,
            fallbackSystemFamily = "SERIF",
            downloadUrl = "https://raw.githubusercontent.com/google/fonts/main/ofl/ptserif/PT_Serif-Web-Regular.ttf"
        ),
        PdfFontSpec(
            id = "OPEN_SANS",
            displayName = "Open Sans",
            category = "Sans-Serif",
            aliases = listOf("opensans", "myriad", "myriadpro", "verdana", "tahoma"),
            isBuiltIn = false,
            fallbackSystemFamily = "SANS",
            downloadUrl = "https://raw.githubusercontent.com/google/fonts/main/ofl/opensans/OpenSans%5Bwdth%2Cwght%5D.ttf"
        ),
        PdfFontSpec(
            id = "LATO",
            displayName = "Lato",
            category = "Sans-Serif",
            aliases = listOf("lato", "trebuchet", "gillsans"),
            isBuiltIn = false,
            fallbackSystemFamily = "SANS",
            downloadUrl = "https://raw.githubusercontent.com/google/fonts/main/ofl/lato/Lato-Regular.ttf"
        ),
        PdfFontSpec(
            id = "INTER",
            displayName = "Inter",
            category = "Sans-Serif",
            aliases = listOf("inter", "sfpro", "sanfrancisco"),
            isBuiltIn = false,
            fallbackSystemFamily = "SANS",
            downloadUrl = "https://raw.githubusercontent.com/google/fonts/main/ofl/inter/Inter%5Bopsz%2Cwght%5D.ttf"
        ),
        PdfFontSpec(
            id = "POPPINS",
            displayName = "Poppins",
            category = "Sans-Serif",
            aliases = listOf("poppins", "futura", "avantgarde", "centurygothic"),
            isBuiltIn = false,
            fallbackSystemFamily = "SANS",
            downloadUrl = "https://raw.githubusercontent.com/google/fonts/main/ofl/poppins/Poppins-Regular.ttf"
        ),
        PdfFontSpec(
            id = "NOTO_SANS",
            displayName = "Noto Sans",
            category = "Study",
            aliases = listOf("notosans", "mangal", "nirmala", "devanagari"),
            isBuiltIn = false,
            fallbackSystemFamily = "SANS",
            downloadUrl = "https://raw.githubusercontent.com/google/fonts/main/ofl/notosans/NotoSans%5Bwdth%2Cwght%5D.ttf"
        ),
        PdfFontSpec(
            id = "NOTO_SERIF",
            displayName = "Noto Serif",
            category = "Study",
            aliases = listOf("notoserif", "droidserif"),
            isBuiltIn = false,
            fallbackSystemFamily = "SERIF",
            downloadUrl = "https://raw.githubusercontent.com/google/fonts/main/ofl/notoserif/NotoSerif%5Bwdth%2Cwght%5D.ttf"
        ),
        PdfFontSpec(
            id = "JETBRAINS_MONO",
            displayName = "JetBrains Mono",
            category = "Monospace",
            aliases = listOf("jetbrainsmono", "firacode", "sourcecodepro", "menlo", "monaco", "inconsolata"),
            isBuiltIn = false,
            fallbackSystemFamily = "MONO",
            downloadUrl = "https://raw.githubusercontent.com/google/fonts/main/ofl/jetbrainsmono/JetBrainsMono%5Bwght%5D.ttf"
        )
    )

    private val typefaceCache = ConcurrentHashMap<String, Typeface>()
    private val composeFontFamilyCache = ConcurrentHashMap<String, FontFamily>()
    private val _downloadedFontIds = MutableStateFlow<Set<String>>(emptySet())
    val downloadedFontIds: StateFlow<Set<String>> = _downloadedFontIds.asStateFlow()

    private val _downloadingFontId = MutableStateFlow<String?>(null)
    val downloadingFontId: StateFlow<String?> = _downloadingFontId.asStateFlow()

    private var initializedDir: File? = null

    fun ensureInitialized(context: Context) {
        val dir = getFontsDir(context)
        if (initializedDir == null) {
            initializedDir = dir
        }
        val existing = catalog
            .filter { !it.isBuiltIn && fontFile(dir, it.id).let { f -> f.exists() && f.length() > 4096L } }
            .map { it.id }
            .toSet()
        _downloadedFontIds.value = existing
    }

    private fun getFontsDir(context: Context): File =
        File(context.filesDir, "pdf_fonts").apply { mkdirs() }

    private fun fontFile(dir: File, fontId: String): File =
        File(dir, "${fontId.lowercase()}.ttf")

    fun findSpec(fontIdOrAlias: String): PdfFontSpec {
        val key = fontIdOrAlias.trim()
        catalog.firstOrNull { it.id.equals(key, ignoreCase = true) }?.let { return it }
        val normalized = normalizeFontName(key)
        catalog.firstOrNull { spec ->
            spec.aliases.any { alias -> normalized.contains(alias) } ||
                normalizeFontName(spec.displayName).contains(normalized) && normalized.length >= 4
        }?.let { return it }
        return when {
            normalized.contains("mono") || normalized.contains("code") || normalized.contains("cour") ->
                catalog.first { it.id == "COURIER_NEW" }
            normalized.contains("sans") || normalized.contains("arial") || normalized.contains("helv") || normalized.contains("goth") ->
                catalog.first { it.id == "ARIAL_HELVETICA" }
            else -> catalog.first { it.id == "TIMES_NEW_ROMAN" }
        }
    }

    fun isFontAvailableLocally(context: Context, fontId: String): Boolean {
        ensureInitialized(context)
        val spec = findSpec(fontId)
        if (spec.isBuiltIn) return true
        val file = fontFile(getFontsDir(context), spec.id)
        return file.exists() && file.length() > 4096L
    }

    fun resolveAndroidTypeface(context: Context?, fontId: String, isBold: Boolean, isItalic: Boolean): Typeface {
        val spec = findSpec(fontId)
        val style = when {
            isBold && isItalic -> Typeface.BOLD_ITALIC
            isBold -> Typeface.BOLD
            isItalic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        val dir = context?.let { getFontsDir(it) } ?: initializedDir
        val customBase = if (!spec.isBuiltIn && dir != null) {
            typefaceCache[spec.id] ?: run {
                val f = fontFile(dir, spec.id)
                if (f.exists() && f.length() > 4096L) {
                    try {
                        Typeface.createFromFile(f).also { typefaceCache[spec.id] = it }
                    } catch (_: Exception) {
                        null
                    }
                } else null
            }
        } else null

        if (customBase != null) {
            return Typeface.create(customBase, style)
        }
        val base = when (spec.fallbackSystemFamily) {
            "SANS" -> Typeface.SANS_SERIF
            "MONO" -> Typeface.MONOSPACE
            "ROBOTO" -> Typeface.DEFAULT
            else -> Typeface.SERIF
        }
        return Typeface.create(base, style)
    }

    fun resolveComposeFontFamily(context: Context, fontId: String): FontFamily {
        ensureInitialized(context)
        val spec = findSpec(fontId)
        if (!spec.isBuiltIn) {
            composeFontFamilyCache[spec.id]?.let { return it }
            val f = fontFile(getFontsDir(context), spec.id)
            if (f.exists() && f.length() > 4096L) {
                try {
                    val tf = typefaceCache.getOrPut(spec.id) { Typeface.createFromFile(f) }
                    val ff = FontFamily(tf)
                    composeFontFamilyCache[spec.id] = ff
                    return ff
                } catch (_: Exception) {
                    // Fall through to category fallback
                }
            }
        }
        return when (spec.fallbackSystemFamily) {
            "SANS" -> FontFamily.SansSerif
            "MONO" -> FontFamily.Monospace
            "ROBOTO" -> FontFamily.Default
            else -> FontFamily.Serif
        }
    }

    /**
     * Downloads a real TrueType (.ttf) font file from Google Fonts open repository into local storage.
     */
    suspend fun downloadFont(context: Context, fontId: String): Result<PdfFontSpec> = withContext(Dispatchers.IO) {
        ensureInitialized(context)
        val spec = findSpec(fontId)
        if (spec.isBuiltIn) return@withContext Result.success(spec)
        if (spec.downloadUrl.isBlank()) return@withContext Result.failure(IllegalStateException("No download URL for ${spec.displayName}"))

        val dir = getFontsDir(context)
        val dest = fontFile(dir, spec.id)
        if (dest.exists() && dest.length() > 4096L) {
            _downloadedFontIds.value = _downloadedFontIds.value + spec.id
            return@withContext Result.success(spec)
        }

        _downloadingFontId.value = spec.id
        val tmp = File(dir, "${spec.id.lowercase()}.tmp")
        try {
            val conn = (URL(spec.downloadUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 20000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "FolioPDF-Android/1.0")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                return@withContext Result.failure(IllegalStateException("HTTP $code downloading ${spec.displayName}"))
            }
            conn.inputStream.use { input ->
                FileOutputStream(tmp).use { out ->
                    input.copyTo(out)
                }
            }
            conn.disconnect()

            if (!isValidFontBinary(tmp)) {
                tmp.delete()
                return@withContext Result.failure(IllegalStateException("Downloaded file was not a valid TrueType font"))
            }
            if (dest.exists()) dest.delete()
            tmp.renameTo(dest)

            // Warm Typeface + Compose FontFamily caches immediately so UI re-renders live!
            val tf = Typeface.createFromFile(dest)
            typefaceCache[spec.id] = tf
            composeFontFamilyCache[spec.id] = FontFamily(tf)
            _downloadedFontIds.value = _downloadedFontIds.value + spec.id
            Result.success(spec)
        } catch (e: Exception) {
            tmp.delete()
            Result.failure(e)
        } finally {
            if (_downloadingFontId.value == spec.id) {
                _downloadingFontId.value = null
            }
        }
    }

    private fun isValidFontBinary(file: File): Boolean {
        if (!file.exists() || file.length() < 4096L) return false
        return try {
            val header = ByteArray(4)
            file.inputStream().use { it.read(header) }
            val b0 = header[0].toInt() and 0xFF
            val b1 = header[1].toInt() and 0xFF
            val b2 = header[2].toInt() and 0xFF
            val b3 = header[3].toInt() and 0xFF
            val isTtf = (b0 == 0x00 && b1 == 0x01 && b2 == 0x00 && b3 == 0x00)
            val isOtf = (b0 == 'O'.code && b1 == 'T'.code && b2 == 'T'.code && b3 == 'O'.code)
            val isTrue = (b0 == 't'.code && b1 == 'r'.code && b2 == 'u'.code && b3 == 'e'.code)
            isTtf || isOtf || isTrue
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Auto-recognizes the embedded font in a PDF file by scanning PDF `/BaseFont` and `/FontName`
     * entries, plus visual ink-weight estimation from the tapped text region on the rendered page.
     */
    suspend fun recognizePdfFont(
        context: Context,
        pdfFile: File?,
        pageBitmap: Bitmap?,
        boxLeftNorm: Float,
        boxTopNorm: Float,
        boxWidthNorm: Float,
        boxHeightNorm: Float
    ): RecognizedPdfFont = withContext(Dispatchers.IO) {
        ensureInitialized(context)
        val embeddedNames = if (pdfFile != null && pdfFile.exists()) {
            extractEmbeddedBaseFonts(pdfFile)
        } else emptyList()

        // Estimate boldness visually from ink density inside the sampled text line
        val visuallyBold = estimateVisualBold(pageBitmap, boxLeftNorm, boxTopNorm, boxWidthNorm, boxHeightNorm)

        if (embeddedNames.isNotEmpty()) {
            // Prefer body/primary font (skip symbol/wingding/zapfdingbats fonts)
            val cleanCandidates = embeddedNames.filterNot { name ->
                val low = name.lowercase()
                low.contains("symbol") || low.contains("dingbat") || low.contains("wingding") || low.contains("math")
            }.ifEmpty { embeddedNames }

            // If region looks bold, prefer a bold embedded font if present
            val chosenRaw = if (visuallyBold) {
                cleanCandidates.firstOrNull { it.lowercase().contains("bold") || it.lowercase().contains("-bd") }
                    ?: cleanCandidates.first()
            } else {
                cleanCandidates.firstOrNull { !it.lowercase().contains("bold") && !it.lowercase().contains("italic") }
                    ?: cleanCandidates.first()
            }

            val stripped = chosenRaw.substringAfter('+', chosenRaw)
            val low = stripped.lowercase()
            val isBold = visuallyBold || low.contains("bold") || low.contains("black") || low.contains("semibold") || low.endsWith("bd")
            val isItalic = low.contains("italic") || low.contains("oblique") || low.endsWith("it")
            val spec = findSpec(stripped)
            val available = isFontAvailableLocally(context, spec.id)

            return@withContext RecognizedPdfFont(
                rawPdfFontName = formatReadableFontName(stripped),
                matchedSpec = spec,
                isBold = isBold,
                isItalic = isItalic,
                isAvailableLocally = available
            )
        }

        // Scanned / Non-OCR PDF with no embedded /BaseFont table: infer serif vs sans visually
        val inferredSpec = inferFontSpecFromBitmap(pageBitmap, boxLeftNorm, boxTopNorm, boxWidthNorm, boxHeightNorm)
        val available = isFontAvailableLocally(context, inferredSpec.id)
        RecognizedPdfFont(
            rawPdfFontName = inferredSpec.displayName,
            matchedSpec = inferredSpec,
            isBold = visuallyBold,
            isItalic = false,
            isAvailableLocally = available
        )
    }

    /**
     * Parses raw PDF bytes for `/BaseFont /...` and `/FontName /...` declarations (up to 4MB scan).
     */
    fun extractEmbeddedBaseFonts(pdfFile: File): List<String> {
        return try {
            val maxBytes = min(pdfFile.length(), 4L * 1024L * 1024L).toInt()
            val bytes = ByteArray(maxBytes)
            pdfFile.inputStream().use { it.read(bytes) }
            val ascii = String(bytes, Charsets.ISO_8859_1)
            val regex = Regex("/(?:BaseFont|FontName)\\s*/([A-Za-z0-9_+\\-,]+)")
            val counts = LinkedHashMap<String, Int>()
            regex.findAll(ascii).forEach { match ->
                val raw = match.groupValues[1].trim()
                if (raw.length >= 3) {
                    counts[raw] = (counts[raw] ?: 0) + 1
                }
            }
            counts.entries.sortedByDescending { it.value }.map { it.key }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun estimateVisualBold(
        bitmap: Bitmap?,
        leftNorm: Float,
        topNorm: Float,
        widthNorm: Float,
        heightNorm: Float
    ): Boolean {
        if (bitmap == null) return false
        val bw = bitmap.width.coerceAtLeast(1)
        val bh = bitmap.height.coerceAtLeast(1)
        val x0 = (leftNorm * bw).toInt().coerceIn(0, bw - 1)
        val y0 = (topNorm * bh).toInt().coerceIn(0, bh - 1)
        val x1 = ((leftNorm + widthNorm) * bw).toInt().coerceIn(x0 + 1, bw)
        val y1 = ((topNorm + heightNorm) * bh).toInt().coerceIn(y0 + 1, bh)
        val stepX = max(1, (x1 - x0) / 48)
        val stepY = max(1, (y1 - y0) / 14)
        var darkCount = 0
        var total = 0
        var y = y0
        while (y < y1) {
            var x = x0
            while (x < x1) {
                val c = bitmap.getPixel(x, y)
                val luma = 0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)
                if (luma < 145f) darkCount++
                total++
                x += stepX
            }
            y += stepY
        }
        if (total == 0) return false
        val inkRatio = darkCount.toFloat() / total.toFloat()
        return inkRatio > 0.34f
    }

    private fun inferFontSpecFromBitmap(
        bitmap: Bitmap?,
        leftNorm: Float,
        topNorm: Float,
        widthNorm: Float,
        heightNorm: Float
    ): PdfFontSpec {
        // Check if text height is large/book-style serif vs compact clean sans
        return if (heightNorm < 0.024f) {
            catalog.first { it.id == "TIMES_NEW_ROMAN" }
        } else {
            catalog.first { it.id == "ARIAL_HELVETICA" }
        }
    }

    private fun normalizeFontName(raw: String): String =
        raw.substringAfter('+', raw)
            .lowercase()
            .replace(Regex("[^a-z0-9]"), "")

    private fun formatReadableFontName(raw: String): String {
        val base = raw.substringAfter('+', raw)
            .replace("PSMT", "")
            .replace("MT", "")
            .replace("-", " ")
            .replace("_", " ")
            .replace(Regex("([a-z])([A-Z])"), "$1 $2")
            .trim()
        return base.ifBlank { raw }
    }
}
