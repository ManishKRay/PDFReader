package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.AnnotationEntity
import com.example.data.DocFormat
import com.example.data.DocumentEntity
import com.example.data.VocabWordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.max
import kotlin.math.min

data class PageOrganizerItem(
    val originalPageIndex: Int, // -1 means insert a fresh blank page
    val rotationDegrees: Int = 0
)

data class PdfCompareSummary(
    val docATitle: String,
    val docBTitle: String,
    val addedLines: List<String>,
    val removedLines: List<String>,
    val unchangedCount: Int,
    val docAPageCount: Int,
    val docBPageCount: Int
)

object PdfConverterTools {

    suspend fun mergePdfs(
        context: Context,
        sourceDocs: List<DocumentEntity>,
        outputTitle: String
    ): DocumentEntity? = withContext(Dispatchers.IO) {
        if (sourceDocs.size < 2) return@withContext null
        val safeTitle = outputTitle.ifBlank { "Merged_Document" }
        val outFile = File(
            PdfCoreEngine.getLibraryDir(context),
            "${safeTitle.replace(Regex("[^a-zA-Z0-9._-]"), "_")}_${System.currentTimeMillis()}.pdf"
        )
        val outDoc = PdfDocument()
        var totalPages = 0
        val combinedText = StringBuilder()

        for (src in sourceDocs) {
            val file = File(src.filePath)
            val count = PdfCoreEngine.getPdfPageCount(file)
            for (i in 0 until count) {
                val bmp = PdfCoreEngine.renderPdfPage(file, i, targetWidthPx = 1100) ?: continue
                totalPages++
                val pageW = 595
                val pageH = max(400, (595f * bmp.height / max(1, bmp.width)).toInt())
                val page = outDoc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, totalPages).create())
                page.canvas.drawBitmap(bmp, null, RectF(0f, 0f, pageW.toFloat(), pageH.toFloat()), null)
                outDoc.finishPage(page)
                bmp.recycle()
            }
            if (src.extractedTextCache.isNotBlank()) {
                combinedText.append(src.extractedTextCache).append("\n\n")
            }
        }
        if (totalPages == 0) {
            outDoc.close()
            return@withContext null
        }
        FileOutputStream(outFile).use { outDoc.writeTo(it) }
        outDoc.close()

        DocumentEntity(
            title = safeTitle,
            filePath = outFile.absolutePath,
            format = DocFormat.PDF.name,
            folderName = "Merged",
            fileSizeBytes = outFile.length(),
            pageCount = totalPages,
            extractedTextCache = combinedText.toString().trim()
        )
    }

    suspend fun splitOrOrganizePdf(
        context: Context,
        sourceDoc: DocumentEntity,
        selectedItems: List<PageOrganizerItem>,
        outputTitle: String
    ): DocumentEntity? = withContext(Dispatchers.IO) {
        val srcFile = File(sourceDoc.filePath)
        if (!srcFile.exists() || selectedItems.isEmpty()) return@withContext null
        val safeTitle = outputTitle.ifBlank { "${sourceDoc.title}_organized" }
        val outFile = File(
            PdfCoreEngine.getLibraryDir(context),
            "${safeTitle.replace(Regex("[^a-zA-Z0-9._-]"), "_")}_${System.currentTimeMillis()}.pdf"
        )
        val outDoc = PdfDocument()
        var pageNum = 0

        for (item in selectedItems) {
            if (item.originalPageIndex < 0) {
                // Inserted blank page (Foxit Organize Pages)
                pageNum++
                val page = outDoc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNum).create())
                page.canvas.drawColor(Color.WHITE)
                outDoc.finishPage(page)
                continue
            }
            val rawBmp = PdfCoreEngine.renderPdfPage(srcFile, item.originalPageIndex, targetWidthPx = 1100) ?: continue
            val bmp = if (item.rotationDegrees % 360 != 0) {
                val m = Matrix().apply { postRotate(item.rotationDegrees.toFloat()) }
                val rotated = Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, m, true)
                rawBmp.recycle()
                rotated
            } else {
                rawBmp
            }
            pageNum++
            val pageW = 595
            val pageH = max(360, (595f * bmp.height / max(1, bmp.width)).toInt())
            val page = outDoc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            page.canvas.drawBitmap(bmp, null, RectF(0f, 0f, pageW.toFloat(), pageH.toFloat()), null)
            outDoc.finishPage(page)
            bmp.recycle()
        }

        if (pageNum == 0) {
            outDoc.close()
            return@withContext null
        }
        FileOutputStream(outFile).use { outDoc.writeTo(it) }
        outDoc.close()

        DocumentEntity(
            title = safeTitle,
            filePath = outFile.absolutePath,
            format = DocFormat.PDF.name,
            folderName = "Organized",
            fileSizeBytes = outFile.length(),
            pageCount = pageNum,
            extractedTextCache = sourceDoc.extractedTextCache
        )
    }

    /**
     * Foxit-style Watermark tool: stamps semi-transparent diagonal or horizontal watermark across every page.
     */
    suspend fun applyWatermarkToPdf(
        context: Context,
        sourceDoc: DocumentEntity,
        watermarkText: String,
        opacityPercent: Int = 28,
        rotationDegrees: Float = -35f,
        colorArgb: Int = Color.parseColor("#B84A39"),
        fontSizePt: Float = 54f
    ): DocumentEntity? = withContext(Dispatchers.IO) {
        val srcFile = File(sourceDoc.filePath)
        val count = PdfCoreEngine.getPdfPageCount(srcFile)
        if (count <= 0 || watermarkText.isBlank()) return@withContext null

        val outFile = File(
            PdfCoreEngine.getLibraryDir(context),
            "${sourceDoc.title.replace(Regex("[^a-zA-Z0-9._-]"), "_")}_watermarked_${System.currentTimeMillis()}.pdf"
        )
        val outDoc = PdfDocument()
        val alphaInt = ((opacityPercent.coerceIn(8, 85) / 100f) * 255).toInt()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (colorArgb and 0x00FFFFFF) or (alphaInt shl 24)
            textSize = fontSizePt.coerceIn(18f, 96f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        for (i in 0 until count) {
            val bmp = PdfCoreEngine.renderPdfPage(srcFile, i, targetWidthPx = 1100) ?: continue
            val pageW = 595
            val pageH = max(360, (595f * bmp.height / max(1, bmp.width)).toInt())
            val page = outDoc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, i + 1).create())
            val canvas = page.canvas
            canvas.drawBitmap(bmp, null, RectF(0f, 0f, pageW.toFloat(), pageH.toFloat()), null)
            canvas.save()
            canvas.rotate(rotationDegrees, pageW / 2f, pageH / 2f)
            canvas.drawText(watermarkText.trim(), pageW / 2f, pageH / 2f + paint.textSize * 0.35f, paint)
            canvas.restore()
            outDoc.finishPage(page)
            bmp.recycle()
        }

        FileOutputStream(outFile).use { outDoc.writeTo(it) }
        outDoc.close()

        DocumentEntity(
            title = "${sourceDoc.title} (Watermarked)",
            filePath = outFile.absolutePath,
            format = DocFormat.PDF.name,
            folderName = "Edited",
            fileSizeBytes = outFile.length(),
            pageCount = count,
            extractedTextCache = sourceDoc.extractedTextCache
        )
    }

    /**
     * Foxit-style Header, Footer & Dynamic Page Numbers tool.
     */
    suspend fun applyHeaderFooterToPdf(
        context: Context,
        sourceDoc: DocumentEntity,
        headerText: String,
        footerText: String,
        includePageNumbers: Boolean,
        fontSizePt: Float = 10f
    ): DocumentEntity? = withContext(Dispatchers.IO) {
        val srcFile = File(sourceDoc.filePath)
        val count = PdfCoreEngine.getPdfPageCount(srcFile)
        if (count <= 0) return@withContext null

        val outFile = File(
            PdfCoreEngine.getLibraryDir(context),
            "${sourceDoc.title.replace(Regex("[^a-zA-Z0-9._-]"), "_")}_headerfooter_${System.currentTimeMillis()}.pdf"
        )
        val outDoc = PdfDocument()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = fontSizePt.coerceIn(7f, 18f)
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val rightPaint = Paint(paint).apply { textAlign = Paint.Align.RIGHT }
        val centerPaint = Paint(paint).apply { textAlign = Paint.Align.CENTER }

        for (i in 0 until count) {
            val bmp = PdfCoreEngine.renderPdfPage(srcFile, i, targetWidthPx = 1100) ?: continue
            val pageW = 595
            val pageH = max(360, (595f * bmp.height / max(1, bmp.width)).toInt())
            val page = outDoc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, i + 1).create())
            val canvas = page.canvas
            canvas.drawBitmap(bmp, null, RectF(0f, 0f, pageW.toFloat(), pageH.toFloat()), null)

            if (headerText.isNotBlank()) {
                canvas.drawText(headerText.trim(), pageW / 2f, 24f, centerPaint)
            }
            if (footerText.isNotBlank()) {
                canvas.drawText(footerText.trim(), 28f, pageH - 16f, paint)
            }
            if (includePageNumbers) {
                canvas.drawText("Page ${i + 1} of $count", pageW - 28f, pageH - 16f, rightPaint)
            }
            outDoc.finishPage(page)
            bmp.recycle()
        }

        FileOutputStream(outFile).use { outDoc.writeTo(it) }
        outDoc.close()

        DocumentEntity(
            title = "${sourceDoc.title} (Numbered)",
            filePath = outFile.absolutePath,
            format = DocFormat.PDF.name,
            folderName = "Edited",
            fileSizeBytes = outFile.length(),
            pageCount = count,
            extractedTextCache = sourceDoc.extractedTextCache
        )
    }

    /**
     * Foxit-style Legal Bates Numbering (e.g., CASE-000001, CASE-000002...).
     */
    suspend fun applyBatesNumberingToPdf(
        context: Context,
        sourceDoc: DocumentEntity,
        prefix: String = "DOC-",
        startNumber: Int = 1,
        digits: Int = 6,
        suffix: String = "",
        position: String = "BOTTOM_RIGHT" // TOP_RIGHT | BOTTOM_RIGHT | BOTTOM_LEFT
    ): DocumentEntity? = withContext(Dispatchers.IO) {
        val srcFile = File(sourceDoc.filePath)
        val count = PdfCoreEngine.getPdfPageCount(srcFile)
        if (count <= 0) return@withContext null

        val outFile = File(
            PdfCoreEngine.getLibraryDir(context),
            "${sourceDoc.title.replace(Regex("[^a-zA-Z0-9._-]"), "_")}_bates_${System.currentTimeMillis()}.pdf"
        )
        val outDoc = PdfDocument()
        val safeDigits = digits.coerceIn(3, 10)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = if (position == "BOTTOM_LEFT") Paint.Align.LEFT else Paint.Align.RIGHT
        }

        for (i in 0 until count) {
            val bmp = PdfCoreEngine.renderPdfPage(srcFile, i, targetWidthPx = 1100) ?: continue
            val pageW = 595
            val pageH = max(360, (595f * bmp.height / max(1, bmp.width)).toInt())
            val page = outDoc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, i + 1).create())
            val canvas = page.canvas
            canvas.drawBitmap(bmp, null, RectF(0f, 0f, pageW.toFloat(), pageH.toFloat()), null)

            val numStr = (startNumber + i).toString().padStart(safeDigits, '0')
            val stamp = "${prefix.trim()}$numStr${suffix.trim()}"
            val x = if (position == "BOTTOM_LEFT") 26f else pageW - 26f
            val y = if (position == "TOP_RIGHT") 26f else pageH - 18f
            canvas.drawText(stamp, x, y, paint)

            outDoc.finishPage(page)
            bmp.recycle()
        }

        FileOutputStream(outFile).use { outDoc.writeTo(it) }
        outDoc.close()

        DocumentEntity(
            title = "${sourceDoc.title} (Bates)",
            filePath = outFile.absolutePath,
            format = DocFormat.PDF.name,
            folderName = "Legal",
            fileSizeBytes = outFile.length(),
            pageCount = count,
            extractedTextCache = sourceDoc.extractedTextCache
        )
    }

    /**
     * Foxit-style Document Compare: diffs two PDFs line-by-line and highlights insertions & deletions.
     */
    suspend fun compareTwoPdfs(
        docA: DocumentEntity,
        docB: DocumentEntity
    ): PdfCompareSummary = withContext(Dispatchers.Default) {
        val textA = docA.extractedTextCache.ifBlank {
            PdfCoreEngine.extractFullPdfTextViaOcr(File(docA.filePath), maxPages = 6)
        }
        val textB = docB.extractedTextCache.ifBlank {
            PdfCoreEngine.extractFullPdfTextViaOcr(File(docB.filePath), maxPages = 6)
        }
        val linesA = textA.lines().map { it.trim() }.filter { it.length >= 3 && !it.startsWith("--- Page ") }
        val linesB = textB.lines().map { it.trim() }.filter { it.length >= 3 && !it.startsWith("--- Page ") }
        val setA = linesA.toSet()
        val setB = linesB.toSet()

        val added = linesB.filter { it !in setA }.distinct().take(60)
        val removed = linesA.filter { it !in setB }.distinct().take(60)
        val unchanged = linesA.count { it in setB }

        PdfCompareSummary(
            docATitle = docA.title,
            docBTitle = docB.title,
            addedLines = added,
            removedLines = removed,
            unchangedCount = unchanged,
            docAPageCount = docA.pageCount,
            docBPageCount = docB.pageCount
        )
    }

    suspend fun compressPdf(
        context: Context,
        sourceDoc: DocumentEntity,
        qualityPercent: Int = 55
    ): DocumentEntity? = withContext(Dispatchers.IO) {
        val srcFile = File(sourceDoc.filePath)
        val count = PdfCoreEngine.getPdfPageCount(srcFile)
        if (count <= 0) return@withContext null

        val targetWidth = when {
            qualityPercent <= 40 -> 640
            qualityPercent <= 70 -> 820
            else -> 1020
        }
        val outFile = File(
            PdfCoreEngine.getLibraryDir(context),
            "${sourceDoc.title.replace(Regex("[^a-zA-Z0-9._-]"), "_")}_compressed_${System.currentTimeMillis()}.pdf"
        )
        val outDoc = PdfDocument()
        for (i in 0 until count) {
            val rendered = PdfCoreEngine.renderPdfPage(srcFile, i, targetWidthPx = targetWidth) ?: continue
            val jpegStream = java.io.ByteArrayOutputStream()
            rendered.compress(Bitmap.CompressFormat.JPEG, qualityPercent.coerceIn(25, 92), jpegStream)
            rendered.recycle()
            val bytes = jpegStream.toByteArray()
            val compressedBmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: continue
            val pageW = 595
            val pageH = max(360, (595f * compressedBmp.height / max(1, compressedBmp.width)).toInt())
            val page = outDoc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, i + 1).create())
            page.canvas.drawBitmap(compressedBmp, null, RectF(0f, 0f, pageW.toFloat(), pageH.toFloat()), null)
            outDoc.finishPage(page)
            compressedBmp.recycle()
        }
        FileOutputStream(outFile).use { outDoc.writeTo(it) }
        outDoc.close()

        DocumentEntity(
            title = "${sourceDoc.title} (Compressed)",
            filePath = outFile.absolutePath,
            format = DocFormat.PDF.name,
            folderName = "Compressed",
            fileSizeBytes = outFile.length(),
            pageCount = count,
            extractedTextCache = sourceDoc.extractedTextCache
        )
    }

    suspend fun imagesToPdf(
        context: Context,
        imageUris: List<Uri>,
        title: String
    ): DocumentEntity? = withContext(Dispatchers.IO) {
        if (imageUris.isEmpty()) return@withContext null
        val safeTitle = title.ifBlank { "Image_Collection" }
        val outFile = File(
            PdfCoreEngine.getLibraryDir(context),
            "${safeTitle.replace(Regex("[^a-zA-Z0-9._-]"), "_")}_${System.currentTimeMillis()}.pdf"
        )
        val outDoc = PdfDocument()
        var pageNum = 0
        for (uri in imageUris) {
            val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: continue
            pageNum++
            val pageW = 595
            val pageH = max(360, (595f * bmp.height / max(1, bmp.width)).toInt())
            val page = outDoc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            page.canvas.drawBitmap(bmp, null, RectF(0f, 0f, pageW.toFloat(), pageH.toFloat()), null)
            outDoc.finishPage(page)
            bmp.recycle()
        }
        if (pageNum == 0) {
            outDoc.close()
            return@withContext null
        }
        FileOutputStream(outFile).use { outDoc.writeTo(it) }
        outDoc.close()

        DocumentEntity(
            title = safeTitle,
            filePath = outFile.absolutePath,
            format = DocFormat.PDF.name,
            folderName = "Scanned",
            fileSizeBytes = outFile.length(),
            pageCount = pageNum
        )
    }

    /**
     * Applies 4-corner perspective correction (Matrix.setPolyToPoly) + optional contrast enhancement
     * for the Camera Document Scanner, and saves the straightened document as a PDF with OCR text.
     */
    suspend fun warpPerspectiveAndSavePdf(
        context: Context,
        sourceBitmap: Bitmap,
        cornersNorm: List<Pair<Float, Float>>,
        enhanceContrast: Boolean,
        title: String
    ): DocumentEntity = withContext(Dispatchers.IO) {
        val w = sourceBitmap.width.toFloat()
        val h = sourceBitmap.height.toFloat()
        val dstW = 1080
        val dstH = 1528
        val warped = Bitmap.createBitmap(dstW, dstH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(warped)
        canvas.drawColor(Color.WHITE)

        if (cornersNorm.size == 4) {
            val srcPts = floatArrayOf(
                cornersNorm[0].first * w, cornersNorm[0].second * h,
                cornersNorm[1].first * w, cornersNorm[1].second * h,
                cornersNorm[2].first * w, cornersNorm[2].second * h,
                cornersNorm[3].first * w, cornersNorm[3].second * h
            )
            val dstPts = floatArrayOf(
                0f, 0f,
                dstW.toFloat(), 0f,
                dstW.toFloat(), dstH.toFloat(),
                0f, dstH.toFloat()
            )
            val matrix = Matrix()
            matrix.setPolyToPoly(srcPts, 0, dstPts, 0, 4)
            canvas.drawBitmap(sourceBitmap, matrix, Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            canvas.drawBitmap(sourceBitmap, null, RectF(0f, 0f, dstW.toFloat(), dstH.toFloat()), null)
        }

        val finalBmp = if (enhanceContrast) PdfCoreEngine.boostScanContrast(warped) else warped
        val ocrText = PdfCoreEngine.runOnDeviceOcr(finalBmp)

        val safeTitle = title.ifBlank { "Scanned_Document" }
        val outFile = File(
            PdfCoreEngine.getLibraryDir(context),
            "${safeTitle.replace(Regex("[^a-zA-Z0-9._-]"), "_")}_${System.currentTimeMillis()}.pdf"
        )
        val outDoc = PdfDocument()
        val page = outDoc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        page.canvas.drawBitmap(finalBmp, null, RectF(0f, 0f, 595f, 842f), null)
        outDoc.finishPage(page)
        FileOutputStream(outFile).use { outDoc.writeTo(it) }
        outDoc.close()

        if (finalBmp !== warped) warped.recycle()
        finalBmp.recycle()

        DocumentEntity(
            title = safeTitle,
            filePath = outFile.absolutePath,
            format = DocFormat.PDF.name,
            folderName = "Scanned",
            fileSizeBytes = outFile.length(),
            pageCount = 1,
            extractedTextCache = ocrText
        )
    }

    suspend fun exportPdfToJpg(context: Context, doc: DocumentEntity): List<File> = withContext(Dispatchers.IO) {
        val src = File(doc.filePath)
        val count = min(PdfCoreEngine.getPdfPageCount(src), 20)
        val outFiles = mutableListOf<File>()
        val base = doc.title.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        for (i in 0 until count) {
            val bmp = PdfCoreEngine.renderPdfPage(src, i, targetWidthPx = 1200) ?: continue
            val jpg = File(PdfCoreEngine.getExportsDir(context), "${base}_p${i + 1}.jpg")
            FileOutputStream(jpg).use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            bmp.recycle()
            outFiles.add(jpg)
        }
        outFiles
    }

    suspend fun convertPdfToDocx(context: Context, doc: DocumentEntity): File = withContext(Dispatchers.IO) {
        val text = doc.extractedTextCache.ifBlank { PdfCoreEngine.extractFullPdfTextViaOcr(File(doc.filePath)) }
        val outFile = File(PdfCoreEngine.getExportsDir(context), "${doc.title.replace(Regex("[^a-zA-Z0-9._-]"), "_")}.docx")
        val paragraphs = text.split("\n").filter { it.isNotBlank() }.ifEmpty { listOf(doc.title) }
        val bodyXml = buildString {
            paragraphs.forEach { line ->
                append("<w:p><w:r><w:t xml:space=\"preserve\">${escapeXml(line)}</w:t></w:r></w:p>")
            }
        }
        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            putZipText(zos, "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>""")
            putZipText(zos, "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>""")
            putZipText(zos, "word/document.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>$bodyXml</w:body></w:document>""")
        }
        outFile
    }

    suspend fun convertPdfToXlsx(context: Context, doc: DocumentEntity): File = withContext(Dispatchers.IO) {
        val text = doc.extractedTextCache.ifBlank { PdfCoreEngine.extractFullPdfTextViaOcr(File(doc.filePath)) }
        val outFile = File(PdfCoreEngine.getExportsDir(context), "${doc.title.replace(Regex("[^a-zA-Z0-9._-]"), "_")}.xlsx")
        val lines = text.split("\n").filter { it.isNotBlank() }.ifEmpty { listOf(doc.title) }
        val rowsXml = buildString {
            lines.forEachIndexed { idx, line ->
                val rowNum = idx + 1
                append("<row r=\"$rowNum\"><c r=\"A$rowNum\" t=\"inlineStr\"><is><t>${escapeXml(line)}</t></is></c></row>")
            }
        }
        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            putZipText(zos, "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/></Types>""")
            putZipText(zos, "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""")
            putZipText(zos, "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8"?><workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Extracted" sheetId="1" r:id="rId1"/></sheets></workbook>""")
            putZipText(zos, "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>""")
            putZipText(zos, "xl/worksheets/sheet1.xml",
                """<?xml version="1.0" encoding="UTF-8"?><worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>$rowsXml</sheetData></worksheet>""")
        }
        outFile
    }

    suspend fun convertPdfToPptx(context: Context, doc: DocumentEntity): File = withContext(Dispatchers.IO) {
        val text = doc.extractedTextCache.ifBlank { PdfCoreEngine.extractFullPdfTextViaOcr(File(doc.filePath)) }
        val outFile = File(PdfCoreEngine.getExportsDir(context), "${doc.title.replace(Regex("[^a-zA-Z0-9._-]"), "_")}.pptx")
        val chunks = text.split(Regex("--- Page \\d+ ---")).map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { listOf(doc.title) }
        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            val slideOverrides = buildString {
                chunks.indices.forEach { i ->
                    append("""<Override PartName="/ppt/slides/slide${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slide+xml"/>""")
                }
            }
            putZipText(zos, "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/ppt/presentation.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml"/>$slideOverrides</Types>""")
            putZipText(zos, "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="ppt/presentation.xml"/></Relationships>""")
            val sldIdLst = buildString {
                chunks.indices.forEach { i ->
                    append("""<p:sldId id="${256 + i}" r:id="rId${i + 1}"/>""")
                }
            }
            val presRels = buildString {
                chunks.indices.forEach { i ->
                    append("""<Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide" Target="slides/slide${i + 1}.xml"/>""")
                }
            }
            putZipText(zos, "ppt/presentation.xml",
                """<?xml version="1.0" encoding="UTF-8"?><p:presentation xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><p:sldIdLst>$sldIdLst</p:sldIdLst></p:presentation>""")
            putZipText(zos, "ppt/_rels/presentation.xml.rels",
                """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">$presRels</Relationships>""")
            chunks.forEachIndexed { idx, chunk ->
                val slideXml = """<?xml version="1.0" encoding="UTF-8"?><p:sld xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main"><p:cSld><p:spTree><p:sp><p:txBody><a:bodyPr/><a:p><a:r><a:t>${escapeXml(chunk.take(1200))}</a:t></a:r></a:p></p:txBody></p:sp></p:spTree></p:cSld></p:sld>"""
                putZipText(zos, "ppt/slides/slide${idx + 1}.xml", slideXml)
            }
        }
        outFile
    }

    suspend fun exportVocabSerialPdf(
        context: Context,
        words: List<VocabWordEntity>
    ): File = withContext(Dispatchers.IO) {
        val outFile = File(PdfCoreEngine.getExportsDir(context), "Vocabulary_${System.currentTimeMillis()}.pdf")
        val doc = PdfDocument()
        val pageW = 595
        val pageH = 842
        val marginX = 16f
        val tableW = pageW - marginX * 2f // 563 pt
        val colNoW = 24f
        val colWordW = 122f
        val colEngW = 212f
        val colHindiW = tableW - colNoW - colWordW - colEngW // 205 pt

        val wordsPerPage = 40
        val headerH = 34f
        val colHeaderH = 18f
        val topY = headerH + colHeaderH + 4f // 56f
        val bottomMargin = 14f
        val rowH = (pageH - topY - bottomMargin) / wordsPerPage.toFloat() // ~19.3 pt per row

        val headerBgPaint = Paint().apply { color = Color.parseColor("#1B2A4A") }
        val colHeaderBgPaint = Paint().apply { color = Color.parseColor("#E9E2D5") }
        val zebraPaint = Paint().apply { color = Color.parseColor("#F7F4EE") }
        val whitePaint = Paint().apply { color = Color.WHITE }
        val gridPaint = Paint().apply { color = Color.parseColor("#DDD6C8"); strokeWidth = 0.6f }

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 16f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val pageTagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 9.5f
            textAlign = Paint.Align.RIGHT
        }
        val colHeaderTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1B2A4A")
            textSize = 8.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val numPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 7.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val wordPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 8.0f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val typePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B7280")
            textSize = 6.6f
        }
        val engPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2937")
            textSize = 7.4f
        }
        val hindiPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 7.6f
        }

        val chunks = words.chunked(wordsPerPage).ifEmpty { listOf(emptyList()) }
        val totalPages = chunks.size

        chunks.forEachIndexed { chunkIdx, pageWords ->
            val pageNum = chunkIdx + 1
            val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            val canvas = page.canvas

            // Page background & clean "Vocabulary" header
            canvas.drawColor(Color.WHITE)
            canvas.drawRect(0f, 0f, pageW.toFloat(), headerH, headerBgPaint)
            canvas.drawText("Vocabulary", marginX, 23f, titlePaint)
            if (totalPages > 1) {
                canvas.drawText("Page $pageNum / $totalPages", pageW - marginX, 22f, pageTagPaint)
            }

            // Column Header Bar
            val colY = headerH + 2f
            canvas.drawRect(marginX, colY, pageW - marginX, colY + colHeaderH, colHeaderBgPaint)
            val xNo = marginX + 3f
            val xWord = marginX + colNoW + 3f
            val xEng = marginX + colNoW + colWordW + 4f
            val xHindi = marginX + colNoW + colWordW + colEngW + 4f
            val colBaseY = colY + 12.5f
            canvas.drawText("#", xNo, colBaseY, colHeaderTextPaint)
            canvas.drawText("Word (Type)", xWord, colBaseY, colHeaderTextPaint)
            canvas.drawText("English Meanings", xEng, colBaseY, colHeaderTextPaint)
            canvas.drawText("Hindi Meanings", xHindi, colBaseY, colHeaderTextPaint)

            // Draw up to 40 words cleanly on this single page
            pageWords.forEachIndexed { rowIdx, item ->
                val globalIndex = chunkIdx * wordsPerPage + rowIdx + 1
                val rowTop = topY + rowIdx * rowH
                val rowBottom = rowTop + rowH

                canvas.drawRect(
                    marginX,
                    rowTop,
                    pageW - marginX,
                    rowBottom,
                    if (rowIdx % 2 == 1) zebraPaint else whitePaint
                )

                // # Column
                canvas.drawText("$globalIndex.", xNo, rowTop + 12f, numPaint)

                // Word + short part of speech
                val posShort = item.partOfSpeech.trim().takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
                val wordLayout = StaticLayout.Builder.obtain(
                    item.word, 0, item.word.length, wordPaint, (colWordW - 6f).toInt().coerceAtLeast(20)
                ).setMaxLines(1).setEllipsize(android.text.TextUtils.TruncateAt.END).build()
                canvas.save()
                canvas.translate(xWord, rowTop + 2f)
                wordLayout.draw(canvas)
                canvas.restore()
                if (posShort.isNotEmpty()) {
                    canvas.drawText(posShort.trim(), xWord, rowTop + 17f, typePaint)
                }

                // Multiple English Meanings (up to 2 crisp wrapped lines)
                val engText = item.englishMeaning.trim()
                val engLayout = StaticLayout.Builder.obtain(
                    engText, 0, engText.length, engPaint, (colEngW - 8f).toInt().coerceAtLeast(40)
                )
                    .setMaxLines(2)
                    .setLineSpacing(0f, 0.95f)
                    .setEllipsize(android.text.TextUtils.TruncateAt.END)
                    .build()
                val engOffsetY = ((rowH - engLayout.height) / 2f).coerceAtLeast(1.5f)
                canvas.save()
                canvas.translate(xEng, rowTop + engOffsetY)
                engLayout.draw(canvas)
                canvas.restore()

                // Multiple Hindi / Selected-Language Meanings (up to 2 crisp wrapped lines)
                val hindiText = item.translatedMeaning.trim()
                val hindiLayout = StaticLayout.Builder.obtain(
                    hindiText, 0, hindiText.length, hindiPaint, (colHindiW - 8f).toInt().coerceAtLeast(40)
                )
                    .setMaxLines(2)
                    .setLineSpacing(0f, 0.95f)
                    .setEllipsize(android.text.TextUtils.TruncateAt.END)
                    .build()
                val hindiOffsetY = ((rowH - hindiLayout.height) / 2f).coerceAtLeast(1.5f)
                canvas.save()
                canvas.translate(xHindi, rowTop + hindiOffsetY)
                hindiLayout.draw(canvas)
                canvas.restore()

                // Bottom row rule
                canvas.drawLine(marginX, rowBottom, pageW - marginX, rowBottom, gridPaint)
            }

            // Crisp vertical column separators & outer border
            val tableBottom = topY + pageWords.size * rowH
            val vx1 = marginX + colNoW
            val vx2 = marginX + colNoW + colWordW
            val vx3 = marginX + colNoW + colWordW + colEngW
            canvas.drawLine(vx1, colY, vx1, tableBottom, gridPaint)
            canvas.drawLine(vx2, colY, vx2, tableBottom, gridPaint)
            canvas.drawLine(vx3, colY, vx3, tableBottom, gridPaint)
            canvas.drawLine(marginX, colY, marginX, tableBottom, gridPaint)
            canvas.drawLine(pageW - marginX, colY, pageW - marginX, tableBottom, gridPaint)

            doc.finishPage(page)
        }

        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        outFile
    }

    suspend fun exportVocabCsv(context: Context, words: List<VocabWordEntity>): File = withContext(Dispatchers.IO) {
        val file = File(PdfCoreEngine.getExportsDir(context), "FolioPDF_Vocabulary_${System.currentTimeMillis()}.csv")
        val content = buildString {
            appendLine("No,Word,Type,Translation,EnglishMeaning")
            words.forEachIndexed { idx, w ->
                appendLine(
                    "${idx + 1},\"${csvEsc(w.word)}\",\"${csvEsc(w.partOfSpeech)}\"," +
                        "\"${csvEsc(w.translatedMeaning)}\",\"${csvEsc(w.englishMeaning)}\""
                )
            }
        }
        file.writeText(content)
        file
    }

    suspend fun exportVocabTxt(context: Context, words: List<VocabWordEntity>): File = withContext(Dispatchers.IO) {
        val file = File(PdfCoreEngine.getExportsDir(context), "FolioPDF_Vocabulary_${System.currentTimeMillis()}.txt")
        val content = buildString {
            appendLine("FolioPDF — Vocabulary")
            appendLine("=====================")
            words.forEachIndexed { idx, w ->
                appendLine("${idx + 1}. ${w.word} (${w.partOfSpeech}) - ${w.translatedMeaning}")
                appendLine("   English: ${w.englishMeaning}")
                appendLine()
            }
        }
        file.writeText(content)
        file
    }

    suspend fun exportHighlightsSummary(
        context: Context,
        doc: DocumentEntity,
        annotations: List<AnnotationEntity>
    ): File = withContext(Dispatchers.IO) {
        val file = File(
            PdfCoreEngine.getExportsDir(context),
            "${doc.title.replace(Regex("[^a-zA-Z0-9._-]"), "_")}_Annotations.txt"
        )
        val content = buildString {
            appendLine("FolioPDF Highlights & Annotations Export")
            appendLine("Document: ${doc.title}")
            appendLine("Total Items: ${annotations.size}")
            appendLine("----------------------------------------")
            annotations.forEachIndexed { idx, ann ->
                val note = ann.textContent.ifBlank { ann.extraPathOrLabel }.ifBlank { ann.type }
                appendLine("${idx + 1}. [Page ${ann.pageIndex + 1} • ${ann.type}] $note")
            }
        }
        file.writeText(content)
        file
    }

    private fun putZipText(zos: ZipOutputStream, entryName: String, content: String) {
        zos.putNextEntry(ZipEntry(entryName))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun escapeXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    private fun csvEsc(s: String): String = s.replace("\"", "\"\"")
}
