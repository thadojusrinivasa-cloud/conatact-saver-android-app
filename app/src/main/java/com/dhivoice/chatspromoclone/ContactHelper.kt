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
                        ContactsContract.Data.DATA2,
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
                            val n = parts.getOrNull(0)?.filter { ch -> ch != '"' }?.trim() ?: "Imported"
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
        val quoteChar = '"'
        val lineBreak = '\n'
        val crChar = '\r'
        val sb = StringBuilder()
        sb.append("Name,Phone Number").append(lineBreak)
        for (entry in contacts) {
            val cleanName = entry.first.filter { ch -> ch != quoteChar && ch != crChar && ch != lineBreak }.trim()
            val cleanNum = entry.second.filter { ch -> ch != quoteChar && ch != crChar && ch != lineBreak }.trim()
            sb.append(quoteChar).append(cleanName).append(quoteChar)
                .append(',')
                .append(quoteChar).append(cleanNum).append(quoteChar)
                .append(lineBreak)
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
        val lineBreak = '\n'
        val crChar = '\r'
        val sb = StringBuilder()
        for (entry in contacts) {
            val cleanName = entry.first.filter { ch -> ch != crChar && ch != lineBreak }.trim()
            val cleanNum = entry.second.filter { ch -> ch != crChar && ch != lineBreak }.trim()
            sb.append("BEGIN:VCARD").append(lineBreak)
            sb.append("VERSION:3.0").append(lineBreak)
            sb.append("FN:").append(cleanName).append(lineBreak)
            sb.append("TEL;TYPE=CELL:").append(cleanNum).append(lineBreak)
            sb.append("END:VCARD").append(lineBreak)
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

data class BulkSaveOutcome(
    val newlySavedCount: Int,
    val duplicateSkippedCount: Int,
    val duplicateNumbers: List<String>,
    val appliedLabel: String
)

fun ContactHelper.normalizePhoneDigits(rawNumber: String): String {
    val digitsOnly = rawNumber.filter { ch -> ch.isDigit() }
    return if (digitsOnly.length > 10) digitsOnly.takeLast(10) else digitsOnly
}

fun ContactHelper.formatSeriesName(seriesName: String, startFrom: Int, index: Int): String {
    val prefix = seriesName.trim().ifBlank { "contact" }
    val safeStart = if (startFrom < 1) 1 else startFrom
    return "$prefix ${safeStart + index}"
}

fun ContactHelper.formatLabeledContactName(
    groupLabel: String,
    seriesName: String,
    startFrom: Int,
    index: Int
): String {
    val serialLabel = formatSeriesName(seriesName, startFrom, index)
    val cleanLabel = groupLabel.trim()
    return if (cleanLabel.isNotEmpty()) "$cleanLabel - $serialLabel" else serialLabel
}

fun ContactHelper.getExistingPhoneNumberKeys(context: Context): Set<String> {
    val existingKeys = mutableSetOf<String>()
    val resolver: ContentResolver = context.contentResolver
    val cursor = resolver.query(
        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
        arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
        null,
        null,
        null
    )
    cursor?.use {
        val numIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
        while (it.moveToNext()) {
            val raw = if (numIdx != -1) it.getString(numIdx) ?: "" else ""
            val key = normalizePhoneDigits(raw)
            if (key.length >= 10) {
                existingKeys.add(key)
            }
        }
    }
    return existingKeys
}

private fun ensureContactGroup(resolver: ContentResolver, groupTitle: String): Long? {
    val cleanTitle = groupTitle.trim()
    if (cleanTitle.isEmpty()) return null
    return try {
        resolver.query(
            ContactsContract.Groups.CONTENT_URI,
            arrayOf(ContactsContract.Groups._ID),
            "${ContactsContract.Groups.TITLE} = ? AND ${ContactsContract.Groups.DELETED} != 1",
            arrayOf(cleanTitle),
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idIdx = cursor.getColumnIndex(ContactsContract.Groups._ID)
                if (idIdx != -1) return@use cursor.getLong(idIdx)
            }
            null
        } ?: run {
            val values = ContentValues().apply {
                put(ContactsContract.Groups.TITLE, cleanTitle)
                put(ContactsContract.Groups.GROUP_VISIBLE, 1)
            }
            resolver.insert(ContactsContract.Groups.CONTENT_URI, values)?.lastPathSegment?.toLongOrNull()
        }
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

fun ContactHelper.bulkSaveUniqueToPhone(
    context: Context,
    contacts: List<Pair<String, String>>,
    seriesName: String = "contact",
    startFrom: Int = 1,
    groupLabel: String = ""
): BulkSaveOutcome {
    val resolver: ContentResolver = context.contentResolver
    val existingKeys = getExistingPhoneNumberKeys(context)
    val seenInBatch = mutableSetOf<String>()
    val duplicateNumbers = mutableListOf<String>()
    val operations = ArrayList<ContentProviderOperation>()
    var savedCount = 0

    val effectiveLabel = groupLabel.trim().ifBlank { seriesName.trim().ifBlank { "WA_Group" } }
    val groupRowId = ensureContactGroup(resolver, effectiveLabel)

    contacts.forEachIndexed { _, pair ->
        val cleanNum = pair.second.filter { ch -> ch.isDigit() || ch == '+' }.trim()
        val key = normalizePhoneDigits(cleanNum)
        if (key.length < 10) return@forEachIndexed

        if (existingKeys.contains(key) || seenInBatch.contains(key)) {
            duplicateNumbers.add(cleanNum)
            return@forEachIndexed
        }

        seenInBatch.add(key)
        val displayLabelName = formatLabeledContactName(groupLabel, seriesName, startFrom, savedCount)
        val rawContactIndex = operations.size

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
                .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, displayLabelName)
                .build()
        )

        operations.add(
            ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, rawContactIndex)
                .withValue(
                    ContactsContract.Data.MIMETYPE,
                    ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
                )
                .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, cleanNum)
                .withValue(
                    ContactsContract.Data.DATA2,
                    ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                )
                .build()
        )

        operations.add(
            ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, rawContactIndex)
                .withValue(
                    ContactsContract.Data.MIMETYPE,
                    ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE
                )
                .withValue(ContactsContract.CommonDataKinds.Note.NOTE, "Group/Label: $effectiveLabel")
                .build()
        )

        if (groupRowId != null) {
            operations.add(
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, rawContactIndex)
                    .withValue(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.GroupMembership.CONTENT_ITEM_TYPE
                    )
                    .withValue(ContactsContract.CommonDataKinds.GroupMembership.GROUP_ROW_ID, groupRowId)
                    .build()
            )
        }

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

    return BulkSaveOutcome(
        newlySavedCount = savedCount,
        duplicateSkippedCount = duplicateNumbers.size,
        duplicateNumbers = duplicateNumbers,
        appliedLabel = effectiveLabel
    )
}