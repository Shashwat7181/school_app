package com.example.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.model.ImportantDownloadRecord
import com.example.model.SchoolConstants
import com.example.model.UserRole
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.Locale

@JsonClass(generateAdapter = true)
data class ImportantDownloadWireDto(
    val id: String = "",
    val title: String = "",
    val category: String = "Circulars",
    val description: String = "",
    @Json(name = "file_name") val fileName: String = "",
    @Json(name = "mime_type") val mimeType: String = "application/pdf",
    @Json(name = "file_ext_label") val fileExtLabel: String = "",
    @Json(name = "file_size_bytes") val fileSizeBytes: Long = 0L,
    @Json(name = "storage_path") val storagePath: String? = null,
    @Json(name = "public_url") val publicUrl: String? = null,
    @Json(name = "local_file_path") val localFilePath: String? = null,
    @Json(name = "target_class") val targetClass: String = "All Classes",
    @Json(name = "uploaded_by") val uploadedBy: String = "School Office",
    @Json(name = "uploaded_role") val uploadedRole: String = "principal",
    @Json(name = "created_at") val createdAt: String = "",
    @Json(name = "is_synced") val isSynced: Boolean = true,
)

data class PickedDocumentPayload(
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray,
)

data class DownloadUploadValidation(
    val isValid: Boolean,
    val error: String? = null,
    val normalizedFileName: String = "",
    val resolvedMimeType: String = "application/pdf",
    val formatLabel: String = "PDF",
)

object ImportantDownloadsEngine {
    const val MAX_UPLOAD_BYTES = 15L * 1024L * 1024L // 15 MB

    val CATEGORIES = listOf(
        "All",
        "Syllabus",
        "Date Sheet",
        "Prospectus",
        "Forms",
        "Circulars",
        "Holiday List",
    )

    val UPLOAD_CATEGORIES = listOf(
        "Syllabus",
        "Date Sheet",
        "Prospectus",
        "Forms",
        "Circulars",
        "Holiday List",
    )

    val ALLOWED_OPEN_DOCUMENT_MIME_TYPES = arrayOf(
        "application/pdf",
        "application/msword",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/vnd.ms-excel",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "text/csv",
        "text/comma-separated-values",
        "image/png",
        "image/jpeg",
        "image/webp",
    )

    private val ALLOWED_EXTENSIONS = setOf(
        "pdf", "doc", "docx", "xls", "xlsx", "csv", "png", "jpg", "jpeg", "webp"
    )

    fun canManageDownloads(role: UserRole?): Boolean =
        role == UserRole.PRINCIPAL || role == UserRole.DESIGNER

