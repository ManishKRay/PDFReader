package com.example.engine

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.fragment.app.FragmentActivity
import com.example.MainActivity
import com.example.R
import com.example.data.AnnotationEntity
import com.example.data.DocumentEntity
import com.example.data.VocabWordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object SecurityBackupEngine {
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val KEY_BITS = 256
    private const val ITERATIONS = 65_536

    /**
     * Encrypts a document in-place with AES-256-GCM using PBKDF2WithHmacSHA256.
     * Returns the new encrypted file path (`.fenc`).
     */
    suspend fun lockFileAes256(sourceFile: File, password: String): File = withContext(Dispatchers.IO) {
        val random = SecureRandom()
        val salt = ByteArray(SALT_LEN).also { random.nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { random.nextBytes(it) }
        val key = deriveAes256Key(password, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val plainBytes = sourceFile.readBytes()
        val cipherBytes = cipher.doFinal(plainBytes)

        val encFile = File(sourceFile.parentFile, "${sourceFile.name}.fenc")
        FileOutputStream(encFile).use { fos ->
            fos.write(salt)
            fos.write(iv)
            fos.write(cipherBytes)
        }
        sourceFile.delete()
        encFile
    }

    /**
     * Decrypts an AES-256-GCM `.fenc` file back to its original path.
     * Throws AEADBadTagException if password is wrong.
     */
    suspend fun unlockFileAes256(encryptedFile: File, password: String): File = withContext(Dispatchers.IO) {
        val all = encryptedFile.readBytes()
        require(all.size > SALT_LEN + IV_LEN + 16) { "Corrupted encrypted file." }
        val salt = all.copyOfRange(0, SALT_LEN)
        val iv = all.copyOfRange(SALT_LEN, SALT_LEN + IV_LEN)
        val cipherBytes = all.copyOfRange(SALT_LEN + IV_LEN, all.size)

        val key = deriveAes256Key(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        val plainBytes = cipher.doFinal(cipherBytes)

        val origName = encryptedFile.name.removeSuffix(".fenc")
        val plainFile = File(encryptedFile.parentFile, origName)
        plainFile.writeBytes(plainBytes)
        encryptedFile.delete()
        plainFile
    }

    private fun deriveAes256Key(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }

    fun isBiometricAvailable(context: Context): Boolean {
        val manager = BiometricManager.from(context)
        val canAuth = manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        return canAuth == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun authenticateBiometric(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (!isBiometricAvailable(activity)) {
            onError("Biometric or device screen lock is not configured on this device.")
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    onError(errString.toString())
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()
        prompt.authenticate(info)
    }

    /**
     * Creates a complete local ZIP backup containing all library documents,
     * vocabulary vault CSV, and annotations JSON (ready for local archival or Drive upload).
     */
    suspend fun createLocalZipBackup(
        context: Context,
        documents: List<DocumentEntity>,
        vocab: List<VocabWordEntity>,
        annotations: List<AnnotationEntity>
    ): File = withContext(Dispatchers.IO) {
        val zipFile = File(
            PdfCoreEngine.getExportsDir(context),
            "FolioPDF_Backup_${System.currentTimeMillis()}.zip"
        )
        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            // 1. Add documents
            documents.forEach { doc ->
                val f = File(doc.filePath)
                if (f.exists()) {
                    zos.putNextEntry(ZipEntry("documents/${f.name}"))
                    FileInputStream(f).use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
            // 2. Add vocabulary CSV
            val vocabCsv = buildString {
                appendLine("No,Word,WordType,Translation,EnglishMeaning")
                vocab.forEachIndexed { idx, w ->
                    appendLine("${idx + 1},\"${w.word}\",\"${w.partOfSpeech}\",\"${w.translatedMeaning}\",\"${w.englishMeaning}\"")
                }
            }
            zos.putNextEntry(ZipEntry("vocabulary.csv"))
            zos.write(vocabCsv.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            // 3. Add annotations JSON
            val annArr = JSONArray()
            annotations.forEach { a ->
                annArr.put(
                    JSONObject().apply {
                        put("documentId", a.documentId)
                        put("pageIndex", a.pageIndex)
                        put("type", a.type)
                        put("textContent", a.textContent)
                        put("xNorm", a.xNorm)
                        put("yNorm", a.yNorm)
                    }
                )
            }
            zos.putNextEntry(ZipEntry("annotations_backup.json"))
            zos.write(annArr.toString(2).toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        zipFile
    }

    fun shareFileViaSystemSheet(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun pinFolderShortcutToHomeScreen(
        context: Context,
        folderName: String,
        isDriveFolder: Boolean = false
    ): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
        val shortcutIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra("open_folder", folderName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val safeId = "folio_folder_${folderName.lowercase().replace(Regex("[^a-z0-9]"), "_")}"
        val iconBmp = createFolderShortcutBitmap(isDriveFolder)
        val info = ShortcutInfoCompat.Builder(context, safeId)
            .setShortLabel(folderName.take(24))
            .setLongLabel(folderName)
            .setIcon(IconCompat.createWithBitmap(iconBmp))
            .setIntent(shortcutIntent)
            .build()
        return ShortcutManagerCompat.requestPinShortcut(context, info, null)
    }

    /**
     * Draws a crisp, unmistakable desktop folder icon (warm gold for local folders, emerald for Google Drive folders).
     */
    fun createFolderShortcutBitmap(isDriveFolder: Boolean = false): Bitmap {
        val size = 192
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDriveFolder) Color.parseColor("#102922") else Color.parseColor("#1D1E22")
        }
        canvas.drawRoundRect(RectF(8f, 8f, size - 8f, size - 8f), 42f, 42f, bgPaint)

        // Back folder tab
        val backPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDriveFolder) Color.parseColor("#0D9488") else Color.parseColor("#D97706")
        }
        val tabPath = Path().apply {
            moveTo(32f, 66f)
            lineTo(32f, 52f)
            quadTo(32f, 40f, 44f, 40f)
            lineTo(84f, 40f)
            lineTo(98f, 56f)
            lineTo(148f, 56f)
            quadTo(160f, 56f, 160f, 68f)
            lineTo(160f, 138f)
            quadTo(160f, 150f, 148f, 150f)
            lineTo(44f, 150f)
            quadTo(32f, 150f, 32f, 138f)
            close()
        }
        canvas.drawPath(tabPath, backPaint)

        // Front folder pocket
        val frontPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDriveFolder) Color.parseColor("#10B981") else Color.parseColor("#F59E0B")
        }
        canvas.drawRoundRect(RectF(32f, 66f, 160f, 150f), 14f, 14f, frontPaint)

        // Small PDF/Drive corner badge
        val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDriveFolder) Color.parseColor("#1D4ED8") else Color.parseColor("#DC2626")
        }
        canvas.drawRoundRect(RectF(96f, 108f, 152f, 140f), 8f, 8f, badgeBg)

        val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(if (isDriveFolder) "DRV" else "PDF", 124f, 131f, badgeText)

        return bmp
    }

    /**
     * Draws a crisp PDF desktop shortcut icon using the PDF's real first-page cover (when available)
     * plus a clean folded document sheet and red PDF badge.
     */
    fun createPdfShortcutBitmap(coverBitmap: Bitmap?, formatLabel: String = "PDF"): Bitmap {
        val size = 192
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Soft rounded background tile
        val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1C1D22")
        }
        canvas.drawRoundRect(RectF(8f, 8f, size - 8f, size - 8f), 42f, 42f, tilePaint)

        // Crisp white paper page with folded top-right dog-ear
        val left = 40f
        val top = 24f
        val right = 152f
        val bottom = 166f
        val fold = 28f

        val sheetPath = Path().apply {
            moveTo(left + 10f, top)
            lineTo(right - fold, top)
            lineTo(right, top + fold)
            lineTo(right, bottom - 10f)
            quadTo(right, bottom, right - 10f, bottom)
            lineTo(left + 10f, bottom)
            quadTo(left, bottom, left, bottom - 10f)
            lineTo(left, top + 10f)
            quadTo(left, top, left + 10f, top)
            close()
        }
        val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawPath(sheetPath, paperPaint)

        if (coverBitmap != null && !coverBitmap.isRecycled) {
            canvas.save()
            canvas.clipPath(sheetPath)
            val src = Rect(0, 0, coverBitmap.width, coverBitmap.height)
            val dst = RectF(left, top, right, bottom)
            canvas.drawBitmap(coverBitmap, src, dst, Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
        } else {
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D1D5DB")
                strokeWidth = 6f
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(56f, 58f, 114f, 58f, linePaint)
            canvas.drawLine(56f, 76f, 134f, 76f, linePaint)
            canvas.drawLine(56f, 94f, 128f, 94f, linePaint)
        }

        // Folded dog-ear corner
        val foldPath = Path().apply {
            moveTo(right - fold, top)
            lineTo(right, top + fold)
            lineTo(right - fold, top + fold)
            close()
        }
        val foldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E5E7EB") }
        canvas.drawPath(foldPath, foldPaint)

        // Subtle sheet outline
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#33000000")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawPath(sheetPath, strokePaint)

        // Red/accent format ribbon badge across lower portion of the document
        val badgeColor = when (formatLabel.uppercase()) {
            "DOCX" -> Color.parseColor("#2563EB")
            "XLSX" -> Color.parseColor("#16A34A")
            "PPTX" -> Color.parseColor("#EA580C")
            "EPUB" -> Color.parseColor("#7C3AED")
            else -> Color.parseColor("#DC2626")
        }
        val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeColor }
        canvas.drawRoundRect(RectF(28f, 114f, 164f, 152f), 10f, 10f, ribbonPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(formatLabel.uppercase().take(4), size / 2f, 142f, textPaint)

        return bmp
    }
}
