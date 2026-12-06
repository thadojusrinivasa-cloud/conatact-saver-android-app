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
import java.io.OutputStream

object ContactHelper {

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
                val name = if (nameIndex != -1) it.getString(nameIndex) ?: "Unknown" else "Unknown"
                val number = if (numberIndex != -1) it.getString(numberIndex) ?: "" else ""
                val clean = number.replace(Regex("[^0-9+]"), "")
                if (clean.length in 10..15) {
                    contactList.add(Pair(name, clean))
                }
            }
        }
        return contactList.distinctBy { it.second }
    }

    fun bulkSaveToPhone(context: Context, numbers: List<String>, prefix: String = "WA_Extracted"): Int {
        val resolver: ContentResolver = context.contentResolver
        val operations = ArrayList<ContentProviderOperation>()
        var savedCount = 0

        numbers.forEachIndexed { index, number ->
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
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, "$prefix ${index + 1}")
                    .build()
            )

            operations.add(
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, rawContactIndex)
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, number)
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

    fun saveCSVToDownloads(context: Context, fileName: String, contacts: List<Pair<String, String>>): Uri? {
        val content = StringBuilder("Name,Phone Number\n")
        contacts.forEach { (name, number) ->
            content.append("\"$name\",\"$number\"\n")
        }
        return writeToDownloads(context, fileName, "text/csv", content.toString().toByteArray())
    }

    fun saveVCFToDownloads(context: Context, fileName: String, contacts: List<Pair<String, String>>): Uri? {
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

    private fun writeToDownloads(context: Context, fileName: String, mimeType: String, bytes: ByteArray): Uri? {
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
        }
        return uri
    }
}