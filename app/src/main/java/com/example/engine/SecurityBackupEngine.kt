package com.example.engine

import android.content.Context
import android.content.Intent
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.FragmentActivity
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
}
