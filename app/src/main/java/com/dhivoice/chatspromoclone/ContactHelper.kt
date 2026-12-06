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

        val spintaxPattern = Regex("\\{([^{}]+)\\}")
        while (spintaxPattern.containsMatchIn(result)) {
            result = spintaxPattern.replace(result) { match ->
                val options = match.groupValues[1].split("|")
                if (options.isNotEmpty()) options[Random.nextInt(options.size)].trim() else ""
            }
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
                            val n = parts.getOrNull(0)?.replace(""", "")?.trim() ?: "Imported"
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

    private fun sanitizeFileBase(baseName: String): String {
        val cleaned = baseName.map { ch ->
            if (ch.isLetterOrDigit() || ch == '_' || ch == '-') ch else '_'
        }.joinToString("")
        return if (cleaned.isBlank()) "Contacts_Export" else cleaned
    }

    fun saveExcelCSVToDownloads(
        context: Context,
        baseName: String,
        contacts: List<Pair<String, String>>
    ): String {
        val safeBase = sanitizeFileBase(baseName)
        val fileName = "${safeBase}_Excel.csv"
        val quote = """
        val nl = "
"
        val bom = "﻿"
        val sb = StringBuilder()
        sb.append("${bom}Name,Phone Number$nl")
        for (item in contacts) {
            val cName = item.first.replace(quote, "").replace("", "").replace(nl, " ").trim()
            val cNum = item.second.replace(quote, "").replace("", "").replace(nl, "").trim()
            sb.append("$quote$cName$quote,$quote$cNum$quote$nl")
        }
        return writeToDownloads(context, fileName, "text/csv", sb.toString().toByteArray(Charsets.UTF_8)) ?: ""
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
        val safeBase = sanitizeFileBase(baseName)
        val fileName = "$safeBase.vcf"
        val nl = "
"
        val sb = StringBuilder()
        for (item in contacts) {
            val cName = item.first.replace("", "").replace(nl, " ").trim()
            val cNum = item.second.replace("", "").replace(nl, "").trim()
            sb.append("BEGIN:VCARD$nl")
            sb.append("VERSION:3.0$nl")
            sb.append("FN:$cName$nl")
            sb.append("TEL;TYPE=CELL:$cNum$nl")
            sb.append("END:VCARD$nl")
        }
        return writeToDownloads(context, fileName, "text/x-vcard", sb.toString().toByteArray(Charsets.UTF_8)) ?: ""
    }

    private fun writeToDownloads(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): String? {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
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
            return "/storage/emulated/0/Download/$fileName"
        }
        return null
    }
}