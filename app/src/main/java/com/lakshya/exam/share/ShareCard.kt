package com.lakshya.exam.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.lakshya.exam.R
import java.io.File

/** A 1080x1920 story card: "47 days to JEE Main · 🔥 23". Made for Instagram/WhatsApp status. */
object ShareCard {
    fun share(ctx: Context, days: Long, exam: String, streak: Int, accent: Int) {
        val w = 1080
        val h = 1920
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), intArrayOf(0xFF0B0D1A.toInt(), 0xFF17142E.toInt(), accent), floatArrayOf(0f, 0.6f, 1.6f), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)
        val center = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; color = 0xFFFFFFFF.toInt() }
        center.typeface = Typeface.create("sans-serif-thin", Typeface.NORMAL)
        center.textSize = 460f
        c.drawText(days.toString(), w / 2f, 1000f, center)
        center.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        center.textSize = 64f
        center.color = 0xCCFFFFFF.toInt()
        c.drawText(ctx.getString(R.string.days_to, exam), w / 2f, 1130f, center)
        if (streak > 0) {
            center.textSize = 80f
            center.color = accent
            c.drawText("🔥 $streak", w / 2f, 1320f, center)
        }
        center.textSize = 40f
        center.color = 0x88FFFFFF.toInt()
        c.drawText("Lakshya", w / 2f, 1800f, center)

        val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
        val f = File(dir, "lakshya.png")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
        val send = Intent(Intent.ACTION_SEND)
            .setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_TEXT, ctx.getString(R.string.share_text, days, exam))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
