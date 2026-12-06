package com.dhivoice.chatspromoclone

import android.content.ContentProviderOperation
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.ContactsContract
import android.provider.MediaStore
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import kotlin.random.Random

object ContactHelper {

    private val DQ: String = 34.toChar().toString()
    private val LF: String = 10.toChar().toString()
    private val CR: String = 13.toChar().toString()

    fun parseSpintaxAndPlaceholders(
        template: String,
        contactName: String = "Friend",
        greeting: String = "Namaskaram"
    ): String {
        var result = template
            .replace("{name}", contactName, ignoreCase = true)
            .replace("{greeting}", greeting, ignoreCase = true)

        val openBrace = '{'
        val closeBrace = '}'
        while (true) {
            val endIdx = result.indexOf(closeBrace)
            if (endIdx == -1) break
            val startIdx = result.lastIndexOf(openBrace, endIdx)
            if (startIdx == -1) break
            val inner = result.substring(startIdx + 1, endIdx)
            val options = inner.split("|")
            val chosen = if (options.isNotEmpty()) options[Random.nextInt(options.size)].trim() else ""
            result = result.removeRange(startIdx, endIdx + 1).replaceRange(startIdx, startIdx, chosen)
        }
        return result
    }

    fun readPhoneContacts(context: Context): List<Pair<String, String>> {
        val contactList = mutableListOf<Pair<String, String>>()
        val resolver: ContentResolver = context.contentResolver
        val cursor = resolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        )

        cursor?.use {
            val nameIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (it.moveToNext()) {
                val name = if (nameIndex != -1) it.getString(nameIndex) ?: "Contact" else "Contact"
                val number = if (numberIndex != -1) it.getString(numberIndex) ?: "" else ""
                val clean = number.filter { ch -> ch.isDigit() || ch == '+' }
                if (clean.length in 10..15) {
                    contactList.add(Pair(name, clean))
                }
            }
        }
        return contactList.distinctBy { it.second }
    }

    fun bulkSaveToPhone(
        context: Context,
        contacts: List<Pair<String, String>>,
        customGroupPrefix: String = "WA_Member"
    ): Int {
        val resolver: ContentResolver = context.contentResolver
        val operations = ArrayList<ContentProviderOperation>()
        var savedCount = 0

        contacts.forEachIndexed { index, pair ->
            val rawContactIndex = operations.size
            val contactName = if (
                pair.first.isBlank() ||
                pair.first.startsWith("Contact") ||
                pair.first.startsWith("Extracted")
            ) {
                "$customGroupPrefix ${index + 1}"
            } else {
                pair.first
            }

            operations.add(
                ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                    .build()
            )

            operations.add(
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, rawContactIndex)
                    .withValue(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE
                    )
                    .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, contactName)
                    .build()
            )

            operations.add(
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, rawContactIndex)
                    .withValue(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
                    )
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, pair.second)
                    .withValue(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
                    )
                    .withValue(
                        ContactsContract.CommonDataKinds.Phone.TYPE,
                        ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                    )
                    .build()
            )

            savedCount++

            if (operations.size >= 300) {
                try {
                    resolver.applyBatch(ContactsContract.AUTHORITY, operations)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                operations.clear()
            }
        }

        if (operations.isNotEmpty()) {
            try {
                resolver.applyBatch(ContactsContract.AUTHORITY, operations)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        return savedCount
    }

    fun importContactsFromUri(context: Context, uri: Uri): List<Pair<String, String>> {
        val imported = mutableListOf<Pair<String, String>>()
        try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                BufferedReader(InputStreamReader(inputStream)).use { reader ->
                    var line: String? = reader.readLine()
                    var currentFn = "Imported Contact"
                    while (line != null) {
                        val trimmed = line.trim()
                        if (trimmed.startsWith("FN:", ignoreCase = true)) {
                            currentFn = trimmed.substringAfter(":").trim()
                        } else if (trimmed.startsWith("TEL", ignoreCase = true)) {
                            val rawTel = trimmed.substringAfter(":").trim()
                            val clean = rawTel.filter { ch -> ch.isDigit() || ch == '+' }
                            if (clean.length in 10..15) {
                                imported.add(Pair(currentFn, clean))
                            }
                        } else if (trimmed.contains(",") && !trimmed.startsWith("Name,", ignoreCase = true)) {
                            val parts = trimmed.split(",")
                            val n = parts.getOrNull(0)?.replace(DQ, "")?.trim() ?: "Imported"
                            val p = parts.getOrNull(1)?.filter { ch -> ch.isDigit() || ch == '+' } ?: ""
                            if (p.length in 10..15) {
                                imported.add(Pair(n, p))
                            }
                        } else if (trimmed.isNotEmpty()) {
                            val clean = trimmed.filter { ch -> ch.isDigit() || ch == '+' }
                            if (clean.length in 10..15) {
                                imported.add(Pair("Imported_${imported.size + 1}", clean))
                            }
                        }
                        line = reader.readLine()
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return imported.distinctBy { it.second }
    }

    private fun cleanBaseName(rawName: String): String {
        val filtered = rawName.map { ch ->
            if (ch.isLetterOrDigit() || ch == '_' || ch == '-') ch else '_'
        }.joinToString("")
        return if (filtered.isBlank()) "Contacts_Export" else filtered
    }

    fun saveExcelCSVToDownloads(
        context: Context,
        baseName: String,
        contacts: List<Pair<String, String>>
    ): String {
        val safeName = cleanBaseName(baseName)
        val outFileName = "${safeName}_Excel.csv"
        val sb = StringBuilder()
        sb.append("Name,Phone Number").append(LF)
        for (entry in contacts) {
            val cleanName = entry.first.replace(DQ, "").replace(CR, "").replace(LF, " ").trim()
            val cleanNum = entry.second.replace(DQ, "").replace(CR, "").replace(LF, "").trim()
            sb.append(DQ).append(cleanName).append(DQ)
                .append(",")
                .append(DQ).append(cleanNum).append(DQ)
                .append(LF)
        }
        return writeFileToDownloads(context, outFileName, "text/csv", sb.toString().toByteArray(Charsets.UTF_8)) ?: ""
    }

    fun saveCSVToDownloads(
        context: Context,
        baseName: String,
        contacts: List<Pair<String, String>>
    ): String {
        return saveExcelCSVToDownloads(context, baseName, contacts)
    }

    fun saveVCFToDownloads(
        context: Context,
        baseName: String,
        contacts: List<Pair<String, String>>
    ): String {
        val safeName = cleanBaseName(baseName)
        val outFileName = "$safeName.vcf"
        val sb = StringBuilder()
        for (entry in contacts) {
            val cleanName = entry.first.replace(CR, "").replace(LF, " ").trim()
            val cleanNum = entry.second.replace(CR, "").replace(LF, "").trim()
            sb.append("BEGIN:VCARD").append(LF)
            sb.append("VERSION:3.0").append(LF)
            sb.append("FN:").append(cleanName).append(LF)
            sb.append("TEL;TYPE=CELL:").append(cleanNum).append(LF)
            sb.append("END:VCARD").append(LF)
        }
        return writeFileToDownloads(context, outFileName, "text/x-vcard", sb.toString().toByteArray(Charsets.UTF_8)) ?: ""
    }

    private fun writeFileToDownloads(
        context: Context,
        targetName: String,
        mimeType: String,
        bytes: ByteArray
    ): String? {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, targetName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
        }

        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        if (uri != null) {
            resolver.openOutputStream(uri)?.use { stream: OutputStream ->
                stream.write(bytes)
                stream.flush()
            }
            return "/storage/emulated/0/Download/$targetName"
        }
        return null
    }
}