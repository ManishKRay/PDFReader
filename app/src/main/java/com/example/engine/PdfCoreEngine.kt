package com.example.engine

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AnnotationEntity
import com.example.data.AnnotationType
import com.example.data.DocFormat
import com.example.data.DocumentEntity
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class BlankPageTemplate(val label: String) {
    BLANK("Blank Paper"),
    LINED("Ruled Lines"),
    GRID("Architectural Grid"),
    CORNELL("Cornell Study Notes")
}

data class WordBoundingBox(
    val word: String,
    val leftNorm: Float,
    val topNorm: Float,
    val rightNorm: Float,
    val bottomNorm: Float
)

data class TranslatedTextBlock(
    val id: Int,
    val originalText: String,
    val translatedText: String,
    val leftNorm: Float,
    val topNorm: Float,
    val rightNorm: Float,
    val bottomNorm: Float
)

/**
 * Foxit-style text formatting metadata stored inside AnnotationEntity.extraPathOrLabel as JSON.
 */
data class PdfTextStyleMeta(
    val fontFamily: String = "SERIF", // PdfFontSpec.id (SERIF, SANS, ROBOTO, MONO, TIMES_NEW_ROMAN, CALIBRI, etc.)
    val fontSizeSp: Float = 12f,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderlined: Boolean = false,
    val alignment: String = "LEFT", // LEFT | CENTER | RIGHT | JUSTIFY
    val coverBackground: Boolean = false,
    val bgColorArgb: Int = Color.WHITE,
    val label: String = "",
    val detectedFontName: String = ""
) {
    fun toJson(): String = JSONObject().apply {
        put("ff", fontFamily)
        put("fs", fontSizeSp.toDouble())
        put("b", isBold)
        put("i", isItalic)
        put("u", isUnderlined)
        put("al", alignment)
        put("cb", coverBackground)
        put("bg", bgColorArgb)
        if (label.isNotBlank()) put("lbl", label)
        if (detectedFontName.isNotBlank()) put("df", detectedFontName)
    }.toString()

    companion object {
        fun fromJson(raw: String): PdfTextStyleMeta {
            if (!raw.trim().startsWith("{")) {
                return PdfTextStyleMeta(label = raw)
            }
            return try {
                val obj = JSONObject(raw)
                PdfTextStyleMeta(
                    fontFamily = obj.optString("ff", "SERIF"),
                    fontSizeSp = obj.optDouble("fs", 12.0).toFloat().coerceIn(6f, 40f),
                    isBold = obj.optBoolean("b", false),
                    isItalic = obj.optBoolean("i", false),
                    isUnderlined = obj.optBoolean("u", false),
                    alignment = obj.optString("al", "LEFT"),
                    coverBackground = obj.optBoolean("cb", false),
                    bgColorArgb = obj.optInt("bg", Color.WHITE),
                    label = obj.optString("lbl", ""),
                    detectedFontName = obj.optString("df", "")
                )
            } catch (_: Exception) {
                PdfTextStyleMeta(label = raw)
            }
        }
    }
}

/**
 * Result of sampling an existing PDF page at a tapped coordinate for direct in-place editing.
 */
data class SampledPdfEditTarget(
    val xNorm: Float,
    val yNorm: Float,
    val widthNorm: Float,
    val heightNorm: Float,
    val existingText: String,
    val estimatedFontSizeSp: Float,
    val bgColorArgb: Int,
    val inkColorArgb: Int,
    val matchedExistingLine: Boolean,
    val recognizedFont: RecognizedPdfFont? = null
)

data class CommentBubbleStyle(
    val scale: Float = 1.0f,
    val maxWidthNorm: Float = 0.54f
) {
    fun toJson(): String = JSONObject().apply {
        put("cb_s", scale.coerceIn(0.65f, 2.1f).toDouble())
        put("cb_w", maxWidthNorm.coerceIn(0.22f, 0.88f).toDouble())
    }.toString()

    companion object {
        fun fromJson(raw: String?): CommentBubbleStyle {
            if (raw.isNullOrBlank() || !raw.trimStart().startsWith("{")) return CommentBubbleStyle()
            return try {
                val obj = JSONObject(raw)
                CommentBubbleStyle(
                    scale = obj.optDouble("cb_s", 1.0).toFloat().coerceIn(0.65f, 2.1f),
                    maxWidthNorm = obj.optDouble("cb_w", 0.54).toFloat().coerceIn(0.22f, 0.88f)
                )
            } catch (_: Exception) {
                CommentBubbleStyle()
            }
        }
    }
}

object PdfCoreEngine {

    private val rendererLock = Any()
    private var cachedRendererPath: String? = null
    private var cachedRendererLastModified: Long = -1L
    private var cachedRendererLength: Long = -1L
    private var cachedPfd: ParcelFileDescriptor? = null
    private var cachedRenderer: PdfRenderer? = null

    private fun closeCachedRendererLocked() {
        runCatching { cachedRenderer?.close() }
        runCatching { cachedPfd?.close() }
        cachedRenderer = null
        cachedPfd = null
        cachedRendererPath = null
        cachedRendererLastModified = -1L
        cachedRendererLength = -1L
    }

    fun invalidateRendererCache(file: File? = null) {
        synchronized(rendererLock) {
            if (file == null || cachedRendererPath == file.absolutePath) {
                closeCachedRendererLocked()
            }
        }
    }

    private inline fun <T> withCachedRenderer(file: File, block: (PdfRenderer) -> T): T? {
        if (!file.exists()) return null
        val path = file.absolutePath
        val lastMod = file.lastModified()
        val length = file.length()
        synchronized(rendererLock) {
            val needsReopen = cachedRenderer == null ||
                cachedRendererPath != path ||
                cachedRendererLastModified != lastMod ||
                cachedRendererLength != length
            if (needsReopen) {
                closeCachedRendererLocked()
                val pfd = try {
                    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                } catch (_: Exception) {
                    return null
                }
                val renderer = try {
                    PdfRenderer(pfd)
                } catch (_: Exception) {
                    runCatching { pfd.close() }
                    return null
                }
                cachedPfd = pfd
                cachedRenderer = renderer
                cachedRendererPath = path
                cachedRendererLastModified = lastMod
                cachedRendererLength = length
            }
            val renderer = cachedRenderer ?: return null
            return try {
                block(renderer)
            } catch (_: Exception) {
                closeCachedRendererLocked()
                null
            }
        }
    }

