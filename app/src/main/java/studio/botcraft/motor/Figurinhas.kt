package studio.botcraft.motor

import android.graphics.*
import java.io.File
import kotlin.math.max

/** Converte as imagens que o Node deixa em work/in para WebP 512x512 em work/out. */
class Figurinhas(private val dir: File) : Thread("figurinhas") {
    @Volatile var parar = false
    private val videos = java.util.concurrent.Executors.newSingleThreadExecutor { Thread(it, "video").apply { isDaemon = true } }
    override fun run() {
        File(dir, "in").mkdirs(); File(dir, "out").mkdirs()
        while (!parar) {
            File(dir, "in").listFiles()?.forEach { f ->
                if (f.extension == "part") return@forEach
                if (f.extension == "t") { // transcrição: demora (e pode baixar o modelo), então roda em outra thread
                    val mov = File(dir, "tmp/" + f.name); File(dir, "tmp").mkdirs(); f.renameTo(mov)
                    Thread({ Transcricao(dir).processar(mov) }, "transcricao").start(); return@forEach
                }
                if (f.extension == "mux") { val mov = File(dir, "tmp/" + f.name); File(dir, "tmp").mkdirs(); f.renameTo(mov); Thread({ Juntar.processar(dir, mov) }, "juntar").start(); return@forEach }
                if (f.extension == "rol") { Roleta(dir).processar(f); f.delete(); return@forEach }
                if (f.extension in setOf("sa", "fsa", "csa")) { // vídeo demora: fila própria, para não travar as figurinhas de imagem
                    val mov = File(dir, "tmp/" + f.name); File(dir, "tmp").mkdirs(); f.renameTo(mov)
                    videos.execute { try { VideoFigurinha(dir).processar(mov) } finally { mov.delete() } }; return@forEach
                }
                try { converter(f) } catch (_: Throwable) {}
                f.delete()
            }
            sleep(100)
        }
        videos.shutdownNow()
    }
    private fun converter(f: File) {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, o)
        val s = max(1, max(o.outWidth, o.outHeight) / 1024)
        val src = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s }) ?: return
        val modo = f.extension // s = mantém proporção, fs = amassa, cs = corta, midia = devolve PNG
        val nome = f.nameWithoutExtension
        if (modo == "midia") {
            val tmp = File(dir, "out/$nome.tmp")
            tmp.outputStream().use { src.compress(Bitmap.CompressFormat.PNG, 100, it) }
            tmp.renameTo(File(dir, "out/$nome.png")); return
        }
        val out = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        val c = Canvas(out); val pa = Paint(Paint.FILTER_BITMAP_FLAG)
        when (modo) {
            "fs" -> c.drawBitmap(src, null, RectF(0f, 0f, 512f, 512f), pa)
            "cs" -> { val l = minOf(src.width, src.height); val x = (src.width - l) / 2; val y = (src.height - l) / 2
                c.drawBitmap(src, Rect(x, y, x + l, y + l), RectF(0f, 0f, 512f, 512f), pa) }
            else -> { val k = 512f / max(src.width, src.height); val w = src.width * k; val h = src.height * k
                c.drawBitmap(src, null, RectF((512 - w) / 2, (512 - h) / 2, (512 + w) / 2, (512 + h) / 2), pa) }
        }
        val dest = File(dir, "out/$nome.webp")
        val tmp = File(dir, "out/$nome.tmp")
        tmp.outputStream().use { out.compress(Bitmap.CompressFormat.WEBP_LOSSY, 80, it) }
        tmp.renameTo(dest)
    }
}
