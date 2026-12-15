package com.smsintelligence.core.export

import android.content.ContentValues
import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import com.opencsv.CSVWriterBuilder
import com.opencsv.ICSVWriter
import com.smsintelligence.core.database.dao.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.poi.ss.usermodel.WorkbookFactory
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileOutputStream
import java.io.StringWriter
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
            when (format) {
                ExportFormat.CSV -> exportCsv(context, scope)
                ExportFormat.JSON -> exportJson(context, scope)
                ExportFormat.XLSX -> exportXlsx(context, scope)
            }
        } catch (e: Exception) {
            ExportResult(success = false, error = e.message ?: "Export failed")
        }
    }

    private suspend fun exportCsv(context: Context, scope: ExportScope): ExportResult {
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
                writeSendersCsv(csvWriter)
                csvWriter.writeNext(emptyArray())
                writeMessagesCsv(csvWriter)
                csvWriter.writeNext(emptyArray())
                writeMappingsCsv(csvWriter)
            }
        }
        csvWriter.close()

        val fileName = "sms_export_${scope.name.lowercase()}_${System.currentTimeMillis()}.csv"
        return writeToFile(context, stringWriter.toString(), fileName, "text/csv")
    }

    private fun writeSendersCsv(csvWriter: ICSVWriter) {
        csvWriter.writeNext(arrayOf(
            "ID", "آدرس اصلی", "آدرس نرمال‌سازی", "پیش‌شماره",
            "نوع فرستنده", "فرمت", "سازمان احتمالی", "وضعیت تأیید",
            "اولین مشاهده", "آخرین مشاهده", "تعداد پیام", "امتیاز اطمینان"
        ))
    }

    private fun writeMessagesCsv(csvWriter: ICSVWriter) {
        csvWriter.writeNext(arrayOf(
            "ID", "فرستنده", "متن پیام", "دسته‌بندی اصلی",
            "زیرمجموعه", "زمان دریافت", "امتیاز اطمینان",
            "حاوی URL", "حاوی OTP"
        ))
    }

    private fun writeCategoriesCsv(csvWriter: ICSVWriter) {
        csvWriter.writeNext(arrayOf(
            "دسته‌بندی", "تعداد"
        ))
    }

    private fun writeMappingsCsv(csvWriter: ICSVWriter) {
        csvWriter.writeNext(arrayOf(
            "فرستنده", "سازمان", "برند", "نوع ارتباط",
            "امتیاز اطمینان", "وضعیت تأیید"
        ))
    }

    private suspend fun exportJson(context: Context, scope: ExportScope): ExportResult {
        val moshi = com.squareup.moshi.Moshi.Builder().build()
        val adapter = moshi.adapter(Map::class.java)

        val data = mutableMapOf<String, Any>()
        data["export_timestamp"] = System.currentTimeMillis()
        data["export_scope"] = scope.name

        when (scope) {
            ExportScope.SENDERS_ONLY -> {
                data["senders"] = "senders_placeholder"
            }
            ExportScope.MESSAGES -> {
                data["messages"] = "messages_placeholder"
            }
            ExportScope.COMPLETE -> {
                data["senders"] = "senders_placeholder"
                data["messages"] = "messages_placeholder"
            }
            else -> { data["data"] = "placeholder" }
        }

        val json = adapter.toJson(data)
        val fileName = "sms_export_${scope.name.lowercase()}_${System.currentTimeMillis()}.json"

        return writeToFile(context, json, fileName, "application/json")
    }

    private suspend fun exportXlsx(context: Context, scope: ExportScope): ExportResult {
        val workbook = XSSFWorkbook()
        when (scope) {
            ExportScope.SENDERS_ONLY -> {
                val sheet = workbook.createSheet("فرستندگان")
                val header = sheet.createRow(0)
                listOf("ID", "آدرس", "نوع", "فرمت", "تعداد پیام", "سازمان").forEachIndexed { i, h ->
                    header.createCell(i).setCellValue(h)
                }
            }
            ExportScope.MESSAGES -> {
                val sheet = workbook.createSheet("پیام‌ها")
                val header = sheet.createRow(0)
                listOf("ID", "فرستنده", "متن", "دسته‌بندی", "زمان").forEachIndexed { i, h ->
                    header.createCell(i).setCellValue(h)
                }
            }
            ExportScope.COMPLETE -> {
                createSenderSheet(workbook)
                createMessageSheet(workbook)
                createMappingSheet(workbook)
            }
            else -> {
                val sheet = workbook.createSheet("داده‌ها")
                sheet.createRow(0).createCell(0).setCellValue("No data")
            }
        }

        val fileName = "sms_export_${scope.name.lowercase()}_${System.currentTimeMillis()}.xlsx"
        val file = File(context.cacheDir, fileName)
        FileOutputStream(file).use { output ->
            workbook.write(output)
        }
        workbook.close()

        val finalPath = copyToDownloadsOrCache(context, file, fileName)
        return ExportResult(success = true, filePath = finalPath)
    }

    private fun createSenderSheet(workbook: XSSFWorkbook) {
        val sheet = workbook.createSheet("فرستندگان")
        val header = sheet.createRow(0)
        listOf("ID", "آدرس اصلی", "آدرس نرمال", "نوع", "فرمت",
            "سازمان", "امتیاز", "اولین", "آخرین", "تعداد").forEachIndexed { i, h ->
            header.createCell(i).setCellValue(h)
        }
    }

    private fun createMessageSheet(workbook: XSSFWorkbook) {
        val sheet = workbook.createSheet("پیام‌ها")
        val header = sheet.createRow(0)
        listOf("ID", "فرستنده", "متن پیام", "دسته‌بندی", "زیرمجموعه",
            "زمان", "امتیاز", "URL", "OTP").forEachIndexed { i, h ->
            header.createCell(i).setCellValue(h)
        }
    }

    private fun createMappingSheet(workbook: XSSFWorkbook) {
        val sheet = workbook.createSheet("نگاشت‌ها")
        val header = sheet.createRow(0)
        listOf("فرستنده", "سازمان", "برند", "نوع", "امتیاز", "وضعیت").forEachIndexed { i, h ->
            header.createCell(i).setCellValue(h)
        }
    }

    private fun writeToFile(
        context: Context,
        content: String,
        fileName: String,
        mimeType: String
    ): ExportResult {
        return try {
            val file = File(context.cacheDir, fileName)
            file.writeText(content, Charsets.UTF_8)
            val finalPath = copyToDownloadsOrCache(context, file, fileName)
            ExportResult(success = true, filePath = finalPath)
        } catch (e: Exception) {
            ExportResult(success = false, error = e.message)
        }
    }

    private fun copyToDownloadsOrCache(context: Context, cacheFile: File, fileName: String): String {
        return try {
            // Try to save to Downloads
            val downloadsDir = Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS
            )
            val downloadsFile = File(downloadsDir, "SmsCollector/$fileName")
            downloadsFile.parentFile?.mkdirs()
            cacheFile.copyTo(downloadsFile, overwrite = true)
            downloadsFile.absolutePath
        } catch (e: Exception) {
            // Fall back to cache
            cacheFile.absolutePath
        }
    }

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
}