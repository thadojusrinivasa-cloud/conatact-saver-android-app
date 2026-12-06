package com.example.chatspromoclone.util

import android.content.Context
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExportManager {

    private fun resolveExportDirectory(context: Context): File {
        val externalDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
        val targetDir = externalDir ?: context.filesDir
        if (!targetDir.exists()) {
            targetDir.mkdirs()
        }
        return targetDir
    }

    private fun buildTimestamp(): String {
        val formatter = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
        return formatter.format(Date())
    }

    /**
     * Exports extracted phone numbers into a standard CSV file on Dispatchers.IO.
     */
    suspend fun exportToCsv(
        context: Context,
        numbers: Collection<String>
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val sortedNumbers = numbers.distinct().sorted()
            val exportDir = resolveExportDirectory(context)
            val csvFile = File(exportDir, "chatspromo_contacts_${buildTimestamp()}.csv")

            csvFile.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write("Name,Phone Number\n")
                sortedNumbers.forEachIndexed { index, phoneNumber ->
                    val contactName = "Contact ${index + 1}"
                    writer.write("\"$contactName\",\"$phoneNumber\"\n")
                }
            }
            csvFile
        }
    }

    /**
     * Exports extracted phone numbers into a vCard 3.0 (.vcf) file with placeholder names
     * (Contact 1, Contact 2, ...) on Dispatchers.IO.
     */
    suspend fun exportToVcf(
        context: Context,
        numbers: Collection<String>
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val sortedNumbers = numbers.distinct().sorted()
            val exportDir = resolveExportDirectory(context)
            val vcfFile = File(exportDir, "chatspromo_contacts_${buildTimestamp()}.vcf")

            vcfFile.bufferedWriter(Charsets.UTF_8).use { writer ->
                sortedNumbers.forEachIndexed { index, phoneNumber ->
                    val contactNumber = index + 1
                    writer.write("BEGIN:VCARD\r\n")
                    writer.write("VERSION:3.0\r\n")
                    writer.write("N:$contactNumber;Contact;;;\r\n")
                    writer.write("FN:Contact $contactNumber\r\n")
                    writer.write("TEL;TYPE=CELL:$phoneNumber\r\n")
                    writer.write("END:VCARD\r\n")
                }
            }
            vcfFile
        }
    }
}
