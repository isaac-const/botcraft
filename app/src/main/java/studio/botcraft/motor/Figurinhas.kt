package studio.botcraft.motor

import android.graphics.*
import java.io.File
import kotlin.math.max

/** Converte as imagens que o Node deixa em work/in para WebP 512x512 em work/out. */
class Figurinhas(private val dir: File) : Thread("figurinhas") {
    @Volatile var parar = false
    override fun run() {
        File(dir, "in").mkdirs(); File(dir, "out").mkdirs()
        while (!parar) {
            File(dir, "in").listFiles()?.forEach { f ->
                try { converter(f) } catch (_: Throwable) {}
                f.delete()
            }
            sleep(200)
        }
    }
    private fun converter(f: File) {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, o)
        val s = max(1, max(o.outWidth, o.outHeight) / 1024)
        val src = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s }) ?: return
        val out = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val k = 512f / max(src.width, src.height)
        val w = src.width * k; val h = src.height * k
        c.drawBitmap(src, null, RectF((512 - w) / 2, (512 - h) / 2, (512 + w) / 2, (512 + h) / 2), Paint(Paint.FILTER_BITMAP_FLAG))
        val dest = File(dir, "out/" + f.nameWithoutExtension + ".webp")
        val tmp = File(dir, "out/" + f.nameWithoutExtension + ".tmp")
        tmp.outputStream().use { out.compress(Bitmap.CompressFormat.WEBP_LOSSY, 80, it) }
        tmp.renameTo(dest)
    }
}
