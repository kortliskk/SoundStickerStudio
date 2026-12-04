package com.kortliskk.soundstickerstudio

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileNotFoundException

class StickerProvider : ContentProvider() {
    companion object {
        const val PACK_ID = "sound_studio_pack"
        private const val META = "metadata"
        private const val STICKERS = "stickers"
        private const val ASSET = "stickers_asset"
    }

    private fun archive(): List<File> =
        File(requireNotNull(context).filesDir, "archive").listFiles()
            ?.filter { it.isFile && it.extension.equals("webp", true) }
            ?.sortedBy { it.name }?.take(30) ?: emptyList()

    override fun onCreate() = true

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?,
                       selectionArgs: Array<out String>?, sortOrder: String?): Cursor {
        val p = uri.pathSegments
        val metaColumns = arrayOf("sticker_pack_identifier", "sticker_pack_name",
            "sticker_pack_publisher", "sticker_pack_icon", "android_play_store_link",
            "ios_app_store_link", "sticker_pack_publisher_email", "sticker_pack_publisher_website",
            "sticker_pack_privacy_policy_website", "sticker_pack_license_agreement_website",
            "image_data_version", "whatsapp_will_not_cache_stickers", "animated_sticker_pack")
        return when {
            p.size == 1 && p[0] == META -> MatrixCursor(metaColumns).apply {
                if (archive().size >= 3) addRow(metaRow())
            }
            p.size == 2 && p[0] == META -> MatrixCursor(metaColumns).apply {
                if (p[1] == PACK_ID && archive().size >= 3) addRow(metaRow())
            }
            p.size == 2 && p[0] == STICKERS -> MatrixCursor(arrayOf(
                "sticker_file_name", "sticker_emoji", "sticker_accessibility_text")).apply {
                if (p[1] == PACK_ID) archive().forEach { addRow(arrayOf(it.name, "🙂", "Sticker")) }
            }
            else -> throw IllegalArgumentException("Unknown URI: $uri")
        }
    }

    private fun metaRow(): Array<Any?> = arrayOf(PACK_ID, "Sesli Sticker Studio",
        "Kortliskk", "tray.png", null, null, "kortliskk@gmail.com", null, null, null, "1", 0, 0)

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val p = uri.pathSegments
        if (p.size != 3 || p[0] != ASSET || p[1] != PACK_ID) throw FileNotFoundException(uri.toString())
        val file = if (p[2] == "tray.png") File(requireNotNull(context).filesDir, "tray.png")
            else archive().firstOrNull { it.name == p[2] }
        if (file == null || !file.exists()) throw FileNotFoundException(uri.toString())
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun getType(uri: Uri): String = when (uri.pathSegments.firstOrNull()) {
        META -> "vnd.android.cursor.dir/vnd.${BuildConfig.STICKER_AUTHORITY}.metadata"
        STICKERS -> "vnd.android.cursor.dir/vnd.${BuildConfig.STICKER_AUTHORITY}.stickers"
        ASSET -> if (uri.lastPathSegment == "tray.png") "image/png" else "image/webp"
        else -> "application/octet-stream"
    }

    override fun insert(uri: Uri, values: ContentValues?) = throw UnsupportedOperationException()
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = throw UnsupportedOperationException()
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = throw UnsupportedOperationException()
}