    suspend fun detectWordBoundingBoxes(
        bitmap: Bitmap,
        includeAllTokens: Boolean = false
    ): List<WordBoundingBox> = withContext(Dispatchers.Default) {
        if (bitmap.isRecycled || bitmap.width < 8 || bitmap.height < 8) {
            return@withContext emptyList()
        }
        val safeBmp = try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
                bitmap.config == Bitmap.Config.HARDWARE
            ) {
                bitmap.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                bitmap
            }
        } catch (_: Throwable) {
            return@withContext emptyList()
        } ?: return@withContext emptyList()

        try {
            val primary = runWordBoxOcrPass(safeBmp, includeAllTokens)
            if (primary.isNotEmpty() || !includeAllTokens) {
                return@withContext primary
            }
            // Pass 2: Non-OCR / low-contrast scanned PDFs — boost contrast and retry ML Kit OCR!
            val boosted = try {
                if (!safeBmp.isRecycled) boostScanContrast(safeBmp) else null
            } catch (_: Throwable) {
                null
            }
            val secondPass = if (boosted != null) {
                try {
                    runWordBoxOcrPass(boosted, includeAllTokens = true)
                } catch (_: Throwable) {
                    emptyList()
                } finally {
                    if (!boosted.isRecycled) boosted.recycle()
                }
            } else emptyList()
            if (secondPass.isNotEmpty()) {
                return@withContext secondPass
            }
            // Pass 3: Optical dark-ink text-line & word detector for non-Latin/scanned image PDFs (ignores blank space & large photos)
            try {
                if (!safeBmp.isRecycled) detectInkWordBoxesFallback(safeBmp) else emptyList()
            } catch (_: Throwable) {
                emptyList()
            }
        } catch (_: Throwable) {
            emptyList()
        } finally {
            if (safeBmp !== bitmap && !safeBmp.isRecycled) {
                safeBmp.recycle()
            }
        }
    }

    private fun detectInkWordBoxesFallback(bitmap: Bitmap): List<WordBoundingBox> {
        val srcW = bitmap.width
        val srcH = bitmap.height
        if (srcW < 32 || srcH < 32) return emptyList()
        val scale = min(1f, 640f / srcW.toFloat())
        val w = max(32, (srcW * scale).toInt())
        val h = max(32, (srcH * scale).toInt())
        val work = if (scale < 0.99f) Bitmap.createScaledBitmap(bitmap, w, h, true) else bitmap
        try {
            val pixels = IntArray(w * h)
            work.getPixels(pixels, 0, w, 0, 0, w, h)

            // Estimate paper background luminance from sampled grid
            val sampleLumas = ArrayList<Int>(400)
            val syStep = max(1, h / 20)
            val sxStep = max(1, w / 20)
            var sy = 0
            while (sy < h) {
                var sx = 0
                while (sx < w) {
                    val c = pixels[sy * w + sx]
                    val luma = (Color.red(c) * 30 + Color.green(c) * 59 + Color.blue(c) * 11) / 100
                    sampleLumas.add(luma)
                    sx += sxStep
                }
                sy += syStep
            }
            sampleLumas.sort()
            val paperLuma = if (sampleLumas.isNotEmpty()) sampleLumas[(sampleLumas.size * 0.8f).toInt().coerceIn(0, sampleLumas.lastIndex)] else 245
            val inkThreshold = min(190, (paperLuma - 38).coerceAtLeast(60))

            // Horizontal projection: count dark ink pixels per row
            val rowInk = IntArray(h)
            for (y in 0 until h) {
                val base = y * w
                var count = 0
                for (x in 0 until w) {
                    val c = pixels[base + x]
                    val luma = (Color.red(c) * 30 + Color.green(c) * 59 + Color.blue(c) * 11) / 100
                    if (luma < inkThreshold) count++
                }
                rowInk[y] = count
            }

            val minRowInk = max(3, (w * 0.008f).toInt())
            val maxRowInk = (w * 0.85f).toInt()
            val lineBands = mutableListOf<IntRange>()
            var inBand = false
            var bandStart = 0
            for (y in 0 until h) {
                val hasInk = rowInk[y] in minRowInk..maxRowInk
                if (hasInk && !inBand) {
                    inBand = true
                    bandStart = y
                } else if (!hasInk && inBand) {
                    inBand = false
                    val bandH = y - bandStart
                    if (bandH in max(5, (h * 0.007f).toInt())..(h * 0.075f).toInt()) {
                        lineBands.add(bandStart until y)
                    }
                }
            }
            if (inBand) {
                val bandH = h - bandStart
                if (bandH in max(5, (h * 0.007f).toInt())..(h * 0.075f).toInt()) {
                    lineBands.add(bandStart until h)
                }
            }

            val result = mutableListOf<WordBoundingBox>()
            for (band in lineBands) {
                val bandH = (band.last - band.first + 1).coerceAtLeast(1)
                val colInk = IntArray(w)
                for (y in band) {
                    val base = y * w
                    for (x in 0 until w) {
                        val c = pixels[base + x]
                        val luma = (Color.red(c) * 30 + Color.green(c) * 59 + Color.blue(c) * 11) / 100
                        if (luma < inkThreshold) colInk[x]++
                    }
                }
                val maxCharGap = max(2, (bandH * 0.44f).toInt())
                var x = 0
                while (x < w) {
                    while (x < w && colInk[x] == 0) x++
                    if (x >= w) break
                    val wordStart = x
                    var wordEnd = x
                    var gap = 0
                    while (x < w) {
                        if (colInk[x] > 0) {
                            wordEnd = x
                            gap = 0
                        } else {
                            gap++
                            if (gap > maxCharGap) break
                        }
                        x++
                    }
                    val wordW = wordEnd - wordStart + 1
                    if (wordW >= max(4, (bandH * 0.35f).toInt()) && wordW <= (w * 0.88f).toInt()) {
                        // Tighten vertical bounds for this specific word
                        var topY = band.last
                        var botY = band.first
                        for (yy in band) {
                            val base = yy * w
                            for (xx in wordStart..wordEnd) {
                                val c = pixels[base + xx]
                                val luma = (Color.red(c) * 30 + Color.green(c) * 59 + Color.blue(c) * 11) / 100
                                if (luma < inkThreshold) {
                                    if (yy < topY) topY = yy
                                    if (yy > botY) botY = yy
                                    break
                                }
                            }
                        }
                        if (botY > topY + 2) {
                            result.add(
                                WordBoundingBox(
                                    word = "",
                                    leftNorm = (wordStart.toFloat() / w).coerceIn(0f, 1f),
                                    topNorm = (topY.toFloat() / h).coerceIn(0f, 1f),
                                    rightNorm = ((wordEnd + 1).toFloat() / w).coerceIn(0f, 1f),
                                    bottomNorm = ((botY + 1).toFloat() / h).coerceIn(0f, 1f)
                                )
                            )
                        }
                    }
                }
            }
            return result
        } finally {
            if (work !== bitmap) work.recycle()
        }
    }

    private suspend fun runWordBoxOcrPass(
        bitmap: Bitmap,
        includeAllTokens: Boolean
    ): List<WordBoundingBox> {
        if (bitmap.isRecycled || bitmap.width < 8 || bitmap.height < 8) return emptyList()
        val w = bitmap.width.toFloat().coerceAtLeast(1f)
        val h = bitmap.height.toFloat().coerceAtLeast(1f)
        return suspendCancellableCoroutine { cont ->
            val recognizer = try {
                TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            } catch (_: Throwable) {
                if (cont.isActive) cont.resume(emptyList())
                return@suspendCancellableCoroutine
            }
            cont.invokeOnCancellation {
                runCatching { recognizer.close() }
            }
            try {
                val image = InputImage.fromBitmap(bitmap, 0)
                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        val boxes = mutableListOf<WordBoundingBox>()
                        for (block in visionText.textBlocks) {
                            for (line in block.lines) {
                                for (element in line.elements) {
                                    val box = element.boundingBox ?: continue
                                    val raw = element.text.trim()
                                    if (raw.isEmpty()) continue
                                    val keep = if (includeAllTokens) {
                                        true
                                    } else {
                                        val alpha = raw.replace(Regex("[^a-zA-Z]"), "")
                                        alpha.length >= 2
                                    }
                                    if (keep) {
                                        boxes.add(
                                            WordBoundingBox(
                                                word = raw,
                                                leftNorm = (box.left / w).coerceIn(0f, 1f),
                                                topNorm = (box.top / h).coerceIn(0f, 1f),
                                                rightNorm = (box.right / w).coerceIn(0f, 1f),
                                                bottomNorm = (box.bottom / h).coerceIn(0f, 1f)
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        runCatching { recognizer.close() }
                        if (cont.isActive) cont.resume(boxes)
                    }
                    .addOnFailureListener {
                        runCatching { recognizer.close() }
                        if (cont.isActive) cont.resume(emptyList())
                    }
                    .addOnCanceledListener {
                        runCatching { recognizer.close() }
                        if (cont.isActive) cont.resume(emptyList())
                    }
            } catch (_: Throwable) {
                runCatching { recognizer.close() }
                if (cont.isActive) cont.resume(emptyList())
            }
        }
    }

    /**
     * Groups detected word boxes into visual reading lines (top-to-bottom, left-to-right within each line)
     * so multi-word selection handles increase and decrease cleanly across words and lines.
     */
    fun sortWordsInReadingOrder(words: List<WordBoundingBox>): List<WordBoundingBox> {
        if (words.size <= 1) return words
        val sortedByY = words.sortedWith(compareBy({ (it.topNorm + it.bottomNorm) * 0.5f }, { it.leftNorm }))
        val lines = mutableListOf<MutableList<WordBoundingBox>>()
        for (wb in sortedByY) {
            val cy = (wb.topNorm + wb.bottomNorm) * 0.5f
            val h = (wb.bottomNorm - wb.topNorm).coerceAtLeast(0.008f)
            val matchingLine = lines.firstOrNull { line ->
                val ref = line.first()
                val refCy = (ref.topNorm + ref.bottomNorm) * 0.5f
                val refH = (ref.bottomNorm - ref.topNorm).coerceAtLeast(0.008f)
                kotlin.math.abs(cy - refCy) <= max(h, refH) * 0.62f
            }
            if (matchingLine != null) {
                matchingLine.add(wb)
            } else {
                lines.add(mutableListOf(wb))
            }
        }
        lines.forEach { it.sortBy { w -> w.leftNorm } }
        lines.sortBy { line -> line.minOf { it.topNorm } }
        return lines.flatten()
    }

    /**
     * Merges an ordered slice of selected words into continuous per-line bounding boxes
     * so highlights, underlines, and selection overlays render smoothly without gaps.
     */
    fun mergeWordsIntoLineBoxes(selectedWords: List<WordBoundingBox>): List<WordBoundingBox> {
        if (selectedWords.isEmpty()) return emptyList()
        val lines = mutableListOf<MutableList<WordBoundingBox>>()
        for (wb in selectedWords) {
            val cy = (wb.topNorm + wb.bottomNorm) * 0.5f
            val h = (wb.bottomNorm - wb.topNorm).coerceAtLeast(0.008f)
            val currentLine = lines.lastOrNull()
            val sameLine = if (currentLine != null) {
                val ref = currentLine.last()
                val refCy = (ref.topNorm + ref.bottomNorm) * 0.5f
                val refH = (ref.bottomNorm - ref.topNorm).coerceAtLeast(0.008f)
                kotlin.math.abs(cy - refCy) <= max(h, refH) * 0.68f && wb.leftNorm >= ref.leftNorm - 0.04f
            } else false
            if (sameLine && currentLine != null) {
                currentLine.add(wb)
            } else {
                lines.add(mutableListOf(wb))
            }
        }
        return lines.map { line ->
            val joined = line.map { it.word.trim() }.filter { it.isNotEmpty() }.joinToString(" ")
            WordBoundingBox(
                word = joined,
                leftNorm = line.minOf { it.leftNorm }.coerceIn(0f, 1f),
                topNorm = line.minOf { it.topNorm }.coerceIn(0f, 1f),
                rightNorm = line.maxOf { it.rightNorm }.coerceIn(0f, 1f),
                bottomNorm = line.maxOf { it.bottomNorm }.coerceIn(0f, 1f)
            )
        }
    }

    /**
     * Maps a normalized pointer coordinate from a dragged selection handle onto the nearest word
     * index in reading order, snapping cleanly to the closest visual line first and then horizontally.
     */
    fun findNearestWordIndexInReadingOrder(
        orderedWords: List<WordBoundingBox>,
        xNorm: Float,
        yNorm: Float
    ): Int? {
        if (orderedWords.isEmpty()) return null
        val cx = xNorm.coerceIn(0f, 1f)
        val cy = yNorm.coerceIn(0f, 1f)

        // 1. Direct containment hit (with tiny tolerance)
        val padX = 0.008f
        val padY = 0.008f
        val directIdx = orderedWords.indices.firstOrNull { i ->
            val b = orderedWords[i]
            cx in (b.leftNorm - padX)..(b.rightNorm + padX) &&
                cy in (b.topNorm - padY)..(b.bottomNorm + padY)
        }
        if (directIdx != null) return directIdx

        // 2. Group indices into visual lines to prevent jumping sideways to adjacent lines
        val indexedLines = mutableListOf<MutableList<Int>>()
        for (i in orderedWords.indices) {
            val wb = orderedWords[i]
            val wCy = (wb.topNorm + wb.bottomNorm) * 0.5f
            val wH = (wb.bottomNorm - wb.topNorm).coerceAtLeast(0.008f)
            val prevLine = indexedLines.lastOrNull()
            val sameLine = if (prevLine != null) {
                val ref = orderedWords[prevLine.first()]
                val refCy = (ref.topNorm + ref.bottomNorm) * 0.5f
                val refH = (ref.bottomNorm - ref.topNorm).coerceAtLeast(0.008f)
                kotlin.math.abs(wCy - refCy) <= max(wH, refH) * 0.65f
            } else false
            if (sameLine && prevLine != null) {
                prevLine.add(i)
            } else {
                indexedLines.add(mutableListOf(i))
            }
        }

        // Find vertically closest line to finger Y
        val bestLine = indexedLines.minByOrNull { line ->
            val top = line.minOf { orderedWords[it].topNorm }
            val bot = line.maxOf { orderedWords[it].bottomNorm }
            when {
                cy < top -> top - cy
                cy > bot -> cy - bot
                else -> 0f
            }
        } ?: return null

        // Snap horizontally within that line
        val firstWord = orderedWords[bestLine.first()]
        val lastWord = orderedWords[bestLine.last()]
        if (cx <= firstWord.leftNorm) return bestLine.first()
        if (cx >= lastWord.rightNorm) return bestLine.last()

        return bestLine.minByOrNull { idx ->
            val b = orderedWords[idx]
            when {
                cx < b.leftNorm -> b.leftNorm - cx
                cx > b.rightNorm -> cx - b.rightNorm
                else -> 0f
            }
        }
    }

    /**
     * Strictly text-only snapping for Highlight, Underline, and Strikethrough:
     * NEVER highlights or strikes blank whitespace/margins — only detected text words & reading lines!
     */
    fun resolveTextMarkupLineRects(
        words: List<WordBoundingBox>,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        isSingleTap: Boolean
    ): List<WordBoundingBox> {
        if (words.isEmpty()) return emptyList()

        // 1. Group words into horizontal visual reading lines
        val sortedByY = words.sortedWith(compareBy({ (it.topNorm + it.bottomNorm) * 0.5f }, { it.leftNorm }))
        val lines = mutableListOf<MutableList<WordBoundingBox>>()
        for (wb in sortedByY) {
            val cy = (wb.topNorm + wb.bottomNorm) * 0.5f
            val h = (wb.bottomNorm - wb.topNorm).coerceAtLeast(0.008f)
            val matchingLine = lines.firstOrNull { line ->
                val ref = line.first()
                val refCy = (ref.topNorm + ref.bottomNorm) * 0.5f
                val refH = (ref.bottomNorm - ref.topNorm).coerceAtLeast(0.008f)
                kotlin.math.abs(cy - refCy) <= max(h, refH) * 0.62f
            }
            if (matchingLine != null) {
                matchingLine.add(wb)
            } else {
                lines.add(mutableListOf(wb))
            }
        }
        lines.forEach { it.sortBy { w -> w.leftNorm } }
        lines.sortBy { line -> line.minOf { it.topNorm } }

        // Single tap: strictly hit a real word box (tiny finger pad only — tapping blank space returns empty!)
        if (isSingleTap) {
            val hitPadX = 0.009f
            val hitPadY = 0.007f
            val directHits = words.filter { wb ->
                startX in (wb.leftNorm - hitPadX)..(wb.rightNorm + hitPadX) &&
                    startY in (wb.topNorm - hitPadY)..(wb.bottomNorm + hitPadY)
            }
            val best = directHits.minByOrNull { wb ->
                val cx = (wb.leftNorm + wb.rightNorm) * 0.5f
                val cy = (wb.topNorm + wb.bottomNorm) * 0.5f
                kotlin.math.hypot((startX - cx).toDouble(), (startY - cy).toDouble())
            } ?: return emptyList()
            return listOf(padMarkupBox(best))
        }

        // Drag: strictly select only words on lines whose vertical band overlaps the drag
        val minX = min(startX, endX)
        val maxX = max(startX, endX)
        val minY = min(startY, endY)
        val maxY = max(startY, endY)

        val lineVertPad = 0.005f
        val overlappedIndices = lines.indices.filter { idx ->
            val line = lines[idx]
            val lineTop = line.minOf { it.topNorm } - lineVertPad
            val lineBottom = line.maxOf { it.bottomNorm } + lineVertPad
            lineBottom >= minY && lineTop <= maxY
        }
        if (overlappedIndices.isEmpty()) return emptyList()

        val selectedByLine = LinkedHashMap<Int, MutableList<WordBoundingBox>>()

        if (overlappedIndices.size == 1) {
            // Single-line horizontal drag: strictly words overlapping [minX..maxX] on that line
            val lineIdx = overlappedIndices.first()
            val hits = lines[lineIdx].filter { wb ->
                wb.rightNorm >= minX - 0.004f && wb.leftNorm <= maxX + 0.004f
            }
            if (hits.isNotEmpty()) {
                selectedByLine[lineIdx] = hits.toMutableList()
            }
        } else {
            // Multi-line reading-order selection: first line from anchorStartX -> end, middle lines full, last line start -> anchorEndX
            val topX = if (startY <= endY) startX else endX
            val botX = if (startY <= endY) endX else startX
            val firstIdx = overlappedIndices.first()
            val lastIdx = overlappedIndices.last()

            // Respect two-column PDFs: if both drag endpoints stay strictly on one side of a wide column gutter, keep middle lines in that column
            val allOnLeftHalf = max(topX, botX) < 0.48f && lines.any { line ->
                line.any { it.rightNorm < 0.47f } && line.any { it.leftNorm > 0.53f }
            }
            val allOnRightHalf = min(topX, botX) > 0.52f && lines.any { line ->
                line.any { it.rightNorm < 0.47f } && line.any { it.leftNorm > 0.53f }
            }
            fun inColumn(wb: WordBoundingBox): Boolean = when {
                allOnLeftHalf -> wb.rightNorm <= 0.50f
                allOnRightHalf -> wb.leftNorm >= 0.50f
                else -> true
            }

            for (idx in firstIdx..lastIdx) {
                val line = lines[idx].filter(::inColumn)
                if (line.isEmpty()) continue
                val picked = when (idx) {
                    firstIdx -> line.filter { it.rightNorm >= topX - 0.004f }
                    lastIdx -> line.filter { it.leftNorm <= botX + 0.004f }
                    else -> line
                }
                if (picked.isNotEmpty()) {
                    selectedByLine[idx] = picked.toMutableList()
                }
            }
        }

        if (selectedByLine.isEmpty()) return emptyList()

        // Split wide horizontal gaps (> 7% of page width, e.g. table/column gaps) so empty gaps between columns aren't highlighted
        val result = mutableListOf<WordBoundingBox>()
        selectedByLine.entries.sortedBy { it.key }.forEach { (_, lineWords) ->
            val sorted = lineWords.sortedBy { it.leftNorm }
            val segments = mutableListOf<MutableList<WordBoundingBox>>()
            for (wb in sorted) {
                val cur = segments.lastOrNull()
                if (cur == null || wb.leftNorm - cur.last().rightNorm > 0.075f) {
                    segments.add(mutableListOf(wb))
                } else {
                    cur.add(wb)
                }
            }
            segments.forEach { seg ->
                val merged = WordBoundingBox(
                    word = seg.joinToString(" ") { it.word }.trim(),
                    leftNorm = seg.minOf { it.leftNorm },
                    topNorm = seg.minOf { it.topNorm },
                    rightNorm = seg.maxOf { it.rightNorm },
                    bottomNorm = seg.maxOf { it.bottomNorm }
                )
                result.add(padMarkupBox(merged))
            }
        }
        return result
    }

    private fun padMarkupBox(wb: WordBoundingBox): WordBoundingBox = WordBoundingBox(
        word = wb.word,
        leftNorm = (wb.leftNorm - 0.002f).coerceIn(0f, 0.99f),
        topNorm = (wb.topNorm - 0.001f).coerceIn(0f, 0.99f),
        rightNorm = (wb.rightNorm + 0.002f).coerceIn(0.01f, 1f),
        bottomNorm = (wb.bottomNorm + 0.001f).coerceIn(0.01f, 1f)
    )

    fun getOriginalsDir(context: Context): File =
        File(context.filesDir, "originals").apply { mkdirs() }

    fun getOriginalBackupFile(context: Context, docId: Long): File =
        File(getOriginalsDir(context), "doc_${docId}_orig.pdf")

    /**
     * Returns the untouched original PDF backup if annotations have been saved into doc.filePath,
     * preventing double-drawing and raster quality loss inside the interactive reader.
     */
    fun getCleanSourcePdfFile(context: Context, doc: DocumentEntity): File {
        val backup = getOriginalBackupFile(context, doc.id)
        return if (backup.exists() && backup.length() > 0L) backup else File(doc.filePath)
    }

    /**
     * Permanently saves/burns all current annotations directly into the PDF file (`doc.filePath`)
     * using the clean untouched original as source so highlights, underlines, strikethroughs, and
     * saved edits are immediately embedded in the real PDF file while preserving crispness.
     */
    suspend fun saveAnnotationsIntoPdfFile(
        context: Context,
        doc: DocumentEntity,
        annotations: List<AnnotationEntity>
    ): Long? = withContext(Dispatchers.IO) {
        val destFile = File(doc.filePath)
        if (!destFile.exists()) return@withContext null

        val backupFile = getOriginalBackupFile(context, doc.id)
        if (!backupFile.exists() || backupFile.length() == 0L) {
            try {
                destFile.copyTo(backupFile, overwrite = true)
            } catch (_: Exception) {
                return@withContext null
            }
        }

        // If all annotations were removed, simply restore the untouched original PDF directly!
        if (annotations.isEmpty()) {
            try {
                backupFile.copyTo(destFile, overwrite = true)
                return@withContext destFile.length()
            } catch (_: Exception) {
                return@withContext null
            }
        }

        val pageCount = getPdfPageCount(backupFile)
        if (pageCount <= 0) return@withContext null

        val tmpFile = File(destFile.parentFile ?: context.cacheDir, "${destFile.name}.saving.tmp")
        val outDoc = PdfDocument()
        val byPage = annotations.groupBy { it.pageIndex }
        try {
            for (i in 0 until pageCount) {
                val bmp = renderPdfPage(backupFile, i, targetWidthPx = 1120) ?: continue
                val pageW = 595
                val pageH = max(400, (595f * bmp.height / max(1, bmp.width)).toInt())
                val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, i + 1).create()
                val page = outDoc.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawBitmap(bmp, null, RectF(0f, 0f, pageW.toFloat(), pageH.toFloat()), null)

                byPage[i].orEmpty().forEach { ann ->
                    drawAnnotationOnCanvas(context, canvas, ann, pageW.toFloat(), pageH.toFloat())
                }

                outDoc.finishPage(page)
                bmp.recycle()
            }
            FileOutputStream(tmpFile).use { outDoc.writeTo(it) }
            outDoc.close()

            invalidateRendererCache(destFile)
            if (!tmpFile.renameTo(destFile)) {
                tmpFile.copyTo(destFile, overwrite = true)
                tmpFile.delete()
            }
            invalidateRendererCache(destFile)
            destFile.length()
        } catch (_: Exception) {
            runCatching { outDoc.close() }
            runCatching { tmpFile.delete() }
            null
        }
    }

    fun getLibraryDir(context: Context): File =
        File(context.filesDir, "library").apply { mkdirs() }

    fun getExportsDir(context: Context): File =
        File(context.filesDir, "exports").apply { mkdirs() }

    fun getVoiceNotesDir(context: Context): File =
        File(context.filesDir, "voice_notes").apply { mkdirs() }

    suspend fun getPdfPageCount(file: File): Int = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext 0
        withCachedRenderer(file) { renderer -> renderer.pageCount } ?: 0
    }

    suspend fun renderPdfPage(
        file: File,
        pageIndex: Int,
        targetWidthPx: Int = 1080,
        autoCropMargins: Boolean = false,
        contrastBooster: Boolean = false,
        sepiaTint: Boolean = false
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext null
        val clampedTargetWidth = targetWidthPx.coerceIn(120, 2800)
        val rawBmp = withCachedRenderer(file) { renderer ->
            if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withCachedRenderer null
            renderer.openPage(pageIndex).use { page ->
                val scale = clampedTargetWidth.toFloat() / max(1, page.width)
                val w = max(1, (page.width * scale).toInt())
                val h = max(1, (page.height * scale).toInt())
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val bg = if (sepiaTint) Color.parseColor("#F5EDD9") else Color.WHITE
                bmp.eraseColor(bg)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bmp
            }
        } ?: return@withContext null

        try {
            var processed = rawBmp
            if (autoCropMargins) {
                processed = cropWhiteMargins(processed)
            }
            if (contrastBooster) {
                processed = boostScanContrast(processed)
            }
            processed
        } catch (_: Exception) {
            rawBmp
        }
    }

    /**
     * Renders only the visible normalized sub-region of a PDF page directly from vector paths
     * using a strictly isotropic (uniform) scale so zoomed text stays razor-sharp with zero distortion.
     */
    suspend fun renderPdfPageRegion(
        file: File,
        pageIndex: Int,
        normLeft: Float,
        normTop: Float,
        normRight: Float,
        normBottom: Float,
        outWidthPx: Int,
        outHeightPx: Int,
        contrastBooster: Boolean = false,
        sepiaTint: Boolean = false
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext null
        val l = normLeft.coerceIn(0f, 0.999f)
        val t = normTop.coerceIn(0f, 0.999f)
        val r = normRight.coerceIn(l + 0.001f, 1f)
        val b = normBottom.coerceIn(t + 0.001f, 1f)
        val maxW = outWidthPx.coerceIn(64, 2400).toFloat()
        val maxH = outHeightPx.coerceIn(64, 2800).toFloat()

        val rawBmp = withCachedRenderer(file) { renderer ->
            if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withCachedRenderer null
            renderer.openPage(pageIndex).use { page ->
                val pageW = max(1, page.width).toFloat()
                val pageH = max(1, page.height).toFloat()
                val regionW = ((r - l) * pageW).coerceAtLeast(1f)
                val regionH = ((b - t) * pageH).coerceAtLeast(1f)
                // Strictly uniform scale on X & Y guarantees zero horizontal/vertical text distortion
                val scale = minOf(maxW / regionW, maxH / regionH)
                val bmpW = max(1, kotlin.math.round(regionW * scale).toInt()).coerceAtMost(2400)
                val bmpH = max(1, kotlin.math.round(regionH * scale).toInt()).coerceAtMost(2800)

                val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                val bg = if (sepiaTint) Color.parseColor("#F5EDD9") else Color.WHITE
                bmp.eraseColor(bg)
                val matrix = Matrix().apply {
                    postTranslate(-l * pageW, -t * pageH)
                    postScale(scale, scale)
                }
                page.render(bmp, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bmp
            }
        } ?: return@withContext null

        try {
            if (contrastBooster) boostScanContrast(rawBmp) else rawBmp
        } catch (_: Exception) {
            rawBmp
        }
    }

    private fun cropWhiteMargins(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val step = max(2, min(w, h) / 160)
        var minX = w
        var minY = h
        var maxX = 0
        var maxY = 0
        for (y in 0 until h step step) {
            for (x in 0 until w step step) {
                val p = src.getPixel(x, y)
                val r = Color.red(p)
                val g = Color.green(p)
                val b = Color.blue(p)
                if (r < 242 || g < 242 || b < 236) {
                    if (x < minX) minX = x
                    if (y < minY) minY = y
                    if (x > maxX) maxX = x
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX <= minX + 40 || maxY <= minY + 40) return src
        val pad = max(8, min(w, h) / 68)
        val left = max(0, minX - pad)
        val top = max(0, minY - pad)
        val right = min(w, maxX + pad)
        val bottom = min(h, maxY + pad)
        return Bitmap.createBitmap(src, left, top, right - left, bottom - top)
    }

    fun boostScanContrast(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val contrast = 1.45f
        val translate = (-0.5f * contrast + 0.5f) * 255f + 12f
        val cm = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(cm) }
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    suspend fun runOnDeviceOcr(bitmap: Bitmap): String = withContext(Dispatchers.Default) {
        suspendCancellableCoroutine { cont ->
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val image = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    recognizer.close()
                    if (cont.isActive) cont.resume(visionText.text.trim())
                }
                .addOnFailureListener {
                    recognizer.close()
                    if (cont.isActive) cont.resume("")
                }
        }
    }

    /**
     * Detects text lines/table cells with exact normalized bounding boxes on a rendered PDF bitmap
     * so translations can be overlaid directly on top of the original PDF without changing layout.
     */
    suspend fun detectTextLineBlocks(bitmap: Bitmap): List<TranslatedTextBlock> = withContext(Dispatchers.Default) {
        val w = bitmap.width.toFloat().coerceAtLeast(1f)
        val h = bitmap.height.toFloat().coerceAtLeast(1f)
        suspendCancellableCoroutine { cont ->
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val image = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    recognizer.close()
                    val blocks = mutableListOf<TranslatedTextBlock>()
                    var nextId = 0
                    for (block in visionText.textBlocks) {
                        for (line in block.lines) {
                            val box = line.boundingBox ?: continue
                            val txt = line.text.trim()
                            if (txt.length < 2) continue
                            blocks.add(
                                TranslatedTextBlock(
                                    id = nextId++,
                                    originalText = txt,
                                    translatedText = txt,
                                    leftNorm = (box.left / w).coerceIn(0f, 1f),
                                    topNorm = (box.top / h).coerceIn(0f, 1f),
                                    rightNorm = (box.right / w).coerceIn(0f, 1f),
                                    bottomNorm = (box.bottom / h).coerceIn(0f, 1f)
                                )
                            )
                        }
                    }
                    if (cont.isActive) cont.resume(blocks)
                }
                .addOnFailureListener {
                    recognizer.close()
                    if (cont.isActive) cont.resume(emptyList())
                }
        }
    }

    suspend fun extractFullPdfTextViaOcr(file: File, maxPages: Int = 8): String = withContext(Dispatchers.IO) {
        val count = min(getPdfPageCount(file), maxPages)
        val sb = StringBuilder()
        for (i in 0 until count) {
            val bmp = renderPdfPage(file, i, targetWidthPx = 1200) ?: continue
            val pageText = runOnDeviceOcr(bmp)
            if (pageText.isNotBlank()) {
                if (sb.isNotEmpty()) sb.append("\n\n--- Page ${i + 1} ---\n")
                else sb.append("--- Page 1 ---\n")
                sb.append(pageText)
            }
            bmp.recycle()
        }
        sb.toString()
    }

    suspend fun createBlankPdf(
        context: Context,
        title: String,
        pageCount: Int,
        template: BlankPageTemplate,
        initialNotes: String = ""
    ): DocumentEntity = withContext(Dispatchers.IO) {
        val safeName = title.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "Untitled" }
        val file = File(getLibraryDir(context), "${safeName}_${System.currentTimeMillis()}.pdf")
        val doc = PdfDocument()
        val pageW = 595
        val pageH = 842
        val linePaint = Paint().apply {
            color = Color.parseColor("#D6DCE5")
            strokeWidth = 1f
        }
        val marginPaint = Paint().apply {
            color = Color.parseColor("#E39B8F")
            strokeWidth = 1.4f
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1B2A4A")
            textSize = 20f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2A2F3A")
            textSize = 13f
        }

        val safePages = pageCount.coerceIn(1, 50)
        for (i in 0 until safePages) {
            val info = PdfDocument.PageInfo.Builder(pageW, pageH, i + 1).create()
            val page = doc.startPage(info)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            when (template) {
                BlankPageTemplate.BLANK -> Unit
                BlankPageTemplate.LINED -> {
                    var y = 84f
                    while (y < pageH - 48f) {
                        canvas.drawLine(48f, y, pageW - 48f, y, linePaint)
                        y += 28f
                    }
                    canvas.drawLine(82f, 48f, 82f, pageH - 48f, marginPaint)
                }
                BlankPageTemplate.GRID -> {
                    var x = 36f
                    while (x < pageW - 36f) {
                        canvas.drawLine(x, 36f, x, pageH - 36f, linePaint)
                        x += 24f
                    }
                    var y = 36f
                    while (y < pageH - 36f) {
                        canvas.drawLine(36f, y, pageW - 36f, y, linePaint)
                        y += 24f
                    }
                }
                BlankPageTemplate.CORNELL -> {
                    canvas.drawLine(42f, 96f, pageW - 42f, 96f, marginPaint)
                    canvas.drawLine(178f, 96f, 178f, pageH - 140f, marginPaint)
                    canvas.drawLine(42f, pageH - 140f, pageW - 42f, pageH - 140f, marginPaint)
                    canvas.drawText("CUES & KEYWORDS", 48f, 114f, bodyPaint)
                    canvas.drawText("NOTES", 190f, 114f, bodyPaint)
                    canvas.drawText("SUMMARY", 48f, pageH - 120f, bodyPaint)
                }
            }

            if (i == 0) {
                canvas.drawText(title, 48f, 62f, titlePaint)
                if (initialNotes.isNotBlank()) {
                    val layout = StaticLayout.Builder.obtain(
                        initialNotes, 0, initialNotes.length, bodyPaint, pageW - 110
                    ).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(6f, 1f).build()
                    canvas.save()
                    canvas.translate(54f, 118f)
                    layout.draw(canvas)
                    canvas.restore()
                }
            }
            doc.finishPage(page)
        }
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()

        DocumentEntity(
            title = title,
            filePath = file.absolutePath,
            format = DocFormat.PDF.name,
            folderName = "Created",
            fileSizeBytes = file.length(),
            pageCount = safePages,
            extractedTextCache = "$title\n$initialNotes"
        )
    }

    private fun drawAnnotationOnCanvas(
        context: Context,
        canvas: Canvas,
        ann: AnnotationEntity,
        w: Float,
        h: Float
    ) {
        val left = ann.xNorm * w
        val top = ann.yNorm * h
        val rectW = ann.widthNorm * w
        val rectH = ann.heightNorm * h
        val rect = RectF(left, top, left + rectW, top + rectH)
        val colorInt = ann.colorArgb.toInt()
        val type = AnnotationType.entries.firstOrNull { it.name == ann.type } ?: return

        when (type) {
            AnnotationType.HIGHLIGHT -> {
                val r = Color.red(colorInt)
                val g = Color.green(colorInt)
                val b = Color.blue(colorInt)
                val isYellow = r >= 225 && g >= 185 && b <= 115
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
                    color = if (isYellow) Color.parseColor("#FFD600") else colorInt
                }
                canvas.drawRect(rect, p)
            }
            AnnotationType.UNDERLINE -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = (colorInt or 0xFF000000.toInt())
                    strokeWidth = 2.1f
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(rect.left, rect.bottom, rect.right, rect.bottom, p)
            }
            AnnotationType.STRIKETHROUGH -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = (colorInt or 0xFF000000.toInt())
                    strokeWidth = 2.0f
                    strokeCap = Paint.Cap.ROUND
                }
                val midY = rect.top + rect.height() * 0.54f
                canvas.drawLine(rect.left, midY, rect.right, midY, p)
            }
            AnnotationType.REDACTION -> {
                val p = Paint().apply { color = Color.BLACK; style = Paint.Style.FILL }
                canvas.drawRect(rect, p)
            }
            AnnotationType.SHAPE_BOX -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colorInt or 0xFF000000.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                }
                canvas.drawRect(rect, p)
            }
            AnnotationType.SHAPE_CIRCLE -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colorInt or 0xFF000000.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                }
                canvas.drawOval(rect, p)
            }
            AnnotationType.SHAPE_ARROW -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colorInt or 0xFF000000.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(rect.left, rect.top, rect.right, rect.bottom, p)
                val angle = atan2((rect.bottom - rect.top).toDouble(), (rect.right - rect.left).toDouble())
                val headLen = 14.0
                val x1 = rect.right - headLen * cos(angle - 0.5)
                val y1 = rect.bottom - headLen * sin(angle - 0.5)
                val x2 = rect.right - headLen * cos(angle + 0.5)
                val y2 = rect.bottom - headLen * sin(angle + 0.5)
                canvas.drawLine(rect.right, rect.bottom, x1.toFloat(), y1.toFloat(), p)
                canvas.drawLine(rect.right, rect.bottom, x2.toFloat(), y2.toFloat(), p)
            }
            AnnotationType.STICKY_NOTE, AnnotationType.SHAPE_CALLOUT -> {
                val pageW = w.coerceAtLeast(100f)
                val pageH = h.coerceAtLeast(100f)
                val bubbleStyle = CommentBubbleStyle.fromJson(ann.extraPathOrLabel)
                val txt = ann.textContent.ifBlank { ann.extraPathOrLabel.takeIf { !it.trimStart().startsWith("{") }.orEmpty() }.trim()
                if (txt.isNotEmpty()) {
                    val fontPt = (10.5f * bubbleStyle.scale).coerceIn(7f, 26f)
                    val padX = (9f * bubbleStyle.scale).coerceIn(6f, 20f)
                    val padY = (6f * bubbleStyle.scale).coerceIn(4f, 14f)
                    val tailH = (8f * bubbleStyle.scale).coerceIn(5f, 16f)
                    val cornerR = (10f * bubbleStyle.scale).coerceIn(6f, 18f)
                    val maxContentW = ((pageW * bubbleStyle.maxWidthNorm) - padX * 2f).toInt().coerceIn(56, (pageW * 0.86f).toInt().coerceAtLeast(60))

                    val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#181C24")
                        textSize = fontPt
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                    }
                    val tempLayout = StaticLayout.Builder.obtain(txt, 0, txt.length, textPaint, maxContentW)
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                        .build()
                    var measuredTextW = 0f
                    for (lineIdx in 0 until tempLayout.lineCount) {
                        measuredTextW = max(measuredTextW, tempLayout.getLineWidth(lineIdx))
                    }
                    val actualContentW = measuredTextW.toInt().coerceIn(28, maxContentW)
                    val finalLayout = StaticLayout.Builder.obtain(txt, 0, txt.length, textPaint, actualContentW)
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                        .build()

                    val bubbleW = actualContentW + padX * 2f
                    val bubbleH = finalLayout.height + padY * 2f
                    val anchorX = (ann.xNorm * pageW).coerceIn(6f, pageW - 6f)
                    val anchorY = (ann.yNorm * pageH).coerceIn(6f, pageH - 6f)
                    val bLeft = (anchorX - bubbleW * 0.18f).coerceIn(6f, (pageW - bubbleW - 6f).coerceAtLeast(6f))
                    val bTop = (anchorY - bubbleH - tailH).coerceIn(6f, (pageH - bubbleH - tailH - 6f).coerceAtLeast(6f))
                    val bRect = RectF(bLeft, bTop, bLeft + bubbleW, bTop + bubbleH)

                    val baseFillColor = if (type == AnnotationType.STICKY_NOTE) {
                        Color.argb(175, 255, 251, 235) // Translucent comic cream-yellow
                    } else {
                        Color.argb(170, 224, 242, 254) // Translucent comic sky tint
                    }
                    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = baseFillColor
                        style = Paint.Style.FILL
                    }
                    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(210, 30, 41, 59)
                        style = Paint.Style.STROKE
                        strokeWidth = (1.35f * bubbleStyle.scale).coerceIn(1f, 2.6f)
                        strokeJoin = Paint.Join.ROUND
                    }

                    // Comic speech bubble body + crisp speech tail pointing toward anchor
                    val tailBaseX = anchorX.coerceIn(bRect.left + cornerR + 4f, (bRect.right - cornerR - 10f).coerceAtLeast(bRect.left + cornerR + 4f))
                    val tailW = (10f * bubbleStyle.scale).coerceIn(6f, 18f)
                    val bubblePath = Path().apply {
                        addRoundRect(bRect, cornerR, cornerR, Path.Direction.CW)
                    }
                    val tailPath = Path().apply {
                        moveTo(tailBaseX, bRect.bottom - 1f)
                        lineTo((tailBaseX - tailW * 0.35f).coerceIn(4f, pageW - 4f), bRect.bottom + tailH)
                        lineTo((tailBaseX + tailW).coerceAtMost(bRect.right - cornerR * 0.5f), bRect.bottom - 1f)
                        close()
                    }
                    canvas.drawPath(bubblePath, fillPaint)
                    canvas.drawPath(tailPath, fillPaint)
                    canvas.drawPath(bubblePath, borderPaint)
                    canvas.drawLine(
                        tailBaseX, bRect.bottom,
                        (tailBaseX - tailW * 0.35f).coerceIn(4f, pageW - 4f), bRect.bottom + tailH,
                        borderPaint
                    )
                    canvas.drawLine(
                        (tailBaseX - tailW * 0.35f).coerceIn(4f, pageW - 4f), bRect.bottom + tailH,
                        (tailBaseX + tailW).coerceAtMost(bRect.right - cornerR * 0.5f), bRect.bottom,
                        borderPaint
                    )

                    canvas.save()
                    canvas.translate(bRect.left + padX, bRect.top + padY)
                    finalLayout.draw(canvas)
                    canvas.restore()
                }
            }
            AnnotationType.TEXT_BOX, AnnotationType.FORM_FIELD, AnnotationType.EDIT_TEXT -> {
                val meta = PdfTextStyleMeta.fromJson(ann.extraPathOrLabel)
                if (type == AnnotationType.EDIT_TEXT || meta.coverBackground) {
                    val bgPaint = Paint().apply {
                        color = meta.bgColorArgb or 0xFF000000.toInt()
                        style = Paint.Style.FILL
                    }
                    canvas.drawRect(rect, bgPaint)
                }

                val inkColor = colorInt or 0xFF000000.toInt()
                val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = inkColor
                    textSize = meta.fontSizeSp.coerceIn(7f, 38f)
                    typeface = PdfFontManager.resolveAndroidTypeface(context, meta.fontFamily, meta.isBold, meta.isItalic)
                    isUnderlineText = meta.isUnderlined
                }
                val txt = ann.textContent.ifBlank { meta.label }
                if (txt.isNotBlank()) {
                    val padX = 2f
                    val padY = 1f
                    val availW = max(40, (rect.width() - padX * 2f).toInt())
                    val layoutAlign = when (meta.alignment.uppercase()) {
                        "CENTER" -> Layout.Alignment.ALIGN_CENTER
                        "RIGHT" -> Layout.Alignment.ALIGN_OPPOSITE
                        else -> Layout.Alignment.ALIGN_NORMAL
                    }
                    val layout = StaticLayout.Builder.obtain(txt, 0, txt.length, textPaint, availW)
                        .setAlignment(layoutAlign)
                        .build()
                    canvas.save()
                    canvas.translate(rect.left + padX, rect.top + padY)
                    layout.draw(canvas)
                    canvas.restore()
                }
            }
            AnnotationType.STAMP -> {
                val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colorInt or 0xFF000000.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = 2.8f
                }
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colorInt or 0xFF000000.toInt()
                    textSize = 14f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.save()
                canvas.rotate(-10f, rect.centerX(), rect.centerY())
                canvas.drawRoundRect(rect, 6f, 6f, border)
                canvas.drawText(
                    ann.textContent.ifBlank { "APPROVED" },
                    rect.centerX(),
                    rect.centerY() + 5f,
                    textPaint
                )
                canvas.restore()
            }
            AnnotationType.FREEHAND, AnnotationType.SIGNATURE -> {
                // Support transparent image signatures stored in extraPathOrLabel (ignore "sw:" stroke width tags)
                val isImageSig = type == AnnotationType.SIGNATURE &&
                    ann.extraPathOrLabel.isNotBlank() &&
                    !ann.extraPathOrLabel.startsWith("sw:")
                if (isImageSig) {
                    val sigFile = File(ann.extraPathOrLabel)
                    if (sigFile.exists()) {
                        val sigBmp = BitmapFactory.decodeFile(sigFile.absolutePath)
                        if (sigBmp != null) {
                            canvas.drawBitmap(sigBmp, null, rect, Paint(Paint.FILTER_BITMAP_FLAG))
                            sigBmp.recycle()
                            return
                        }
                    }
                }
                val parsedSw = ann.extraPathOrLabel.removePrefix("sw:").toFloatOrNull()
                val strokeW = parsedSw?.div(2f)?.coerceIn(1.2f, 6.5f)
                    ?: if (type == AnnotationType.SIGNATURE) 2.5f else 3.2f
                val strokeList = parseNormalizedStrokes(ann.strokePointsJson)
                if (strokeList.isNotEmpty()) {
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = colorInt or 0xFF000000.toInt()
                        style = Paint.Style.STROKE
                        strokeWidth = strokeW
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                    }
                    strokeList.forEach { pts ->
                        if (pts.size >= 2) {
                            val path = Path()
                            path.moveTo(pts[0].first * w, pts[0].second * h)
                            for (idx in 1 until pts.size) {
                                path.lineTo(pts[idx].first * w, pts[idx].second * h)
                            }
                            canvas.drawPath(path, p)
                        } else if (pts.size == 1) {
                            canvas.drawPoint(pts[0].first * w, pts[0].second * h, p)
                        }
                    }
                }
            }
            AnnotationType.IMAGE -> {
                val imgFile = File(ann.extraPathOrLabel)
                if (imgFile.exists()) {
                    val imgBmp = BitmapFactory.decodeFile(imgFile.absolutePath)
                    if (imgBmp != null) {
                        canvas.drawBitmap(imgBmp, null, rect, Paint(Paint.FILTER_BITMAP_FLAG))
                        imgBmp.recycle()
                    }
                }
            }
        }
    }

    /**
     * Foxit-style PDF text sampling: snaps to an existing text line if tapped, samples the exact
     * PDF paper color & ink color directly from the rendered page bitmap, and estimates matching font size.
     */
    suspend fun samplePdfTextTarget(
        bitmap: Bitmap,
        xNorm: Float,
        yNorm: Float,
        context: Context? = null,
        pdfFile: File? = null
    ): SampledPdfEditTarget = withContext(Dispatchers.Default) {
        val bw = bitmap.width.coerceAtLeast(1)
        val bh = bitmap.height.coerceAtLeast(1)
        val lines = detectTextLineBlocks(bitmap)
        val hit = lines.firstOrNull { line ->
            xNorm in (line.leftNorm - 0.02f)..(line.rightNorm + 0.02f) &&
                yNorm in (line.topNorm - 0.015f)..(line.bottomNorm + 0.015f)
        }

        val targetLeft = hit?.leftNorm ?: (xNorm - 0.02f).coerceIn(0.02f, 0.72f)
        val targetTop = hit?.topNorm ?: (yNorm - 0.014f).coerceIn(0.02f, 0.92f)
        val targetW = if (hit != null) (hit.rightNorm - hit.leftNorm).coerceIn(0.12f, 0.94f) else 0.42f
        val targetH = if (hit != null) (hit.bottomNorm - hit.topNorm).coerceIn(0.022f, 0.14f) else 0.036f

        // Sample paper background from perimeter pixels & ink color from darkest pixels inside box
        val pxLeft = (targetLeft * bw).toInt().coerceIn(0, bw - 1)
        val pxTop = (targetTop * bh).toInt().coerceIn(0, bh - 1)
        val pxRight = ((targetLeft + targetW) * bw).toInt().coerceIn(pxLeft, bw - 1)
        val pxBottom = ((targetTop + targetH) * bh).toInt().coerceIn(pxTop, bh - 1)

        var brightestLuma = -1f
        var sampledBg = Color.WHITE
        var darkestLuma = 999f
        var sampledInk = Color.parseColor("#18181B")

        val stepX = max(1, (pxRight - pxLeft) / 14)
        val stepY = max(1, (pxBottom - pxTop) / 8)
        var py = pxTop
        while (py <= pxBottom) {
            var px = pxLeft
            while (px <= pxRight) {
                val c = bitmap.getPixel(px, py)
                val luma = 0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)
                if (luma > brightestLuma) {
                    brightestLuma = luma
                    sampledBg = c or 0xFF000000.toInt()
                }
                if (luma < darkestLuma && luma < 175f) {
                    darkestLuma = luma
                    sampledInk = c or 0xFF000000.toInt()
                }
                px += stepX
            }
            py += stepY
        }

        // Convert normalized line height to exact PDF pt size using actual page aspect ratio
        val pagePtH = 595f * (bh.toFloat() / bw.toFloat().coerceAtLeast(1f))
        val estPt = if (hit != null) {
            (targetH * pagePtH * 0.86f).coerceIn(7.5f, 34f)
        } else {
            12f
        }

        val recognized = if (context != null) {
            PdfFontManager.recognizePdfFont(
                context = context,
                pdfFile = pdfFile,
                pageBitmap = bitmap,
                boxLeftNorm = targetLeft,
                boxTopNorm = targetTop,
                boxWidthNorm = targetW,
                boxHeightNorm = targetH
            )
        } else null

        SampledPdfEditTarget(
            xNorm = targetLeft.coerceIn(0.01f, 0.92f),
            yNorm = targetTop.coerceIn(0.01f, 0.94f),
            widthNorm = targetW,
            heightNorm = targetH,
            existingText = hit?.originalText.orEmpty(),
            estimatedFontSizeSp = estPt,
            bgColorArgb = sampledBg,
            inkColorArgb = sampledInk,
            matchedExistingLine = hit != null,
            recognizedFont = recognized
        )
    }

    /**
     * Imports a signature photo via Photo Picker and automatically removes white/light paper
     * background into a crisp, trimmed transparent PNG ready to place on any PDF.
     */
    suspend fun createTransparentSignaturePng(
        context: Context,
        uri: Uri
    ): File? = withContext(Dispatchers.IO) {
        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: return@withContext null

        val maxDim = 900
        val scale = min(1f, maxDim.toFloat() / max(raw.width, raw.height).coerceAtLeast(1))
        val work = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                raw,
                max(1, (raw.width * scale).toInt()),
                max(1, (raw.height * scale).toInt()),
                true
            ).also { raw.recycle() }
        } else {
            raw
        }

        val w = work.width
        val h = work.height
        val pixels = IntArray(w * h)
        work.getPixels(pixels, 0, w, 0, 0, w, h)
        work.recycle()

        // Estimate paper brightness from image corners so off-white paper/shadowed photos still clean nicely
        val cornerSamples = listOf(
            pixels[0], pixels[w - 1], pixels[(h - 1) * w], pixels[h * w - 1]
        ).map { c -> 0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c) }
        val paperLuma = cornerSamples.average().toFloat().coerceIn(165f, 255f)
        val transparentCutoff = (paperLuma - 28f).coerceIn(135f, 222f)
        val solidInkCutoff = (transparentCutoff - 52f).coerceAtLeast(60f)

        var minX = w
        var minY = h
        var maxX = 0
        var maxY = 0

        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                val c = pixels[row + x]
                val aOrig = Color.alpha(c)
                if (aOrig < 20) {
                    pixels[row + x] = Color.TRANSPARENT
                    continue
                }
                val r = Color.red(c)
                val g = Color.green(c)
                val b = Color.blue(c)
                val luma = 0.299f * r + 0.587f * g + 0.114f * b
                val sat = max(r, max(g, b)) - min(r, min(g, b))

                // Keep colored ink (blue/navy/red pen) even if slightly lighter; strip neutral paper background
                val isPaper = luma >= transparentCutoff && sat < 28
                if (isPaper) {
                    pixels[row + x] = Color.TRANSPARENT
                } else {
                    val alpha = if (luma <= solidInkCutoff || sat >= 36) {
                        255
                    } else {
                        val t = ((transparentCutoff - luma) / (transparentCutoff - solidInkCutoff)).coerceIn(0f, 1f)
                        (t * 255f).toInt()
                    }
                    if (alpha > 18) {
                        // Slightly deepen ink contrast for crisp signing
                        val dr = (r * 0.85f).toInt().coerceIn(0, 255)
                        val dg = (g * 0.85f).toInt().coerceIn(0, 255)
                        val db = (b * 0.9f).toInt().coerceIn(0, 255)
                        pixels[row + x] = Color.argb(alpha, dr, dg, db)
                        if (x < minX) minX = x
                        if (x > maxX) maxX = x
                        if (y < minY) minY = y
                        if (y > maxY) maxY = y
                    } else {
                        pixels[row + x] = Color.TRANSPARENT
                    }
                }
            }
        }

        val cleaned = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        cleaned.setPixels(pixels, 0, w, 0, 0, w, h)

        val finalBmp = if (maxX > minX + 4 && maxY > minY + 4) {
            val pad = 8
            val cl = max(0, minX - pad)
            val ct = max(0, minY - pad)
            val cw = min(w - cl, (maxX - minX) + pad * 2)
            val ch = min(h - ct, (maxY - minY) + pad * 2)
            Bitmap.createBitmap(cleaned, cl, ct, cw, ch).also { cleaned.recycle() }
        } else {
            cleaned
        }

        val outFile = File(context.filesDir, "sig_img_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { finalBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        finalBmp.recycle()
        outFile
    }

    /**
     * Foxit Smart Redact: detects sensitive PII tokens (emails, phone numbers, ID/SSN/Aadhaar,
     * card numbers, or custom keyword) on a PDF page bitmap for 1-tap permanent redaction.
     */
    suspend fun detectSensitivePiiBoxes(
        bitmap: Bitmap,
        customKeyword: String = ""
    ): List<WordBoundingBox> = withContext(Dispatchers.Default) {
        val words = detectWordBoundingBoxes(bitmap)
        val emailRegex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
        val phoneOrIdRegex = Regex("(\\+?\\d[\\d\\-\\s().]{7,}\\d|\\d{3}-\\d{2}-\\d{4}|\\d{4}[\\s-]\\d{4}[\\s-]\\d{4})")
        val kw = customKeyword.trim().lowercase()

        words.filter { wb ->
            val t = wb.word.trim()
            emailRegex.containsMatchIn(t) ||
                phoneOrIdRegex.containsMatchIn(t) ||
                (kw.length >= 2 && t.lowercase().contains(kw))
        }
    }

    fun parseNormalizedPoints(json: String): List<Pair<Float, Float>> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            val list = ArrayList<Pair<Float, Float>>(arr.length())
            for (i in 0 until arr.length()) {
                val pair = arr.getJSONArray(i)
                list.add(pair.getDouble(0).toFloat() to pair.getDouble(1).toFloat())
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun serializeNormalizedPoints(points: List<Pair<Float, Float>>): String {
        val arr = JSONArray()
        points.forEach { (x, y) ->
            val p = JSONArray()
            p.put(x.toDouble())
            p.put(y.toDouble())
            arr.put(p)
        }
        return arr.toString()
    }

    /**
     * Parses either multi-stroke JSON ([[[x,y],...], ...]) or legacy single-stroke JSON ([[x,y],...]).
     */
    fun parseNormalizedStrokes(json: String): List<List<Pair<Float, Float>>> {
        if (json.isBlank()) return emptyList()
        return try {
            val outer = JSONArray(json)
            if (outer.length() == 0) return emptyList()
            val firstElem = outer.optJSONArray(0) ?: return emptyList()
            if (firstElem.length() > 0 && firstElem.optJSONArray(0) != null) {
                val strokes = ArrayList<List<Pair<Float, Float>>>(outer.length())
                for (s in 0 until outer.length()) {
                    val strokeArr = outer.optJSONArray(s) ?: continue
                    val pts = ArrayList<Pair<Float, Float>>(strokeArr.length())
                    for (i in 0 until strokeArr.length()) {
                        val pair = strokeArr.optJSONArray(i) ?: continue
                        if (pair.length() >= 2) {
                            pts.add(pair.getDouble(0).toFloat() to pair.getDouble(1).toFloat())
                        }
                    }
                    if (pts.isNotEmpty()) strokes.add(pts)
                }
                strokes
            } else {
                val single = parseNormalizedPoints(json)
                if (single.isNotEmpty()) listOf(single) else emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun serializeNormalizedStrokes(strokes: List<List<Pair<Float, Float>>>): String {
        val outer = JSONArray()
        strokes.filter { it.isNotEmpty() }.forEach { stroke ->
            val strokeArr = JSONArray()
            stroke.forEach { (x, y) ->
                val p = JSONArray()
                p.put(x.toDouble())
                p.put(y.toDouble())
                strokeArr.put(p)
            }
            outer.put(strokeArr)
        }
        return outer.toString()
    }

    fun printPdfDirect(context: Context, doc: DocumentEntity): Boolean {
        val file = File(doc.filePath)
        if (!file.exists()) return false
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("${doc.title}.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(max(1, doc.pageCount))
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.localizedMessage)
                }
            }
        }
        printManager.print("FolioPDF_${doc.title}", adapter, PrintAttributes.Builder().build())
        return true
    }

    fun pinDocumentToHomeScreen(
        context: Context,
        doc: DocumentEntity,
        coverBitmap: Bitmap? = null
    ): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
        val intent = Intent(context, MainActivity::class.java).apply {
            action = "com.example.ACTION_OPEN_DOCUMENT"
            putExtra("doc_id", doc.id)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val fmtLabel = DocFormat.entries.firstOrNull { it.name == doc.format }?.displayLabel ?: "PDF"
        val iconBmp = SecurityBackupEngine.createPdfShortcutBitmap(coverBitmap, fmtLabel)
        val shortcut = ShortcutInfoCompat.Builder(context, "folio_doc_${doc.id}")
            .setShortLabel(doc.title.take(18))
            .setLongLabel(doc.title.take(30))
            .setIcon(IconCompat.createWithBitmap(iconBmp))
            .setIntent(intent)
            .build()
        return ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
    }

    /**
     * Generates two crisp, real multi-page PDF documents on first launch so every reader,
     * dictionary, OCR, annotation, audiobook, AI Q&A, and toolkit flow works immediately offline.
     */
    suspend fun ensureStarterDocuments(context: Context): List<DocumentEntity> = withContext(Dispatchers.IO) {
        val dir = getLibraryDir(context)
        val guideFile = File(dir, "FolioPDF_Editorial_Guide.pdf")
        val studyFile = File(dir, "Cognitive_Reading_and_Vocabulary.pdf")

        val guidePages = listOf(
            "Chapter 1: Offline-First Reading & Privacy" to
                "Welcome to FolioPDF. Every document, highlight, bookmark, and voice comment stays private on your device with resilient local storage.\n\n" +
                "Tap any word in Text Reflow mode to open the inbuilt offline dictionary with Hindi (अच्छा) and global language translations. Save terms in one tap with automatic duplicate prevention.\n\n" +
                "Switch between Editorial Light, Midnight Dark, and Archival Sepia themes for effortless comprehension and serenity during long reading sessions.",
            "Chapter 2: AI Assistant, OCR & Audio Mode" to
                "Use Chat with PDF to ask focused questions, generate an executive summary, simplify dense passages into plain language, or translate paragraphs naturally.\n\n" +
                "Scanned documents benefit from on-device OCR, auto-crop white margins, and the contrast booster. Enable Audiobook Mode for smart text cleaning, live sentence highlighting, sleep timers, and auto-page-turn.\n\n" +
                "This lucid paradigm turns passive manuscripts into durable knowledge through active citation and vocabulary retention.",
            "Chapter 3: Full PDF Editor & Security Toolkit" to
                "Annotate with multi-color highlights, underlines, strikethroughs, sticky notes, freehand ink, shapes, Devanagari Unicode text boxes (नमस्ते), signatures, and stamps.\n\n" +
                "Protect confidential files with secure black-out redaction, permanent PDF flattening, AES-256 password encryption, and biometric fingerprint lock. Merge, split, compress, or print wirelessly anytime."
        )

        val studyPages = listOf(
            "1. Spaced Repetition & Memory Retention" to
                "Empirical studies in cognitive psychology demonstrate that active recall paired with spaced repetition dramatically accelerates long-term retention.\n\n" +
                "A perspicacious learner extracts subtle nuance from each chapter, organizes key vocabulary by topic tag, and revisits concise flashcards before forgetting occurs.\n\n" +
                "Consistency acts as a catalyst: ten minutes of focused revision daily builds an eloquent, resilient command of technical and literary vernacular.",
            "2. Structured Note Synthesis & Contracts" to
                "Whether analyzing a legal jurisdiction clause, verifying corporate compliance, or evaluating quarterly revenue and liquidity benchmarks, structured synthesis brings immediate clarity.\n\n" +
                "Always check ambiguous wording with meticulous care, record quick margin voice notes during review, and maintain uncorrupted document integrity with local ZIP archives."
        )

        val d1 = createFormattedStarterPdf(guideFile, "FolioPDF Editorial Handbook", "Guides", guidePages)
        val d2 = createFormattedStarterPdf(studyFile, "Cognitive Reading & Vocabulary", "Study", studyPages)
        listOf(d1, d2)
    }

    private fun createFormattedStarterPdf(
        outFile: File,
        title: String,
        folder: String,
        chapters: List<Pair<String, String>>
    ): DocumentEntity {
        val doc = PdfDocument()
        val pageW = 595
        val pageH = 842
        val headerBarPaint = Paint().apply { color = Color.parseColor("#1B2A4A") }
        val accentPaint = Paint().apply { color = Color.parseColor("#B84A39") }
        val bannerTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val chapterPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1B2A4A")
            textSize = 19f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#232936")
            textSize = 14f
            typeface = Typeface.SERIF
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6E7787")
            textSize = 10f
        }

        val fullText = StringBuilder()
        val tocArray = JSONArray()

        chapters.forEachIndexed { idx, (heading, body) ->
            val info = PdfDocument.PageInfo.Builder(pageW, pageH, idx + 1).create()
            val page = doc.startPage(info)
            val canvas = page.canvas
            canvas.drawColor(Color.parseColor("#FCFBF8"))
            canvas.drawRect(0f, 0f, pageW.toFloat(), 66f, headerBarPaint)
            canvas.drawRect(0f, 66f, pageW.toFloat(), 70f, accentPaint)
            canvas.drawText(title, 44f, 41f, bannerTitlePaint)

            canvas.drawText(heading, 44f, 118f, chapterPaint)

            val layout = StaticLayout.Builder.obtain(body, 0, body.length, bodyPaint, pageW - 88)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(8f, 1.15f)
                .build()
            canvas.save()
            canvas.translate(44f, 148f)
            layout.draw(canvas)
            canvas.restore()

            canvas.drawText("FolioPDF • Page ${idx + 1} of ${chapters.size}", 44f, pageH - 34f, footerPaint)
            doc.finishPage(page)

            if (fullText.isNotEmpty()) fullText.append("\n\n")
            fullText.append("--- Page ${idx + 1} ---\n$heading\n$body")
            val tocItem = org.json.JSONObject().apply {
                put("title", heading)
                put("page", idx)
            }
            tocArray.put(tocItem)
        }

        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()

        return DocumentEntity(
            title = title,
            filePath = outFile.absolutePath,
            format = DocFormat.PDF.name,
            folderName = folder,
            fileSizeBytes = outFile.length(),
            pageCount = chapters.size,
            extractedTextCache = fullText.toString(),
            tocJson = tocArray.toString()
        )
    }
}
