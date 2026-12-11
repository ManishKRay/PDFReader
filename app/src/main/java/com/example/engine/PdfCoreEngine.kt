package com.example.engine

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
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

object PdfCoreEngine {

    suspend fun detectWordBoundingBoxes(
        bitmap: Bitmap,
        includeAllTokens: Boolean = false
    ): List<WordBoundingBox> = withContext(Dispatchers.Default) {
        val primary = runWordBoxOcrPass(bitmap, includeAllTokens)
        if (primary.isNotEmpty() || !includeAllTokens) {
            return@withContext primary
        }
        // Non-OCR / low-contrast scanned PDFs: boost contrast and retry OCR automatically!
        val boosted = try {
            boostScanContrast(bitmap)
        } catch (_: Exception) {
            null
        } ?: return@withContext emptyList()
        try {
            runWordBoxOcrPass(boosted, includeAllTokens = true)
        } finally {
            boosted.recycle()
        }
    }

    private suspend fun runWordBoxOcrPass(
        bitmap: Bitmap,
        includeAllTokens: Boolean
    ): List<WordBoundingBox> {
        val w = bitmap.width.toFloat().coerceAtLeast(1f)
        val h = bitmap.height.toFloat().coerceAtLeast(1f)
        return suspendCancellableCoroutine { cont ->
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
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
                    recognizer.close()
                    if (cont.isActive) cont.resume(boxes)
                }
                .addOnFailureListener {
                    recognizer.close()
                    if (cont.isActive) cont.resume(emptyList())
                }
        }
    }

    /**
     * Snaps a user's tap or drag gesture to exact OCR word & multi-line text runs
     * so Highlight, Underline, and Strikethrough hug text cleanly on BOTH digital and non-OCR scanned PDFs.
     */
    fun resolveTextMarkupLineRects(
        words: List<WordBoundingBox>,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        isSingleTap: Boolean
    ): List<WordBoundingBox> {
        if (words.isEmpty()) {
            return listOf(fallbackSingleLineRect(startX, startY, endX, endY, isSingleTap))
        }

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
                kotlin.math.abs(cy - refCy) <= max(h, refH) * 0.65f
            }
            if (matchingLine != null) {
                matchingLine.add(wb)
            } else {
                lines.add(mutableListOf(wb))
            }
        }
        lines.forEach { it.sortBy { w -> w.leftNorm } }
        lines.sortBy { line -> line.minOf { it.topNorm } }

        // Flatten in reading order while keeping line index
        val ordered = mutableListOf<Pair<Int, WordBoundingBox>>()
        lines.forEachIndexed { lineIdx, lineWords ->
            lineWords.forEach { ordered.add(lineIdx to it) }
        }

        // Helper: find closest word index to a normalized point
        fun findNearestWord(px: Float, py: Float): Pair<Int, Float>? {
            var bestIdx = -1
            var bestScore = Float.MAX_VALUE
            ordered.forEachIndexed { idx, (_, wb) ->
                val dx = when {
                    px < wb.leftNorm -> wb.leftNorm - px
                    px > wb.rightNorm -> px - wb.rightNorm
                    else -> 0f
                }
                val dy = when {
                    py < wb.topNorm -> wb.topNorm - py
                    py > wb.bottomNorm -> py - wb.bottomNorm
                    else -> 0f
                }
                // Weight vertical distance higher so we stay on the exact line the user touched
                val score = kotlin.math.hypot(dx.toDouble(), (dy * 2.4f).toDouble()).toFloat()
                if (score < bestScore) {
                    bestScore = score
                    bestIdx = idx
                }
            }
            return if (bestIdx >= 0) bestIdx to bestScore else null
        }

        if (isSingleTap) {
            val nearest = findNearestWord(startX, startY)
            if (nearest != null && nearest.second <= 0.055f) {
                val wb = ordered[nearest.first].second
                return listOf(padMarkupBox(wb))
            }
            return listOf(fallbackSingleLineRect(startX, startY, endX, endY, isSingleTap = true))
        }

        val minX = min(startX, endX)
        val maxX = max(startX, endX)
        val minY = min(startY, endY)
        val maxY = max(startY, endY)
        val isHorizontalSingleLineDrag = kotlin.math.abs(endY - startY) < 0.024f

        val selectedByLine = LinkedHashMap<Int, MutableList<WordBoundingBox>>()

        if (isHorizontalSingleLineDrag) {
            // Pick the single line closest vertically to the drag midline and select every word intersecting [minX..maxX]
            val midY = (startY + endY) * 0.5f
            val bestLineIdx = lines.indices.minByOrNull { idx ->
                val line = lines[idx]
                val lineCy = line.map { (it.topNorm + it.bottomNorm) * 0.5f }.average().toFloat()
                kotlin.math.abs(lineCy - midY)
            }
            if (bestLineIdx != null) {
                val line = lines[bestLineIdx]
                val lineTop = line.minOf { it.topNorm }
                val lineBottom = line.maxOf { it.bottomNorm }
                val lineDistY = when {
                    midY < lineTop -> lineTop - midY
                    midY > lineBottom -> midY - lineBottom
                    else -> 0f
                }
                if (lineDistY <= 0.045f) {
                    val hits = line.filter { wb ->
                        wb.rightNorm >= minX - 0.008f && wb.leftNorm <= maxX + 0.008f
                    }
                    if (hits.isNotEmpty()) {
                        selectedByLine[bestLineIdx] = hits.toMutableList()
                    }
                }
            }
        } else {
            // Multi-line reading-order selection from start word to end word
            val startHit = findNearestWord(startX, startY)
            val endHit = findNearestWord(endX, endY)
            if (startHit != null && endHit != null && min(startHit.second, endHit.second) <= 0.085f) {
                val a = min(startHit.first, endHit.first)
                val b = max(startHit.first, endHit.first)
                for (i in a..b) {
                    val (lineIdx, wb) = ordered[i]
                    selectedByLine.getOrPut(lineIdx) { mutableListOf() }.add(wb)
                }
            }
        }

        // Secondary overlap check if reading-order anchors missed
        if (selectedByLine.isEmpty()) {
            ordered.forEach { (lineIdx, wb) ->
                val overlapsX = wb.rightNorm >= minX && wb.leftNorm <= maxX
                val overlapsY = wb.bottomNorm >= minY && wb.topNorm <= maxY
                if (overlapsX && overlapsY) {
                    selectedByLine.getOrPut(lineIdx) { mutableListOf() }.add(wb)
                }
            }
        }

        if (selectedByLine.isEmpty()) {
            return listOf(fallbackSingleLineRect(startX, startY, endX, endY, isSingleTap = false))
        }

        return selectedByLine.entries.sortedBy { it.key }.map { (_, lineWords) ->
            val merged = WordBoundingBox(
                word = lineWords.joinToString(" ") { it.word },
                leftNorm = lineWords.minOf { it.leftNorm },
                topNorm = lineWords.minOf { it.topNorm },
                rightNorm = lineWords.maxOf { it.rightNorm },
                bottomNorm = lineWords.maxOf { it.bottomNorm }
            )
            padMarkupBox(merged)
        }
    }

    private fun padMarkupBox(wb: WordBoundingBox): WordBoundingBox = WordBoundingBox(
        word = wb.word,
        leftNorm = (wb.leftNorm - 0.003f).coerceIn(0f, 0.99f),
        topNorm = (wb.topNorm - 0.0015f).coerceIn(0f, 0.99f),
        rightNorm = (wb.rightNorm + 0.003f).coerceIn(0.01f, 1f),
        bottomNorm = (wb.bottomNorm + 0.0015f).coerceIn(0.01f, 1f)
    )

    private fun fallbackSingleLineRect(
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        isSingleTap: Boolean
    ): WordBoundingBox {
        val lineH = 0.020f
        if (isSingleTap) {
            val w = 0.20f
            val l = (startX - w / 2f).coerceIn(0.02f, 1f - w)
            val t = (startY - lineH / 2f).coerceIn(0.01f, 1f - lineH)
            return WordBoundingBox("", l, t, l + w, t + lineH)
        }
        val l = min(startX, endX).coerceIn(0.01f, 0.94f)
        val r = max(startX, endX).coerceIn(l + 0.04f, 0.99f)
        val cy = (startY + endY) * 0.5f
        val t = (cy - lineH / 2f).coerceIn(0.01f, 1f - lineH)
        return WordBoundingBox("", l, t, r, t + lineH)
    }

    fun getLibraryDir(context: Context): File =
        File(context.filesDir, "library").apply { mkdirs() }

    fun getExportsDir(context: Context): File =
        File(context.filesDir, "exports").apply { mkdirs() }

    fun getVoiceNotesDir(context: Context): File =
        File(context.filesDir, "voice_notes").apply { mkdirs() }

    suspend fun getPdfPageCount(file: File): Int = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext 0
        try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer -> renderer.pageCount }
            }
        } catch (_: Exception) {
            0
        }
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
        try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withContext null
                    renderer.openPage(pageIndex).use { page ->
                        val scale = targetWidthPx.toFloat() / max(1, page.width)
                        val w = max(1, (page.width * scale).toInt())
                        val h = max(1, (page.height * scale).toInt())
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        val bg = if (sepiaTint) Color.parseColor("#F5EDD9") else Color.WHITE
                        bmp.eraseColor(bg)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                        var processed = bmp
                        if (autoCropMargins) {
                            processed = cropWhiteMargins(processed)
                        }
                        if (contrastBooster) {
                            processed = boostScanContrast(processed)
                        }
                        processed
                    }
                }
            }
        } catch (_: Exception) {
            null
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

    /**
     * Permanently burns all annotations (highlights, ink, shapes, Devanagari text boxes,
     * signatures, stamps, images, redaction blackouts, and form values) into a flattened PDF.
     */
    suspend fun flattenPdfWithAnnotations(
        context: Context,
        sourceDoc: DocumentEntity,
        annotations: List<AnnotationEntity>
    ): DocumentEntity? = withContext(Dispatchers.IO) {
        val srcFile = File(sourceDoc.filePath)
        if (!srcFile.exists()) return@withContext null
        val pageCount = getPdfPageCount(srcFile)
        if (pageCount <= 0) return@withContext null

        val outFile = File(
            getExportsDir(context),
            "${sourceDoc.title.replace(Regex("[^a-zA-Z0-9._-]"), "_")}_flattened_${System.currentTimeMillis()}.pdf"
        )
        val outDoc = PdfDocument()
        val byPage = annotations.groupBy { it.pageIndex }

        for (i in 0 until pageCount) {
            val bmp = renderPdfPage(srcFile, i, targetWidthPx = 1190) ?: continue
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

        FileOutputStream(outFile).use { outDoc.writeTo(it) }
        outDoc.close()

        DocumentEntity(
            title = "${sourceDoc.title} (Flattened)",
            filePath = outFile.absolutePath,
            format = DocFormat.PDF.name,
            folderName = "Flattened",
            fileSizeBytes = outFile.length(),
            pageCount = pageCount,
            extractedTextCache = sourceDoc.extractedTextCache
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
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colorInt
                    style = Paint.Style.FILL
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
                }
                canvas.drawRoundRect(rect, 2f, 2f, p)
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
            AnnotationType.SHAPE_CALLOUT, AnnotationType.STICKY_NOTE, AnnotationType.TEXT_BOX, AnnotationType.FORM_FIELD, AnnotationType.EDIT_TEXT -> {
                val meta = PdfTextStyleMeta.fromJson(ann.extraPathOrLabel)
                when {
                    type == AnnotationType.STICKY_NOTE || type == AnnotationType.SHAPE_CALLOUT -> {
                        val fill = Paint().apply {
                            color = if (type == AnnotationType.STICKY_NOTE) Color.parseColor("#FEF3C7") else Color.parseColor("#E0ECFF")
                            style = Paint.Style.FILL
                        }
                        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.parseColor("#1B2A4A")
                            style = Paint.Style.STROKE
                            strokeWidth = 1.5f
                        }
                        canvas.drawRoundRect(rect, 8f, 8f, fill)
                        canvas.drawRoundRect(rect, 8f, 8f, border)
                    }
                    type == AnnotationType.EDIT_TEXT || meta.coverBackground -> {
                        val bgPaint = Paint().apply {
                            color = meta.bgColorArgb or 0xFF000000.toInt()
                            style = Paint.Style.FILL
                        }
                        canvas.drawRect(rect, bgPaint)
                    }
                    // FORM_FIELD and TEXT_BOX with coverBackground=false stay cleanly transparent on PDF paper!
                }

                val inkColor = if (type == AnnotationType.STICKY_NOTE || type == AnnotationType.SHAPE_CALLOUT) {
                    Color.parseColor("#181C24")
                } else {
                    colorInt or 0xFF000000.toInt()
                }
                val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = inkColor
                    textSize = meta.fontSizeSp.coerceIn(7f, 38f)
                    typeface = PdfFontManager.resolveAndroidTypeface(context, meta.fontFamily, meta.isBold, meta.isItalic)
                    isUnderlineText = meta.isUnderlined
                }
                val txt = ann.textContent.ifBlank { meta.label }
                if (txt.isNotBlank()) {
                    val padX = if (type == AnnotationType.STICKY_NOTE || type == AnnotationType.SHAPE_CALLOUT) 6f else 2f
                    val padY = if (type == AnnotationType.STICKY_NOTE || type == AnnotationType.SHAPE_CALLOUT) 5f else 1f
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
                // Support transparent image signatures stored in extraPathOrLabel
                if (type == AnnotationType.SIGNATURE && ann.extraPathOrLabel.isNotBlank()) {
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
                val pts = parseNormalizedPoints(ann.strokePointsJson)
                if (pts.size >= 2) {
                    val path = Path()
                    path.moveTo(pts[0].first * w, pts[0].second * h)
                    for (idx in 1 until pts.size) {
                        path.lineTo(pts[idx].first * w, pts[idx].second * h)
                    }
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = colorInt or 0xFF000000.toInt()
                        style = Paint.Style.STROKE
                        strokeWidth = if (type == AnnotationType.SIGNATURE) 2.5f else 3.2f
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                    }
                    canvas.drawPath(path, p)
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

    fun pinDocumentToHomeScreen(context: Context, doc: DocumentEntity): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
        val intent = Intent(context, MainActivity::class.java).apply {
            action = "com.example.ACTION_OPEN_DOCUMENT"
            putExtra("doc_id", doc.id)
        }
        val shortcut = ShortcutInfoCompat.Builder(context, "folio_doc_${doc.id}")
            .setShortLabel(doc.title.take(18))
            .setLongLabel(doc.title.take(30))
            .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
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
