package studio.botcraft.motor

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteOrder

/** !t: transcreve um áudio no próprio celular com o Whisper (modelo small quantizado, baixado na primeira vez). */
class Transcricao(private val dir: File) {
    private val modelo = File(dir.parentFile, "whisper-small-q5_1.bin")

    init { File(dir.parentFile, "vosk-pt").takeIf { it.exists() }?.deleteRecursively() } // modelo antigo (Vosk), que errava muito

    fun processar(f: File) {
        val id = f.nameWithoutExtension; val out = File(dir, "out")
        try {
            val texto = transcrever(f)
            File(out, "$id.txt.tmp").apply { writeText(texto); renameTo(File(out, "$id.txt")) }
        } catch (t: Throwable) {
            File(out, "$id.err.tmp").apply { writeText((t.message ?: t.javaClass.simpleName).take(120)); renameTo(File(out, "$id.err")) }
        } finally { f.delete() }
    }

    private fun transcrever(f: File): String {
        val pcm = decodificar(f, 600_000) ?: throw IllegalStateException("sem áudio")
        val x = FloatArray(pcm.size) { pcm[it] / 32768f }
        baixarModelo()
        // Um modelo carregado por vez e solto no fim: ele ocupa uns 400 MB de memória enquanto trabalha.
        synchronized(trava) {
            val ini = System.currentTimeMillis()
            Whisper(modelo.path).use { w -> val t = w.transcrever(x, 4, idioma()).trim(); android.util.Log.i("botcraft-whisper", "${x.size / 16000} s de áudio em ${(System.currentTimeMillis() - ini) / 1000} s"); return t }
        }
    }

    /** Idioma do bot (cfg.json, escrito pelo app): o Whisper transcreve nesse idioma. */
    private fun idioma(): String = runCatching { org.json.JSONObject(File(dir, "cfg.json").readText()).optString("idioma", "pt") }.getOrDefault("pt").ifBlank { "pt" }

    @Synchronized private fun baixarModelo() {
        if (modelo.exists() && modelo.length() == TAMANHO) return
        modelo.delete()
        val parte = File(dir.parentFile, modelo.name + ".part")
        val c = URL(URL_MODELO).openConnection() as HttpURLConnection
        c.connectTimeout = 20_000; c.readTimeout = 30_000
        c.inputStream.use { i -> parte.outputStream().use { o -> i.copyTo(o) } }
        if (parte.length() != TAMANHO) { parte.delete(); throw IllegalStateException("o download do modelo de voz veio incompleto") }
        parte.renameTo(modelo)
    }

    /** PCM mono 16 kHz do começo do arquivo (até [maxMs]); null se não há trilha de áudio. */
    private fun decodificar(src: File, maxMs: Long): ShortArray? {
        val ex = MediaExtractor().apply { setDataSource(src.path) }
        val idx = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true } ?: run { ex.release(); return null }
        ex.selectTrack(idx)
        val fmt = ex.getTrackFormat(idx)
        val dec = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME)!!); dec.configure(fmt, null, null, 0); dec.start()
        val limiteUs = maxMs * 1000
        var saida = ShortArray(16000 * 30); var n = 0
        var taxa = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE); var canais = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        var entradaFim = false; var fim = false; val info = MediaCodec.BufferInfo()
        var acum = 0.0; var ultimo = 0f
        try {
            while (!fim) {
                if (!entradaFim) {
                    val i = dec.dequeueInputBuffer(10_000)
                    if (i >= 0) {
                        val b = dec.getInputBuffer(i)!!; val t = ex.readSampleData(b, 0)
                        if (t < 0 || ex.sampleTime > limiteUs) { entradaFim = true; dec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM) }
                        else { dec.queueInputBuffer(i, 0, t, ex.sampleTime, 0); ex.advance() }
                    }
                }
                val o = dec.dequeueOutputBuffer(info, 10_000)
                when {
                    o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> { val f = dec.outputFormat; taxa = f.getInteger(MediaFormat.KEY_SAMPLE_RATE); canais = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT) }
                    o >= 0 -> {
                        val b = dec.getOutputBuffer(o)!!.order(ByteOrder.nativeOrder()); b.position(info.offset); b.limit(info.offset + info.size)
                        val sh = b.asShortBuffer(); val quadros = sh.remaining() / canais; val passo = taxa / 16000.0
                        for (q in 0 until quadros) {
                            var soma = 0; for (ch in 0 until canais) soma += sh.get(q * canais + ch)
                            val v = soma / canais.toFloat()
                            while (acum < 1.0) { // reamostragem linear para 16 kHz
                                if (n == saida.size) saida = saida.copyOf(saida.size * 2)
                                saida[n++] = (ultimo + (v - ultimo) * acum.toFloat()).toInt().toShort(); acum += passo
                            }
                            acum -= 1.0; ultimo = v
                        }
                        dec.releaseOutputBuffer(o, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) fim = true
                    }
                }
            }
        } finally { runCatching { dec.stop() }; dec.release(); ex.release() }
        return saida.copyOf(n)
    }

    companion object {
        const val URL_MODELO = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-small-q5_1.bin"
        const val TAMANHO = 190_085_487L
        private val trava = Any()
    }
}
