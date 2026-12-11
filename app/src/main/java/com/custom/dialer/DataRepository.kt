package com.custom.dialer

import android.content.Context
import android.provider.CallLog
import android.provider.ContactsContract

data class CallLogEntry(
    val id: String,
    val name: String?,
    val number: String,
    val type: Int,
    val date: Long,
    val duration: Long
)

data class ContactEntry(
    val id: String,
    val name: String,
    val number: String
)

object DataRepository {

    fun loadCallLogs(context: Context): List<CallLogEntry> {
        val list = mutableListOf<CallLogEntry>()
        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.NUMBER,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION
        )
        try {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                "${CallLog.Calls.DATE} DESC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(CallLog.Calls._ID)
                val nameIdx = cursor.getColumnIndex(CallLog.Calls.CACHED_NAME)
                val numIdx = cursor.getColumnIndex(CallLog.Calls.NUMBER)
                val typeIdx = cursor.getColumnIndex(CallLog.Calls.TYPE)
                val dateIdx = cursor.getColumnIndex(CallLog.Calls.DATE)
                val durIdx = cursor.getColumnIndex(CallLog.Calls.DURATION)

                var count = 0
                while (cursor.moveToNext() && count < 120) {
                    list.add(
                        CallLogEntry(
                            id = cursor.getString(idIdx) ?: count.toString(),
                            name = cursor.getString(nameIdx),
                            number = cursor.getString(numIdx) ?: "Unknown",
                            type = cursor.getInt(typeIdx),
                            date = cursor.getLong(dateIdx),
                            duration = cursor.getLong(durIdx)
                        )
                    )
                    count++
                }
            }
        } catch (_: SecurityException) {
        }
        return list
    }

    fun loadContacts(context: Context): List<ContactEntry> {
        val list = mutableListOf<ContactEntry>()
        val seenNumbers = mutableSetOf<String>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)

                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameIdx) ?: continue
                    val rawNum = cursor.getString(numIdx) ?: continue
                    val normalized = rawNum.replace(" ", "").replace("-", "")
                    if (seenNumbers.add("$name:$normalized")) {
                        list.add(
                            ContactEntry(
                                id = cursor.getString(idIdx) ?: normalized,
                                name = name,
                                number = rawNum
                            )
                        )
                    }
                }
            }
        } catch (_: SecurityException) {
        }
        return list
    }

    fun resolveContactName(context: Context, phoneNumber: String): String? {
        if (phoneNumber.isBlank()) return null
        val uri = ContactsContract.PhoneLookup.CONTENT_FILTER_URI.buildUpon()
            .appendPath(phoneNumber)
            .build()
        try {
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    return cursor.getString(0)
                }
            }
        } catch (_: Exception) {
        }
        return null
    }
}
