package com.example.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.DocFormat
import com.example.data.DocumentEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipInputStream
import kotlin.math.max

data class ParsedDocResult(
    val pages: List<String>,
    val tocEntries: List<Pair<String, Int>>
)

object AllDocumentParser {

    suspend fun importDocumentFromUri(
        context: Context,
        uri: Uri,
        folderName: String = "Imported"
    ): DocumentEntity? = withContext(Dispatchers.IO) {
        val displayName = resolveDisplayName(context, uri)
        val ext = displayName.substringAfterLast('.', "pdf").lowercase()
        val format = when (ext) {
            "pdf" -> DocFormat.PDF
            "docx" -> DocFormat.DOCX
            "xlsx" -> DocFormat.XLSX
            "pptx" -> DocFormat.PPTX
            "epub" -> DocFormat.EPUB
            "txt", "md", "csv" -> DocFormat.TXT
            else -> DocFormat.PDF
        }
        val cleanTitle = displayName.substringBeforeLast('.').ifBlank { "Document_${System.currentTimeMillis()}" }
        val targetFile = File(
            PdfCoreEngine.getLibraryDir(context),
            "${cleanTitle.replace(Regex("[^a-zA-Z0-9._-]"), "_")}_${System.currentTimeMillis()}.${format.extension}"
        )

        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(targetFile).use { output -> input.copyTo(output) }
        } ?: return@withContext null

