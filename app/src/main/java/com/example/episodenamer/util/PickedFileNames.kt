package com.example.episodenamer.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns

/** فقط «نام» فایل انتخاب‌شده را می‌خواند؛ محتوای فایل هیچ‌وقت باز نمی‌شود. */
object PickedFileNames {

    fun displayName(context: Context, uri: Uri): String? {
        val fromProvider = runCatching {
            context.contentResolver
                .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
                }
        }.getOrNull()
        return fromProvider ?: uri.lastPathSegment
    }
}
