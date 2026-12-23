package com.styleuikit.liquidglass.kit

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.result.ActivityResultCaller
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts

/**
 * Lets the user pick a file through the system document picker: no storage permission, and the app
 * only ever sees the one file chosen.
 *
 * Create it as a field of the Activity or Fragment (it registers for a result, which Android only
 * allows before the screen is started), then call [launch]:
 * ```
 * private val filePicker = GlassFilePicker(this) { uri -> show(GlassFilePicker.describe(this, uri)) }
 * ...
 * filePicker.launch("application/pdf", "image/ *")
 * ```
 */
class GlassFilePicker(caller: ActivityResultCaller, private val onPicked: (Uri) -> Unit) {

    /** What the picker returned, for display: name, size in bytes (-1 if unknown), MIME type. */
    data class FileInfo(val name: String, val size: Long, val mimeType: String?)

    private val launcher: ActivityResultLauncher<Array<String>> =
        caller.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) onPicked(uri)
        }

    /** Opens the picker filtered to [mimeTypes]; with none, any file. */
    fun launch(vararg mimeTypes: String) {
        launcher.launch(if (mimeTypes.isEmpty()) arrayOf("*/*") else arrayOf(*mimeTypes))
    }

    companion object {
        @JvmStatic
        fun describe(context: Context, uri: Uri): FileInfo {
            var name = uri.lastPathSegment ?: "file"
            var size = -1L
            context.contentResolver.query(
                uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val n = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val s = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (n >= 0 && !cursor.isNull(n)) name = cursor.getString(n)
                    if (s >= 0 && !cursor.isNull(s)) size = cursor.getLong(s)
                }
            }
            return FileInfo(name, size, context.contentResolver.getType(uri))
        }
    }
}
