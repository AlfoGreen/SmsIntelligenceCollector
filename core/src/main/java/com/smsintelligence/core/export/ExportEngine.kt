package com.smsintelligence.core.export

import android.content.Context
import android.os.Environment
import com.opencsv.CSVWriterBuilder
import com.opencsv.ICSVWriter
import com.smsintelligence.core.database.dao.ExtractedUrlDao
import com.smsintelligence.core.database.dao.SenderOrganizationMappingDao
import com.smsintelligence.core.database.dao.SmsMessageDao
import com.smsintelligence.core.database.dao.SmsSenderDao
import com.smsintelligence.core.database.entity.ExtractedUrl
import com.smsintelligence.core.database.entity.SenderOrganizationMapping
import com.smsintelligence.core.database.entity.SmsMessage
import com.smsintelligence.core.database.entity.SmsSender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.poi.ss.usermodel.FillPatternType
import org.apache.poi.ss.usermodel.IndexedColors
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExportEngine @Inject constructor(
    private val smsMessageDao: SmsMessageDao,
    private val smsSenderDao: SmsSenderDao,
    private val extractedUrlDao: ExtractedUrlDao,
    private val mappingDao: SenderOrganizationMappingDao
) {

    enum class ExportFormat { CSV, JSON, XLSX }

    enum class ExportScope {
        SENDERS_ONLY,
        MESSAGES,
        CATEGORIES,
        SENDER_ORG_MAPPINGS,
        COMPLETE
    }

    data class ExportResult(
        val success: Boolean,
        val filePath: String? = null,
        val error: String? = null
    )

    suspend fun export(
        context: Context,
        format: ExportFormat,
        scope: ExportScope
    ): ExportResult = withContext(Dispatchers.IO) {
        try {
            val fileName = "sms_export_${scope.name.lowercase()}_${System.currentTimeMillis()}.${format.name.lowercase()}"
            val cacheFile = File(context.cacheDir, fileName)
            when (format) {
                ExportFormat.CSV -> cacheFile.writeText(buildCsv(scope), Charsets.UTF_8)
                ExportFormat.JSON -> cacheFile.writeText(buildJson(scope), Charsets.UTF_8)
                ExportFormat.XLSX -> {
                    val workbook = buildWorkbook(scope)
                    FileOutputStream(cacheFile).use { output -> workbook.write(output) }
                    workbook.close()
                }
            }
            val finalPath = copyToDownloadsOrCache(context, cacheFile, fileName)
            ExportResult(success = true, filePath = finalPath)
        } catch (e: Exception) {
            ExportResult(success = false, error = e.message ?: "Export failed")
        }
    }

    // ---------------------------------------------------------------------
    // CSV
    // ---------------------------------------------------------------------

    private suspend fun buildCsv(scope: ExportScope): String {
        val stringWriter = StringWriter()
        val csvWriter = CSVWriterBuilder(stringWriter)
            .withSeparator(',')
            .withQuoteChar('"')
            .build()

        when (scope) {
            ExportScope.SENDERS_ONLY -> writeSendersCsv(csvWriter)
            ExportScope.MESSAGES -> writeMessagesCsv(csvWriter)
            ExportScope.CATEGORIES -> writeCategoriesCsv(csvWriter)
            ExportScope.SENDER_ORG_MAPPINGS -> writeMappingsCsv(csvWriter)
            ExportScope.COMPLETE -> {
                writeSummaryCsv(csvWriter)
                csvWriter.writeNext(emptyArray())
                writeMessagesCsv(csvWriter)
                csvWriter.writeNext(emptyArray())
                writeSendersCsv(csvWriter)
                csvWriter.writeNext(emptyArray())
                writeCategoriesCsv(csvWriter)
                csvWriter.writeNext(emptyArray())
                writeMappingsCsv(csvWriter)
                csvWriter.writeNext(emptyArray())
                writeUrlsCsv(csvWriter)
            }
        }
        csvWriter.close()
        return stringWriter.toString()
    }

    private fun writeTableCsv(
        csvWriter: ICSVWriter,
        headers: List<String>,
        rows: List<List<Any?>>
    ) {
        csvWriter.writeNext(headers.toTypedArray())
        for (row in rows) {
            csvWriter.writeNext(row.map { it?.toString() ?: "" }.toTypedArray())
        }
    }

    private suspend fun writeSummaryCsv(csvWriter: ICSVWriter) {
        csvWriter.writeNext(arrayOf("خلاصه خروجی پایگاه داده پیامک"))
        csvWriter.writeNext(arrayOf("زمان خروجی", formatTime(System.currentTimeMillis())))
        csvWriter.writeNext(arrayOf("تعداد پیام‌ها", smsMessageDao.countMessages().toString()))
        csvWriter.writeNext(arrayOf("تعداد فرستندگان", smsSenderDao.getAllSendersOnce().size.toString()))
        csvWriter.writeNext(arrayOf("تعداد آدرس‌های استخراج‌شده", extractedUrlDao.getAllUrlsOnce().size.toString()))
        csvWriter.writeNext(arrayOf("تعداد نگاشت‌های فرستنده-سازمان", mappingDao.getAllMappingsOnce().size.toString()))
    }

    private suspend fun writeMessagesCsv(csvWriter: ICSVWriter) {
        writeTableCsv(csvWriter, MESSAGE_HEADERS, messageRows())
    }

    private suspend fun writeSendersCsv(csvWriter: ICSVWriter) {
        writeTableCsv(csvWriter, SENDER_HEADERS, senderRows())
    }

    private suspend fun writeCategoriesCsv(csvWriter: ICSVWriter) {
        writeTableCsv(csvWriter, CATEGORY_HEADERS, categoryRows())
    }

    private suspend fun writeMappingsCsv(csvWriter: ICSVWriter) {
        writeTableCsv(csvWriter, MAPPING_HEADERS, mappingRows())
    }

    private suspend fun writeUrlsCsv(csvWriter: ICSVWriter) {
        writeTableCsv(csvWriter, URL_HEADERS, urlRows())
    }

    // ---------------------------------------------------------------------
    // JSON
    // ---------------------------------------------------------------------

    private suspend fun buildJson(scope: ExportScope): String {
        val root = JSONObject()
        root.put("export_timestamp", System.currentTimeMillis())
        root.put("export_date", formatTime(System.currentTimeMillis()))
        root.put("export_scope", scope.name)

        val messages = smsMessageDao.getAllMessagesOnce()
        val senders = smsSenderDao.getAllSendersOnce()
        val senderById = senders.associateBy { it.id }
        val mappings = mappingDao.getAllMappingsOnce()
        val urls = extractedUrlDao.getAllUrlsOnce()

        if (scope == ExportScope.MESSAGES || scope == ExportScope.COMPLETE) {
            root.put("message_count", messages.size)
            root.put("messages", JSONArray().apply {
                messages.forEach { put(messageJson(it, senderById[it.senderId])) }
            })
        }
        if (scope == ExportScope.SENDERS_ONLY || scope == ExportScope.COMPLETE) {
            root.put("sender_count", senders.size)
            root.put("senders", JSONArray().apply {
                senders.forEach { put(senderJson(it)) }
            })
        }
        if (scope == ExportScope.CATEGORIES || scope == ExportScope.COMPLETE) {
            val categories = smsMessageDao.getCategoryDistributionOnce()
            root.put("category_count", categories.size)
            root.put("categories", JSONArray().apply {
                categories.forEach { item ->
                    put(JSONObject().put("category", item.main_category).put("count", item.cnt))
                }
            })
        }
        if (scope == ExportScope.SENDER_ORG_MAPPINGS || scope == ExportScope.COMPLETE) {
            root.put("mapping_count", mappings.size)
            root.put("mappings", JSONArray().apply {
                mappings.forEach { put(mappingJson(it, senderById[it.senderId])) }
            })
        }
        if (scope == ExportScope.COMPLETE) {
            root.put("url_count", urls.size)
            root.put("urls", JSONArray().apply {
                urls.forEach { put(urlJson(it, messages.firstOrNull { m -> m.id == it.messageId })) }
            })
        }
        return root.toString()
    }

    private fun messageJson(message: SmsMessage, sender: SmsSender?): JSONObject =
        JSONObject().apply {
            put("id", message.id)
            put("sender_id", message.senderId)
            put("sender_address_original", message.senderAddressOriginal)
            put("sender_address_normalized", message.senderAddressNormalized)
            put("sender_type", sender?.senderType ?: "")
            put("sender_format", sender?.senderFormat ?: "")
            put("message_body", message.messageBody)
            put("main_category", message.mainCategory)
            put("sub_category", message.subCategory)
            put("engagement_type", message.engagementType)
            put("received_at", message.receivedAt)
            put("received_at_text", formatTime(message.receivedAt))
            put("classification_confidence", message.classificationConfidence.toDouble())
            put("classification_method", message.classificationMethod)
            put("contains_url", message.containsUrl)
            put("contains_otp", message.containsOtp)
            put("contains_phone", message.containsPhone)
            put("collection_source", message.collectionSource)
            put("created_at", message.createdAt)
        }

    private fun senderJson(sender: SmsSender): JSONObject =
        JSONObject().apply {
            put("id", sender.id)
            put("sender_address_original", sender.senderAddressOriginal)
            put("sender_address_normalized", sender.senderAddressNormalized)
            put("prefix", sender.prefix)
            put("sender_type", sender.senderType)
            put("sender_format", sender.senderFormat)
            put("probable_provider", sender.probableProvider)
            put("probable_organization", sender.probableOrganization)
            put("verification_status", sender.verificationStatus)
            put("first_seen_at", sender.firstSeenAt)
            put("first_seen_at_text", formatTime(sender.firstSeenAt))
            put("last_seen_at", sender.lastSeenAt)
            put("last_seen_at_text", formatTime(sender.lastSeenAt))
            put("total_message_count", sender.totalMessageCount)
            put("unique_message_count", sender.uniqueMessageCount)
            put("category_distribution", sender.categoryDistribution)
            put("confidence_score", sender.confidenceScore.toDouble())
            put("user_notes", sender.userNotes)
            put("created_at", sender.createdAt)
            put("updated_at", sender.updatedAt)
        }

    private fun mappingJson(mapping: SenderOrganizationMapping, sender: SmsSender?): JSONObject =
        JSONObject().apply {
            put("id", mapping.id)
            put("sender_id", mapping.senderId)
            put("sender_address", sender?.senderAddressOriginal ?: "")
            put("organization_name", mapping.organizationName)
            put("brand_name", mapping.brandName)
            put("relationship_type", mapping.relationshipType)
            put("confidence_score", mapping.confidenceScore.toDouble())
            put("evidence_source", mapping.evidenceSource)
            put("verification_status", mapping.verificationStatus)
            put("valid_from", mapping.validFrom)
            put("valid_until", mapping.validUntil ?: JSONObject.NULL)
            put("created_at", mapping.createdAt)
        }

    private fun urlJson(url: ExtractedUrl, message: SmsMessage?): JSONObject =
        JSONObject().apply {
            put("id", url.id)
            put("message_id", url.messageId)
            put("sender_address_original", message?.senderAddressOriginal ?: "")
            put("original_url", url.originalUrl)
            put("normalized_domain", url.normalizedDomain)
            put("is_shortened", url.isShortened)
            put("is_ip_address", url.isIpAddress)
            put("extracted_at", url.extractedAt)
            put("extracted_at_text", formatTime(url.extractedAt))
        }

    // ---------------------------------------------------------------------
    // XLSX
    // ---------------------------------------------------------------------

    private suspend fun buildWorkbook(scope: ExportScope): XSSFWorkbook {
        val workbook = XSSFWorkbook()
        when (scope) {
            ExportScope.MESSAGES -> addTableSheet(workbook, "پیام‌ها", MESSAGE_HEADERS, messageRows())
            ExportScope.SENDERS_ONLY -> addTableSheet(workbook, "فرستندگان", SENDER_HEADERS, senderRows())
            ExportScope.CATEGORIES -> addTableSheet(workbook, "دسته‌بندی‌ها", CATEGORY_HEADERS, categoryRows())
            ExportScope.SENDER_ORG_MAPPINGS -> addTableSheet(workbook, "نگاشت‌ها", MAPPING_HEADERS, mappingRows())
            ExportScope.COMPLETE -> {
                addSummarySheet(workbook, scope)
                addTableSheet(workbook, "پیام‌ها", MESSAGE_HEADERS, messageRows())
                addTableSheet(workbook, "فرستندگان", SENDER_HEADERS, senderRows())
                addTableSheet(workbook, "دسته‌بندی‌ها", CATEGORY_HEADERS, categoryRows())
                addTableSheet(workbook, "نگاشت‌ها", MAPPING_HEADERS, mappingRows())
                addTableSheet(workbook, "لینک‌ها", URL_HEADERS, urlRows())
            }
        }
        return workbook
    }

    private fun addTableSheet(
        workbook: XSSFWorkbook,
        sheetName: String,
        headers: List<String>,
        rows: List<List<Any?>>
    ) {
        val sheet = workbook.createSheet(sheetName)
        val headerFont = workbook.createFont().apply { bold = true }
        val headerStyle = workbook.createCellStyle().apply {
            setFont(headerFont)
            fillForegroundColor = IndexedColors.GREY_25_PERCENT.index
            fillPattern = FillPatternType.SOLID_FOREGROUND
        }

        val headerRow = sheet.createRow(0)
        headers.forEachIndexed { index, header ->
            headerRow.createCell(index).apply {
                setCellValue(header)
                cellStyle = headerStyle
            }
        }

        rows.forEachIndexed { rowIndex, values ->
            val row = sheet.createRow(rowIndex + 1)
            values.forEachIndexed { cellIndex, value ->
                val cell = row.createCell(cellIndex)
                when (value) {
                    null -> cell.setCellValue("")
                    is Number -> cell.setCellValue(value.toDouble())
                    is Boolean -> cell.setCellValue(value)
                    else -> cell.setCellValue(value.toString().take(32767))
                }
            }
        }

        sheet.createFreezePane(0, 1)
        headers.forEachIndexed { index, header ->
            val width = (header.length + 4).coerceIn(12, 40) * 256
            sheet.setColumnWidth(index, width)
        }
    }

    private suspend fun addSummarySheet(workbook: XSSFWorkbook, scope: ExportScope) {
        val sheet = workbook.createSheet("خلاصه")
        val rows = listOf(
            "گزارش خروجی پایگاه داده پیامک",
            "زمان خروجی : ${formatTime(System.currentTimeMillis())}",
            "محدوده خروجی : ${scope.name}",
            "تعداد پیام‌ها : ${smsMessageDao.countMessages()}",
            "تعداد فرستندگان : ${smsSenderDao.getAllSendersOnce().size}",
            "تعداد آدرس‌های استخراج‌شده : ${extractedUrlDao.getAllUrlsOnce().size}",
            "تعداد نگاشت‌های فرستنده-سازمان : ${mappingDao.getAllMappingsOnce().size}"
        )
        rows.forEachIndexed { index, text ->
            sheet.createRow(index).createCell(0).setCellValue(text)
        }
        sheet.setColumnWidth(0, 70 * 256)
    }

    // ---------------------------------------------------------------------
    // Rows
    // ---------------------------------------------------------------------

    private suspend fun messageRows(): List<List<Any?>> {
        val senders = smsSenderDao.getAllSendersOnce().associateBy { it.id }
        return smsMessageDao.getAllMessagesOnce().map { message ->
            val sender = senders[message.senderId]
            listOf(
                message.id,
                message.senderId,
                message.senderAddressOriginal,
                message.senderAddressNormalized,
                sender?.senderType.orEmpty(),
                sender?.senderFormat.orEmpty(),
                message.messageBody,
                message.mainCategory,
                message.subCategory,
                message.engagementType,
                formatTime(message.receivedAt),
                message.receivedAt,
                message.classificationConfidence.toDouble(),
                yesNo(message.containsUrl),
                yesNo(message.containsOtp),
                yesNo(message.containsPhone),
                message.classificationMethod,
                message.collectionSource,
                formatTime(message.createdAt)
            )
        }
    }

    private suspend fun senderRows(): List<List<Any?>> =
        smsSenderDao.getAllSendersOnce().map { sender ->
            listOf(
                sender.id,
                sender.senderAddressOriginal,
                sender.senderAddressNormalized,
                sender.prefix,
                sender.senderType,
                sender.senderFormat,
                sender.probableProvider,
                sender.probableOrganization,
                sender.verificationStatus,
                formatTime(sender.firstSeenAt),
                formatTime(sender.lastSeenAt),
                sender.totalMessageCount,
                sender.uniqueMessageCount,
                sender.confidenceScore.toDouble(),
                sender.userNotes,
                sender.categoryDistribution
            )
        }

    private suspend fun categoryRows(): List<List<Any?>> =
        smsMessageDao.getCategoryDistributionOnce().map { listOf(it.main_category, it.cnt) }

    private suspend fun mappingRows(): List<List<Any?>> {
        val senders = smsSenderDao.getAllSendersOnce().associateBy { it.id }
        return mappingDao.getAllMappingsOnce().map { mapping ->
            listOf(
                mapping.id,
                mapping.senderId,
                senders[mapping.senderId]?.senderAddressOriginal.orEmpty(),
                mapping.organizationName,
                mapping.brandName,
                mapping.relationshipType,
                mapping.confidenceScore.toDouble(),
                mapping.evidenceSource,
                mapping.verificationStatus,
                formatTime(mapping.validFrom),
                mapping.validUntil?.let { formatTime(it) } ?: ""
            )
        }
    }

    private suspend fun urlRows(): List<List<Any?>> {
        val messageById = smsMessageDao.getAllMessagesOnce().associateBy { it.id }
        return extractedUrlDao.getAllUrlsOnce().map { url ->
            listOf(
                url.id,
                url.messageId,
                messageById[url.messageId]?.senderAddressOriginal.orEmpty(),
                url.originalUrl,
                url.normalizedDomain,
                yesNo(url.isShortened),
                yesNo(url.isIpAddress),
                formatTime(url.extractedAt)
            )
        }
    }

    // ---------------------------------------------------------------------
    // Files
    // ---------------------------------------------------------------------

    private fun copyToDownloadsOrCache(context: Context, cacheFile: File, fileName: String): String {
        return try {
            // Try to save to the public Downloads folder.
            val downloadsDir = Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS
            )
            val downloadsFile = File(downloadsDir, "SmsCollector/$fileName")
            downloadsFile.parentFile?.mkdirs()
            cacheFile.copyTo(downloadsFile, overwrite = true)
            downloadsFile.absolutePath
        } catch (e: Exception) {
            // Fall back to the app cache directory (still reported to the UI).
            cacheFile.absolutePath
        }
    }

    private fun formatTime(millis: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(millis))

    private fun yesNo(value: Boolean): String = if (value) "بله" else "خیر"

    /**
     * Get the database size in bytes.
     */
    fun getDatabaseSize(context: Context): Long {
        return try {
            val dbPath = context.getDatabasePath("sms_intelligence.db")
            if (dbPath.exists()) dbPath.length() else 0L
        } catch (e: Exception) {
            0L
        }
    }

    companion object {
        private val MESSAGE_HEADERS = listOf(
            "ID",
            "شناسه فرستنده",
            "فرستنده",
            "فرستنده نرمال‌شده",
            "نوع فرستنده",
            "فرمت فرستنده",
            "متن پیام",
            "دسته‌بندی اصلی",
            "زیرمجموعه",
            "نوع رفتار",
            "زمان دریافت",
            "زمان دریافت (ms)",
            "امتیاز اطمینان",
            "حاوی URL",
            "حاوی OTP",
            "حاوی شماره تماس",
            "روش طبقه‌بندی",
            "منبع جمع‌آوری",
            "زمان ثبت"
        )

        private val SENDER_HEADERS = listOf(
            "ID",
            "آدرس اصلی",
            "آدرس نرمال‌شده",
            "پیش‌شماره",
            "نوع فرستنده",
            "فرمت فرستنده",
            "ارائه‌دهنده احتمالی",
            "سازمان احتمالی",
            "وضعیت تأیید",
            "اولین مشاهده",
            "آخرین مشاهده",
            "تعداد پیام",
            "تعداد پیام یکتا",
            "امتیاز اطمینان",
            "یادداشت کاربر",
            "توزیع دسته‌بندی"
        )

        private val CATEGORY_HEADERS = listOf("دسته‌بندی", "تعداد")

        private val MAPPING_HEADERS = listOf(
            "ID",
            "شناسه فرستنده",
            "فرستنده",
            "سازمان",
            "برند",
            "نوع ارتباط",
            "امتیاز اطمینان",
            "منبع شواهد",
            "وضعیت تأیید",
            "از تاریخ",
            "تا تاریخ"
        )

        private val URL_HEADERS = listOf(
            "ID",
            "شناسه پیام",
            "فرستنده",
            "نشانی اصلی",
            "دامنه",
            "کوتاه‌شده",
            "آدرس IP",
            "زمان استخراج"
        )
    }
}
