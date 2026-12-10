package studio.botcraft.motor

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File
import java.nio.ByteBuffer

/** !dl do Reddit: o vídeo e o áudio vêm em arquivos separados; junta os dois num MP4 só, sem recodificar. */
object Juntar {
    /** Lê work/in/<id>.mux (duas linhas: caminho do vídeo e do áudio) e deixa work/out/<id>.mp4, ou <id>.err. */
    fun processar(dir: File, f: File) {
        val id = f.nameWithoutExtension; val out = File(dir, "out")
        val linhas = runCatching { f.readLines() }.getOrDefault(emptyList())
        f.delete()
        try {
            val v = File(linhas[0]); val a = File(linhas[1])
            val tmp = File(out, "$id.mp4.tmp")
            juntar(v, a, tmp)
            tmp.renameTo(File(out, "$id.mp4"))
        } catch (t: Throwable) {
            File(out, "$id.err.tmp").apply { writeText((t.message ?: t.javaClass.simpleName).take(120)); renameTo(File(out, "$id.err")) }
        }
    }

    private fun juntar(v: File, a: File, saida: File) {
        val ev = MediaExtractor().apply { setDataSource(v.path) }
        val ea = MediaExtractor().apply { setDataSource(a.path) }
        val mux = MediaMuxer(saida.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        try {
            val iv = faixa(ev, "video/"); val ia = faixa(ea, "audio/")
            ev.selectTrack(iv); ea.selectTrack(ia)
            val fv = ev.getTrackFormat(iv)
            if (fv.containsKey(MediaFormat.KEY_ROTATION)) mux.setOrientationHint(fv.getInteger(MediaFormat.KEY_ROTATION))
            val tv = mux.addTrack(fv); val ta = mux.addTrack(ea.getTrackFormat(ia))
            mux.start()
            copiar(ev, mux, tv); copiar(ea, mux, ta)
            mux.stop()
        } finally { runCatching { mux.release() }; ev.release(); ea.release() }
    }

    private fun faixa(e: MediaExtractor, tipo: String): Int =
        (0 until e.trackCount).firstOrNull { e.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith(tipo) == true }
            ?: throw IllegalStateException("sem faixa $tipo")

    private fun copiar(e: MediaExtractor, mux: MediaMuxer, faixa: Int) {
        val buf = ByteBuffer.allocate(2 * 1024 * 1024); val info = MediaCodec.BufferInfo()
        while (true) {
            buf.clear(); val n = e.readSampleData(buf, 0); if (n < 0) break
            info.set(0, n, e.sampleTime, if (e.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0)
            mux.writeSampleData(faixa, buf, info); e.advance()
        }
    }
}
