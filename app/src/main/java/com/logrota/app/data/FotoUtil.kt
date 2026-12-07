package com.logrota.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File

/** Prepara a foto da ocorrência: corrige a rotação, reduz para no máx. 1280 px e comprime em JPEG (≈150–400 KB). */
object FotoUtil {
    private const val LADO_MAX = 1280
    private const val ALVO_BYTES = 450_000

    /** Arquivo temporário para a câmera gravar a foto (FileProvider). */
    fun novoArquivoCamera(ctx: Context): Uri {
        val dir = File(ctx.cacheDir, "fotos").apply { mkdirs() }
        dir.listFiles()?.filter { it.lastModified() < System.currentTimeMillis() - 86_400_000 }?.forEach { it.delete() }
        val f = File(dir, "ocorrencia_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(ctx, ctx.packageName + ".fotos", f)
    }

    /** Foto de exemplo para os dados de demonstração (estrada, caminhão e fila), desenhada no próprio app. */
    fun fotoExemplo(): ByteArray {
        val w = 960; val h = 640
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        p.shader = android.graphics.LinearGradient(0f, 0f, 0f, h * 0.55f, 0xFF7DB9E8.toInt(), 0xFFD6ECFA.toInt(), android.graphics.Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h * 0.55f, p); p.shader = null
        p.color = 0xFF8DB36B.toInt(); c.drawRect(0f, h * 0.55f, w.toFloat(), h.toFloat(), p)
        p.color = 0xFF555B63.toInt()
        c.drawPath(android.graphics.Path().apply { moveTo(w * 0.42f, h * 0.55f); lineTo(w * 0.58f, h * 0.55f); lineTo(w * 0.98f, h.toFloat()); lineTo(w * 0.02f, h.toFloat()); close() }, p)
        p.color = 0xFFF2C94C.toInt(); p.strokeWidth = 8f
        for (i in 0..4) { val y = h * (0.6f + i * 0.08f); c.drawLine(w / 2f, y, w / 2f, y + h * 0.04f, p) }
        // fila de caminhões
        listOf(Triple(0.30f, 0.80f, 1.0f), Triple(0.40f, 0.66f, 0.7f), Triple(0.47f, 0.59f, 0.5f)).forEach { (x, y, e) ->
            val cw = 260f * e; val ch = 130f * e; val cx = w * x; val cy = h * y
            p.color = 0xFFF97316.toInt(); c.drawRect(cx, cy - ch, cx + cw * 0.7f, cy, p)
            p.color = 0xFF2563EB.toInt(); c.drawRect(cx + cw * 0.7f, cy - ch * 0.7f, cx + cw, cy, p)
            p.color = 0xFF111827.toInt(); c.drawCircle(cx + cw * 0.18f, cy, 22f * e, p); c.drawCircle(cx + cw * 0.85f, cy, 22f * e, p)
        }
        p.color = 0xCC000000.toInt(); c.drawRect(0f, h - 70f, w.toFloat(), h.toFloat(), p)
        p.color = android.graphics.Color.WHITE; p.textSize = 34f; p.typeface = android.graphics.Typeface.DEFAULT_BOLD
        c.drawText("Foto de exemplo · BR-153, trânsito parado", 24f, h - 24f, p)
        return ByteArrayOutputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 75, it); it.toByteArray() }
    }

    fun comprimir(ctx: Context, uri: Uri): ByteArray? = runCatching {
        val cr = ctx.contentResolver
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, limites) }
        if (limites.outWidth <= 0 || limites.outHeight <= 0) return null
        var amostra = 1
        while (maxOf(limites.outWidth, limites.outHeight) / (amostra * 2) >= LADO_MAX) amostra *= 2
        var bmp = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = amostra }) } ?: return null

        val rotacao = cr.openInputStream(uri)?.use {
            when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f; ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f; else -> 0f
            }
        } ?: 0f
        val escala = minOf(1f, LADO_MAX.toFloat() / maxOf(bmp.width, bmp.height))
        if (rotacao != 0f || escala < 1f) {
            val m = Matrix().apply { postScale(escala, escala); postRotate(rotacao) }
            bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
        }
        var q = 80
        var saida: ByteArray
        do {
            saida = ByteArrayOutputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, q, it); it.toByteArray() }
            q -= 10
        } while (saida.size > ALVO_BYTES && q >= 40)
        saida.takeIf { it.size <= FOTO_MAX_BYTES }
    }.getOrNull()
}