        when (format) {
            DocFormat.PDF -> {
                val pages = max(1, PdfCoreEngine.getPdfPageCount(targetFile))
                val initialOcr = PdfCoreEngine.extractFullPdfTextViaOcr(targetFile, maxPages = 3)
                DocumentEntity(
                    title = cleanTitle,
                    filePath = targetFile.absolutePath,
                    format = format.name,
                    folderName = folderName,
                    fileSizeBytes = targetFile.length(),
                    pageCount = pages,
                    extractedTextCache = initialOcr
                )
            }
            else -> {
                val parsed = parseNonPdfDocument(targetFile, format)
                val tocArr = JSONArray().apply {
                    parsed.tocEntries.forEach { (t, p) ->
                        put(JSONObject().apply { put("title", t); put("page", p) })
                    }
                }
                val combined = parsed.pages.mapIndexed { idx, txt ->
                    "--- Page ${idx + 1} ---\n$txt"
                }.joinToString("\n\n")
                DocumentEntity(
                    title = cleanTitle,
                    filePath = targetFile.absolutePath,
                    format = format.name,
                    folderName = folderName,
                    fileSizeBytes = targetFile.length(),
                    pageCount = max(1, parsed.pages.size),
                    extractedTextCache = combined,
                    tocJson = tocArr.toString()
                )
            }
        }
    }

    suspend fun parseNonPdfDocument(file: File, format: DocFormat): ParsedDocResult = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext ParsedDocResult(listOf("File not found."), emptyList())
        return@withContext when (format) {
            DocFormat.TXT -> parseTxt(file)
            DocFormat.DOCX -> parseDocx(file)
            DocFormat.XLSX -> parseXlsx(file)
            DocFormat.PPTX -> parsePptx(file)
            DocFormat.EPUB -> parseEpub(file)
            DocFormat.PDF -> ParsedDocResult(emptyList(), emptyList())
        }
    }

    private fun parseTxt(file: File): ParsedDocResult {
        val raw = file.readText()
        val pages = raw.chunked(1800).ifEmpty { listOf("") }
        return ParsedDocResult(pages, pages.indices.map { "Section ${it + 1}" to it })
    }

    private fun parseDocx(file: File): ParsedDocResult {
        val xml = readZipEntry(file, "word/document.xml") ?: return ParsedDocResult(listOf("Unable to read DOCX."), emptyList())
        val paragraphs = Regex("<w:p[\\s>].*?</w:p>", RegexOption.DOT_MATCHES_ALL)
            .findAll(xml)
            .map { m ->
                Regex("<w:t[^>]*>(.*?)</w:t>", RegexOption.DOT_MATCHES_ALL)
                    .findAll(m.value)
                    .joinToString("") { unescapeXml(it.groupValues[1]) }
                    .trim()
            }
            .filter { it.isNotEmpty() }
            .toList()
        val combined = paragraphs.joinToString("\n\n")
        val pages = combined.chunked(1800).ifEmpty { listOf("Empty Word document.") }
        val toc = pages.indices.map { idx ->
            val firstLine = pages[idx].lineSequence().firstOrNull { it.isNotBlank() }?.take(36) ?: "Page ${idx + 1}"
            firstLine to idx
        }
        return ParsedDocResult(pages, toc)
    }

    private fun parseXlsx(file: File): ParsedDocResult {
        val sharedXml = readZipEntry(file, "xl/sharedStrings.xml").orEmpty()
        val sharedStrings = Regex("<si>.*?</si>", RegexOption.DOT_MATCHES_ALL)
            .findAll(sharedXml)
            .map { m ->
                Regex("<t[^>]*>(.*?)</t>", RegexOption.DOT_MATCHES_ALL)
                    .findAll(m.value)
                    .joinToString("") { unescapeXml(it.groupValues[1]) }
            }.toList()

        val sheets = readAllMatchingZipEntries(file) { it.startsWith("xl/worksheets/sheet") && it.endsWith(".xml") }
            .sortedBy { it.first }
        if (sheets.isEmpty()) return ParsedDocResult(listOf("No worksheets found in XLSX."), emptyList())

        val pages = mutableListOf<String>()
        val toc = mutableListOf<Pair<String, Int>>()
        sheets.forEachIndexed { idx, (name, xml) ->
            val sheetTitle = "Sheet ${idx + 1} (${name.substringAfterLast('/')})"
            toc.add(sheetTitle to idx)
            val rows = Regex("<row[^>]*>(.*?)</row>", RegexOption.DOT_MATCHES_ALL).findAll(xml).map { rowMatch ->
                Regex("<c([^>]*)>(.*?)</c>", RegexOption.DOT_MATCHES_ALL).findAll(rowMatch.groupValues[1]).map { cell ->
                    val attrs = cell.groupValues[1]
                    val inner = cell.groupValues[2]
                    val inlineText = Regex("<t[^>]*>(.*?)</t>").find(inner)?.groupValues?.get(1)
                    val vVal = Regex("<v>(.*?)</v>").find(inner)?.groupValues?.get(1)
                    when {
                        inlineText != null -> unescapeXml(inlineText)
                        attrs.contains("t=\"s\"") && vVal != null -> sharedStrings.getOrNull(vVal.toIntOrNull() ?: -1) ?: ""
                        vVal != null -> vVal
                        else -> ""
                    }
                }.filter { it.isNotBlank() }.joinToString("  |  ")
            }.filter { it.isNotBlank() }.toList()
            pages.add("$sheetTitle\n\n" + rows.joinToString("\n").ifBlank { "(Empty Sheet)" })
        }
        return ParsedDocResult(pages, toc)
    }

    private fun parsePptx(file: File): ParsedDocResult {
        val slides = readAllMatchingZipEntries(file) { it.startsWith("ppt/slides/slide") && it.endsWith(".xml") }
            .sortedBy { Regex("\\d+").find(it.first)?.value?.toIntOrNull() ?: 0 }
        if (slides.isEmpty()) return ParsedDocResult(listOf("No slides found in PPTX."), emptyList())

        val pages = mutableListOf<String>()
        val toc = mutableListOf<Pair<String, Int>>()
        slides.forEachIndexed { idx, (_, xml) ->
            val texts = Regex("<a:t>(.*?)</a:t>", RegexOption.DOT_MATCHES_ALL)
                .findAll(xml)
                .map { unescapeXml(it.groupValues[1]).trim() }
                .filter { it.isNotEmpty() }
                .toList()
            val header = texts.firstOrNull()?.take(36) ?: "Slide ${idx + 1}"
            toc.add("Slide ${idx + 1}: $header" to idx)
            pages.add("SLIDE ${idx + 1}\n\n" + texts.joinToString("\n\n").ifBlank { "(Visual Slide)" })
        }
        return ParsedDocResult(pages, toc)
    }

    private fun parseEpub(file: File): ParsedDocResult {
        val chapters = readAllMatchingZipEntries(file) {
            val l = it.lowercase()
            (l.endsWith(".xhtml") || l.endsWith(".html") || l.endsWith(".htm")) && !l.contains("toc")
        }.sortedBy { it.first }
        if (chapters.isEmpty()) return ParsedDocResult(listOf("No readable chapters in EPUB."), emptyList())

        val pages = mutableListOf<String>()
        val toc = mutableListOf<Pair<String, Int>>()
        chapters.forEachIndexed { idx, (_, html) ->
            val plain = html
                .replace(Regex("<script[^>]*>.*?</script>", RegexOption.DOT_MATCHES_ALL), " ")
                .replace(Regex("<style[^>]*>.*?</style>", RegexOption.DOT_MATCHES_ALL), " ")
                .replace(Regex("</(p|div|h1|h2|h3|li|br)>", RegexOption.IGNORE_CASE), "\n")
                .replace(Regex("<[^>]+>"), " ")
                .let { unescapeXml(it) }
                .replace(Regex("[ \\t]+"), " ")
                .replace(Regex("\\n{3,}"), "\n\n")
                .trim()
            if (plain.isNotBlank()) {
                val title = plain.lineSequence().firstOrNull { it.isNotBlank() }?.take(36) ?: "Chapter ${idx + 1}"
                toc.add(title to pages.size)
                pages.add(plain)
            }
        }
        return ParsedDocResult(pages.ifEmpty { listOf("Empty EPUB.") }, toc)
    }

    private fun readZipEntry(file: File, targetPath: String): String? {
        return try {
            ZipInputStream(FileInputStream(file)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name == targetPath) {
                        return zis.bufferedReader().readText()
                    }
                    entry = zis.nextEntry
                }
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun readAllMatchingZipEntries(file: File, predicate: (String) -> Boolean): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        try {
            ZipInputStream(FileInputStream(file)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && predicate(entry.name)) {
                        result.add(entry.name to zis.bufferedReader().readText())
                    }
                    entry = zis.nextEntry
                }
            }
        } catch (_: Exception) {
            // Return whatever was parsed
        }
        return result
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx) ?: "Imported.pdf"
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "Imported.pdf"
    }

    private fun unescapeXml(s: String): String = s
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&nbsp;", " ")
}
