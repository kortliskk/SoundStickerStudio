package com.kortliskk.soundstickerstudio

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var archiveList: LinearLayout
    private val archiveDir by lazy { File(filesDir, "archive").apply { mkdirs() } }
    private val imageRequest = 101
    private val mediaRequest = 102

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 22, 18, 18)
            setBackgroundColor(0xFF11131B.toInt())
        }
        root.addView(TextView(this).apply {
            text = "Sesli Sticker Studio"
            textSize = 26f
            setTextColor(0xFFFFFFFF.toInt())
        })
        root.addView(TextView(this).apply {
            text = "Görsel oluştur • Arşivle • WhatsApp'a ekle"
            textSize = 14f
            setTextColor(0xFFBEC4D5.toInt())
            setPadding(0, 6, 0, 16)
        })
        root.addView(button("Fotoğraf seç ve çıkartma oluştur") { pick(imageRequest, "image/*") })
        root.addView(button("Video / ses dosyasını paylaş") { pick(mediaRequest, "*/*") })
        root.addView(button("WhatsApp'a çıkartma paketi ekle") { addPack() })
        status = TextView(this).apply {
            setTextColor(0xFFBEC4D5.toInt())
            textSize = 13f
            setPadding(0, 16, 0, 8)
        }
        root.addView(status)
        val scroll = ScrollView(this)
        archiveList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(archiveList)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        refreshArchive()
    }

    private fun button(label: String, click: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { click() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 7 }
    }

    private fun pick(request: Int, type: String) {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            this.type = type
            if (request == mediaRequest) putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("video/*", "audio/*"))
        }
        startActivityForResult(intent, request)
    }

    @Deprecated("Compatibility callback for Android document picker")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        when (requestCode) {
            imageRequest -> createSticker(uri)
            mediaRequest -> shareMedia(uri)
        }
    }

    private fun createSticker(uri: Uri) {
        try {
            val source = contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it) }
                ?: error("Görsel okunamadı.")
            val square = squareBitmap(source, 512)
            val file = File(archiveDir, "sticker_${System.currentTimeMillis()}.webp")
            var quality = 90
            var bytes: ByteArray
            do {
                val out = java.io.ByteArrayOutputStream()
                square.compress(Bitmap.CompressFormat.WEBP, quality, out)
                bytes = out.toByteArray()
                quality -= 6
            } while (bytes.size > 100 * 1024 && quality >= 36)
            source.recycle()
            square.recycle()
            if (bytes.size > 100 * 1024) error("Görsel 100 KB sınırına sığmadı. Daha sade bir görsel dene.")
            FileOutputStream(file).use { it.write(bytes) }
            refreshArchive()
            toast("Çıkartma arşive eklendi.")
        } catch (e: Exception) {
            toast("Oluşturulamadı: ${e.message}")
        }
    }

    private fun squareBitmap(source: Bitmap, size: Int): Bitmap {
        val result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val scale = maxOf(size.toFloat() / source.width, size.toFloat() / source.height)
        val w = (source.width * scale).toInt()
        val h = (source.height * scale).toInt()
        val left = (size - w) / 2
        val top = (size - h) / 2
        Canvas(result).drawBitmap(source, null, Rect(left, top, left + w, top + h),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        return result
    }

    private fun shareMedia(uri: Uri) {
        val mime = contentResolver.getType(uri) ?: "*/*"
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(send, "Medya paylaş"))
    }

    private fun addPack() {
        val stickers = archiveDir.listFiles()?.filter { it.extension.equals("webp", true) }?.sortedBy { it.name } ?: emptyList()
        if (stickers.size < 3) {
            toast("Paket için en az 3 statik çıkartma gerekiyor. Şu an: ${stickers.size}")
            return
        }
        if (stickers.size > 30) {
            toast("WhatsApp paketine en fazla 30 çıkartma eklenebilir. Arşivinden 30 veya daha azını tut.")
            return
        }
        try {
            val bitmap = BitmapFactory.decodeFile(stickers.first().absolutePath) ?: error("Paket simgesi hazırlanamadı.")
            val tray = Bitmap.createScaledBitmap(bitmap, 96, 96, true)
            FileOutputStream(File(filesDir, "tray.png")).use { tray.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
            tray.recycle()
            val intent = Intent("com.whatsapp.intent.action.ENABLE_STICKER_PACK").apply {
                putExtra("sticker_pack_id", StickerProvider.PACK_ID)
                putExtra("sticker_pack_authority", BuildConfig.STICKER_AUTHORITY)
                putExtra("sticker_pack_name", "Sesli Sticker Studio")
            }
            if (intent.resolveActivity(packageManager) == null) {
                toast("WhatsApp bulunamadı.")
            } else startActivity(intent)
        } catch (e: Exception) {
            toast("Paket hazırlanamadı: ${e.message}")
        }
    }

    private fun refreshArchive() {
        archiveList.removeAllViews()
        val items = archiveDir.listFiles()?.filter { it.extension.equals("webp", true) }?.sortedByDescending { it.lastModified() } ?: emptyList()
        status.text = "Arşiv: ${items.size} çıkartma • WhatsApp paketi: 3–30 çıkartma"
        if (items.isEmpty()) archiveList.addView(TextView(this).apply {
            text = "Henüz çıkartma yok. Fotoğraf seçerek başla."
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(6, 18, 6, 18)
        })
        items.forEach { file ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(3, 7, 3, 7)
            }
            row.addView(ImageView(this).apply {
                setImageURI(Uri.fromFile(file))
                scaleType = ImageView.ScaleType.CENTER_CROP
            }, LinearLayout.LayoutParams(68, 68))
            row.addView(TextView(this).apply {
                text = "${file.name}\n${file.length() / 1024} KB"
                setTextColor(0xFFFFFFFF.toInt())
                setPadding(10, 0, 0, 0)
            }, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(Button(this).apply {
                text = "Sil"
                setOnClickListener { file.delete(); refreshArchive() }
            })
            archiveList.addView(row)
        }
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}
