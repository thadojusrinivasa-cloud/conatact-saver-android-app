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
        var result = template.replace("{name}", contactName, ignoreCase = true)
            .replace("{greeting}", greeting, ignoreCase = true)

        val spintaxRegex = Regex("\\{([^{}]+)\\}")
        while (spintaxRegex.containsMatchIn(result)) {
            result = spintaxRegex.replace(result) { matchResult ->
                val options = matchResult.groupValues[1].split("|")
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
                val clean = number.replace(Regex("[^0-9+]"), "")
                if (clean.length in 10..15) {
                    contactList.add(Pair(name, clean))
                }
            }
        }
        return contactList.distinctBy { it.second }
    }

    fun bulkSaveToPhone(context: Context, numbers: List<Pair<String, String>>, customGroupPrefix: String = "WA_Member"): Int {
        val resolver: ContentResolver = context.contentResolver
        val operations = ArrayList<ContentProviderOperation>()
        var savedCount = 0

        numbers.forEachIndexed { index, pair ->
            val rawContactIndex = operations.size
            val contactName = if (pair.first.isBlank() || pair.first.startsWith("Contact") || pair.first.startsWith("Extracted")) {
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
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, contactName)
                    .build()
            )

            operations.add(
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, rawContactIndex)
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, pair.second)
                    .withValue(ContactsContract.CommonDataKinds.Phone.TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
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
                            val clean = rawTel.replace(Regex("[^0-9+]"), "")
                            if (clean.length in 10..15) {
                                imported.add(Pair(currentFn, clean))
                            }
                        } else if (trimmed.contains(",") && !trimmed.startsWith("Name,", ignoreCase = true)) {
                            val parts = trimmed.split(",")
                            val n = parts.getOrNull(0)?.replace(""", "")?.trim() ?: "Imported"
                            val p = parts.getOrNull(1)?.replace(Regex("[^0-9+]"), "") ?: ""
                            if (p.length in 10..15) {
                                imported.add(Pair(n, p))
                            }
                        } else if (trimmed.isNotEmpty()) {
                            val clean = trimmed.replace(Regex("[^0-9+]"), "")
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

    fun saveExcelCSVToDownloads(context: Context, baseName: String, contacts: List<Pair<String, String>>): String? {
        val fileName = "${baseName.replace(Regex("[^a-zA-Z0-9_-]"), "_")}_Excel.csv"
        val content = StringBuilder("\uFEFFName,Phone Number\n")
        contacts.forEach { (name, number) ->
            content.append("\"$name\",\"$number\"\n")
        }
        return writeToDownloads(context, fileName, "text/csv", content.toString().toByteArray())
    }

    fun saveVCFToDownloads(context: Context, baseName: String, contacts: List<Pair<String, String>>): String? {
        val fileName = "${baseName.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.vcf"
        val content = StringBuilder()
        contacts.forEach { (name, number) ->
            content.append("BEGIN:VCARD\n")
            content.append("VERSION:3.0\n")
            content.append("FN:$name\n")
            content.append("TEL;TYPE=CELL:$number\n")
            content.append("END:VCARD\n")
        }
        return writeToDownloads(context, fileName, "text/x-vcard", content.toString().toByteArray())
    }

    private fun writeToDownloads(context: Context, fileName: String, mimeType: String, bytes: ByteArray): String? {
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