    fun sanitizeFileName(rawName: String): String {
        val cleaned = rawName.trim().ifBlank { "document_${System.currentTimeMillis()}.pdf" }
        val replaced = cleaned.replace(Regex("[^A-Za-z0-9._-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
        return replaced.ifBlank { "document_${System.currentTimeMillis()}.pdf" }
    }

    fun resolveFormatLabel(fileName: String, mimeType: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
        val mime = mimeType.lowercase(Locale.US)
        return when {
            ext == "pdf" || mime.contains("pdf") -> "PDF"
            ext in setOf("doc", "docx") || mime.contains("word") || mime.contains("msword") -> "DOC"
            ext in setOf("xls", "xlsx", "csv") || mime.contains("excel") || mime.contains("sheet") || mime.contains("csv") -> "XLS"
            ext in setOf("png", "jpg", "jpeg", "webp") || mime.startsWith("image/") -> "IMG"
            else -> ext.uppercase(Locale.US).ifBlank { "FILE" }
        }
    }

    fun inferMimeType(fileName: String, rawMime: String?): String {
        val cleanMime = rawMime?.trim().orEmpty()
        if (cleanMime.isNotBlank() && cleanMime != "application/octet-stream") {
            return cleanMime
        }
        return when (fileName.substringAfterLast('.', "").lowercase(Locale.US)) {
            "pdf" -> "application/pdf"
            "doc" -> "application/msword"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "xls" -> "application/vnd.ms-excel"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "csv" -> "text/csv"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            else -> "application/octet-stream"
        }
    }

    fun validateDownloadUpload(
        title: String,
        category: String,
        fileName: String,
        mimeType: String,
        sizeBytes: Long,
    ): DownloadUploadValidation {
        if (title.trim().length < 3) {
            return DownloadUploadValidation(false, "Please enter a clear document title (at least 3 characters).")
        }
        if (category !in UPLOAD_CATEGORIES) {
            return DownloadUploadValidation(false, "Select a valid category tag.")
        }
        if (sizeBytes <= 0L) {
            return DownloadUploadValidation(false, "Selected file is empty.")
        }
        if (sizeBytes > MAX_UPLOAD_BYTES) {
            return DownloadUploadValidation(false, "File size exceeds 15 MB limit (${formatFileSize(sizeBytes)}).")
        }
        val safeName = sanitizeFileName(fileName)
        val ext = safeName.substringAfterLast('.', "").lowercase(Locale.US)
        val resolvedMime = inferMimeType(safeName, mimeType)
        val mimeLower = resolvedMime.lowercase(Locale.US)

        val isAllowedExt = ext in ALLOWED_EXTENSIONS
        val isAllowedMime = mimeLower == "application/pdf" ||
            mimeLower == "application/msword" ||
            mimeLower.contains("wordprocessingml") ||
            mimeLower == "application/vnd.ms-excel" ||
            mimeLower.contains("spreadsheetml") ||
            mimeLower.contains("csv") ||
            mimeLower.startsWith("image/")

        if (!isAllowedExt && !isAllowedMime) {
            return DownloadUploadValidation(
                isValid = false,
                error = "Unsupported file format. Please choose PDF, DOC/DOCX, XLS/XLSX/CSV, or PNG/JPG/WEBP.",
            )
        }
        return DownloadUploadValidation(
            isValid = true,
            normalizedFileName = safeName,
            resolvedMimeType = resolvedMime,
            formatLabel = resolveFormatLabel(safeName, resolvedMime),
        )
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "Ready PDF"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return "${kb.toInt().coerceAtLeast(1)} KB"
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.1f MB", mb)
    }

    fun filterDownloads(
        items: List<ImportantDownloadRecord>,
        category: String,
        query: String,
    ): List<ImportantDownloadRecord> {
        val q = query.trim().lowercase(Locale.US)
        return items.filter { item ->
            val catOk = category == "All" || item.category.equals(category, ignoreCase = true)
            val queryOk = q.isBlank() ||
                item.title.lowercase(Locale.US).contains(q) ||
                item.description.lowercase(Locale.US).contains(q) ||
                item.category.lowercase(Locale.US).contains(q) ||
                item.targetClass.lowercase(Locale.US).contains(q) ||
                item.fileName.lowercase(Locale.US).contains(q)
            catOk && queryOk
        }
    }

    val STARTER_DOWNLOADS: List<ImportantDownloadRecord> = listOf(
        ImportantDownloadRecord(
            id = "starter-prospectus-2026",
            title = "Admission Prospectus & Fee Schedule (2026-27)",
            category = "Prospectus",
            description = "Official school prospectus covering nursery to Class 12 admissions, fee slabs, campus facilities, and rules.",
            fileName = "SSVM_Prospectus_2026_27.pdf",
            mimeType = "application/pdf",
            fileExtLabel = "PDF",
            fileSizeBytes = 2480L,
            targetClass = "All Classes",
            uploadedBy = "Principal Office",
            uploadedRole = "principal",
            createdAt = "2026-04-01",
            isSynced = true,
        ),
        ImportantDownloadRecord(
            id = "starter-syllabus-classes",
            title = "Annual Academic Syllabus (Classes 1 to 12)",
            category = "Syllabus",
            description = "Term-wise NCERT + Vidya Bharati syllabus blueprint, practical subjects, and moral education units.",
            fileName = "SSVM_Annual_Syllabus_2026_27.pdf",
            mimeType = "application/pdf",
            fileExtLabel = "PDF",
            fileSizeBytes = 2640L,
            targetClass = "Classes 1-12",
            uploadedBy = "Academic Cell",
            uploadedRole = "principal",
            createdAt = "2026-04-05",
            isSynced = true,
        ),
        ImportantDownloadRecord(
            id = "starter-datesheet-hy",
            title = "Half-Yearly & Annual Exam Date Sheet",
            category = "Date Sheet",
            description = "Examination timing, practical viva slots, reporting instructions, and admit card guidelines.",
            fileName = "SSVM_Exam_DateSheet_2026_27.pdf",
            mimeType = "application/pdf",
            fileExtLabel = "PDF",
            fileSizeBytes = 2320L,
            targetClass = "Classes 6-12",
            uploadedBy = "Examination Controller",
            uploadedRole = "principal",
            createdAt = "2026-04-10",
            isSynced = true,
        ),
        ImportantDownloadRecord(
            id = "starter-tc-admission-form",
            title = "Admission & Transfer Certificate (TC) Application Form",
            category = "Forms",
            description = "Printable parent declaration, document checklist, and student registration proforma.",
            fileName = "SSVM_Admission_TC_Form.pdf",
            mimeType = "application/pdf",
            fileExtLabel = "PDF",
            fileSizeBytes = 2180L,
            targetClass = "New Admissions",
            uploadedBy = "Office Desk",
            uploadedRole = "designer",
            createdAt = "2026-04-12",
            isSynced = true,
        ),
        ImportantDownloadRecord(
            id = "starter-holiday-calendar",
            title = "Academic & Festival Holiday Calendar (2026-27)",
            category = "Holiday List",
            description = "Complete list of national holidays, Vidya Bharati utsavs, PTM Saturdays, and vacation dates.",
            fileName = "SSVM_Holiday_Calendar_2026_27.pdf",
            mimeType = "application/pdf",
            fileExtLabel = "PDF",
            fileSizeBytes = 2290L,
            targetClass = "All Classes",
            uploadedBy = "Web Master & Office",
            uploadedRole = "designer",
            createdAt = "2026-04-15",
            isSynced = true,
        ),
    )

    private val moshi: Moshi by lazy { Moshi.Builder().build() }
    private val listAdapter by lazy {
        val listType = Types.newParameterizedType(List::class.java, ImportantDownloadWireDto::class.java)
        moshi.adapter<List<ImportantDownloadWireDto>>(listType)
    }

    fun serializeList(list: List<ImportantDownloadRecord>): String {
        val dtos = list.map { d ->
            ImportantDownloadWireDto(
                id = d.id,
                title = d.title,
                category = d.category,
                description = d.description,
                fileName = d.fileName,
                mimeType = d.mimeType,
                fileExtLabel = d.fileExtLabel,
                fileSizeBytes = d.fileSizeBytes,
                storagePath = d.storagePath?.takeIf { it.isNotBlank() },
                publicUrl = d.publicUrl?.takeIf { it.isNotBlank() },
                localFilePath = d.localFilePath?.takeIf { it.isNotBlank() },
                targetClass = d.targetClass,
                uploadedBy = d.uploadedBy,
                uploadedRole = d.uploadedRole,
                createdAt = d.createdAt,
                isSynced = d.isSynced,
            )
        }
        return listAdapter.toJson(dtos)
    }

    fun parseList(rawJson: String): List<ImportantDownloadRecord> {
        if (rawJson.isBlank()) return emptyList()
        val dtos = runCatching { listAdapter.fromJson(rawJson) }.getOrNull().orEmpty()
        return dtos.mapIndexedNotNull { idx, dto ->
            val title = dto.title.trim()
            val fileName = dto.fileName.trim()
            if (title.isBlank() || fileName.isBlank()) return@mapIndexedNotNull null
            val mime = dto.mimeType.ifBlank { "application/pdf" }
            ImportantDownloadRecord(
                id = dto.id.ifBlank { "dl-$idx" },
                title = title,
                category = dto.category.ifBlank { "Circulars" },
                description = dto.description,
                fileName = fileName,
                mimeType = mime,
                fileExtLabel = dto.fileExtLabel.ifBlank { resolveFormatLabel(fileName, mime) },
                fileSizeBytes = dto.fileSizeBytes,
                storagePath = dto.storagePath?.takeIf { it.isNotBlank() && it != "null" },
                publicUrl = dto.publicUrl?.takeIf { it.isNotBlank() && it != "null" },
                localFilePath = dto.localFilePath?.takeIf { it.isNotBlank() && it != "null" },
                targetClass = dto.targetClass.ifBlank { "All Classes" },
                uploadedBy = dto.uploadedBy.ifBlank { "School Office" },
                uploadedRole = dto.uploadedRole.ifBlank { "principal" },
                createdAt = dto.createdAt.take(10),
                isSynced = dto.isSynced,
            )
        }
    }

    /**
     * Pure-Kotlin valid single-page PDF-1.4 generator for built-in starter school circulars/forms,
     * ensuring offline starter PDFs always open cleanly in any PDF viewer.
     */
    fun buildStarterPdfBytes(record: ImportantDownloadRecord): ByteArray {
        fun esc(text: String): String = text
            .replace("\\", "\\\\")
            .replace("(", "\\(")
            .replace(")", "\\)")
            .replace(Regex("[^\\x20-\\x7E]"), " ")

        val lines = listOf(
            SchoolConstants.SCHOOL_NAME.uppercase(Locale.US),
            "${SchoolConstants.CITY} | ${SchoolConstants.AFFILIATION}",
            "------------------------------------------------------------------",
            "DOCUMENT: ${record.title}",
            "CATEGORY: ${record.category}   |   FOR: ${record.targetClass}",
            "PUBLISHED BY: ${record.uploadedBy}   |   DATE: ${record.createdAt}",
            "------------------------------------------------------------------",
            "",
            record.description.ifBlank { "Official campus document issued by Saraswati Vidya Mandir." },
            "",
            "KEY INSTRUCTIONS FOR STUDENTS & PARENTS:",
            "1. Keep a copy of this circular/schedule for session 2026-27 reference.",
            "2. Verify any updates directly via the SARASWATI School Portal app.",
            "3. For queries contact Office Desk: ${SchoolConstants.PHONE}",
            "4. Official Code: ${SchoolConstants.SCHOOL_CODE} | Session 2026-27",
        )

        val streamBody = buildString {
            append("BT\n/F1 13 Tf\n48 770 Td\n")
            lines.forEachIndexed { idx, line ->
                if (idx == 0) {
                    append("/F2 14 Tf\n(${esc(line)}) Tj\n")
                } else if (idx == 3) {
                    append("0 -20 Td\n/F2 12 Tf\n(${esc(line)}) Tj\n/F1 11 Tf\n")
                } else {
                    append("0 -18 Td\n(${esc(line)}) Tj\n")
                }
            }
            append("ET\n")
        }

        val objects = listOf(
            "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
            "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
            "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R /F2 6 0 R >> >> >>\nendobj\n",
            "4 0 obj\n<< /Length ${streamBody.toByteArray(StandardCharsets.US_ASCII).size} >>\nstream\n${streamBody}endstream\nendobj\n",
            "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n",
            "6 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n",
        )

        val header = "%PDF-1.4\n"
        val sb = StringBuilder(header)
        val offsets = mutableListOf(0)
        objects.forEach { obj ->
            offsets.add(sb.length)
            sb.append(obj)
        }
        val xrefPos = sb.length
        sb.append("xref\n0 ${objects.size + 1}\n")
        sb.append("0000000000 65535 f \n")
        for (i in 1..objects.size) {
            sb.append(String.format(Locale.US, "%010d 00000 n \n", offsets[i]))
        }
        sb.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefPos\n%%EOF\n")
        return sb.toString().toByteArray(StandardCharsets.US_ASCII)
    }
}

object DocumentFileHelper {
    private fun docsDir(context: Context): File =
        File(context.filesDir, "documents").apply { if (!exists()) mkdirs() }

    suspend fun readPickedDocument(context: Context, uri: Uri): PickedDocumentPayload = withContext(Dispatchers.IO) {
        var displayName = "document_${System.currentTimeMillis()}"
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    displayName = cursor.getString(idx)?.takeIf { it.isNotBlank() } ?: displayName
                }
            }
        }
        val mime = context.contentResolver.getType(uri)
            ?: ImportantDownloadsEngine.inferMimeType(displayName, null)
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Unable to read selected file.")
        PickedDocumentPayload(
            fileName = ImportantDownloadsEngine.sanitizeFileName(displayName),
            mimeType = mime,
            bytes = bytes,
        )
    }

    suspend fun saveBytesToDocuments(
        context: Context,
        fileName: String,
        bytes: ByteArray,
    ): File = withContext(Dispatchers.IO) {
        val safe = ImportantDownloadsEngine.sanitizeFileName(fileName)
        val outFile = File(docsDir(context), safe)
        outFile.writeBytes(bytes)
        outFile
    }

    fun openFile(context: Context, file: File, mimeType: String): Boolean {
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(viewIntent)
            true
        }.getOrElse {
            shareFile(context, file, mimeType, "Open / Save ${file.name}")
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String): Boolean {
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }
}
